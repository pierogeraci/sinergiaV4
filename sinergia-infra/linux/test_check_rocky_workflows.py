import importlib.util
from pathlib import Path
import tempfile
import os
import pwd
import json
import zipfile
from types import SimpleNamespace
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location(
    "workflows", Path(__file__).with_name("check-rocky-workflows.py"))
workflow = importlib.util.module_from_spec(spec)
spec.loader.exec_module(workflow)


class WorkflowTests(unittest.TestCase):
    def existing_fixture(self, root, process="sinergia.ApprovalProcess", version="1.0.0"):
        rocky = SimpleNamespace(root=root / "rocky",
            c={"user": pwd.getpwuid(os.getuid()).pw_name, "tenant": "master", "ports": {"kie": 18180}},
            helper=root / "helper.cjs", modules=root / "modules", uri="mongodb://fixture")
        directory = workflow.artifact_directory(rocky)
        directory.mkdir(parents=True)
        (directory / "sinergia-workflows-1.0.0.pom").write_text(
            "<project xmlns='http://maven.apache.org/POM/4.0.0'><groupId>it.csa.sinergia</groupId>"
            f"<artifactId>sinergia-workflows</artifactId><version>{version}</version></project>")
        jar = directory / "sinergia-workflows-1.0.0.jar"
        with zipfile.ZipFile(jar, "w") as archive:
            archive.writestr("META-INF/kmodule.xml", "<kmodule/>")
            archive.writestr("Approval.bpmn2",
                "<definitions xmlns='http://www.omg.org/spec/BPMN/20100524/MODEL'>"
                f"<process id='{process}'/></definitions>")
        return rocky, directory, jar

    def test_existing_valid_artifact_is_read_only(self):
        with tempfile.TemporaryDirectory() as directory:
            rocky, files, jar = self.existing_fixture(Path(directory))
            before = {f.name: f.read_bytes() for f in files.iterdir()}
            workflow.verify_existing_artifact(rocky,
                [{"container": workflow.CONTAINER, "process": "sinergia.ApprovalProcess"}])
            self.assertEqual(before, {f.name: f.read_bytes() for f in files.iterdir()})

    def test_existing_wrong_coordinates_or_process_rejected(self):
        for process, version in [("wrong-process", "1.0.0"), ("sinergia.ApprovalProcess", "2.0.0")]:
            with self.subTest(process=process, version=version), tempfile.TemporaryDirectory() as directory:
                rocky, files, jar = self.existing_fixture(Path(directory), process, version)
                with self.assertRaises(RuntimeError):
                    workflow.verify_existing_artifact(rocky,
                        [{"container": workflow.CONTAINER, "process": "sinergia.ApprovalProcess"}])

    def test_invalid_or_incomplete_existing_artifact_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            rocky, files, jar = self.existing_fixture(Path(directory))
            requirements = [{"container": workflow.CONTAINER, "process": "sinergia.ApprovalProcess"}]
            jar.write_bytes(b"not-a-zip")
            with self.assertRaises(RuntimeError):
                workflow.verify_existing_artifact(rocky, requirements)
            jar.unlink()
            with self.assertRaises(RuntimeError):
                workflow.verify_existing_artifact(rocky, requirements)

    def test_pom_conflict_does_not_install_missing_jar(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            rocky, files, jar = self.existing_fixture(root)
            jar.unlink()
            package = root / "package"
            (package / "artifacts").mkdir(parents=True)
            for extension in ("jar", "pom"):
                (package / "artifacts" / f"sinergia-workflows-1.0.0.{extension}").write_bytes(b"bundled")
            with self.assertRaises(RuntimeError):
                workflow.install_artifacts(rocky, package)
            self.assertFalse(jar.exists())

    def test_reuse_deploys_only_missing_container_and_never_installs_files(self):
        for present in (False, True):
            with self.subTest(present=present), tempfile.TemporaryDirectory() as directory:
                root = Path(directory)
                rocky, files, jar = self.existing_fixture(root)
                before = jar.read_bytes()
                args = SimpleNamespace(package=root, instance="test", deploy_missing=True,
                                       use_existing_artifact=True)
                state = {"config": {"url": "http://127.0.0.1:18180", "username": "fixture",
                                   "password": "fixture-only"}, "requirements": [
                    {"container": workflow.CONTAINER, "process": "sinergia.ApprovalProcess"}]}
                entry = {"container-id": workflow.CONTAINER, "status": "STARTED",
                         "release-id": workflow.RELEASE}
                response = lambda entries: {"type": "SUCCESS", "result": {
                    "kie-containers": {"kie-container": entries}}}
                replies = ([response([entry])] if present else [
                    response([]), {"type": "SUCCESS"}, response([entry])])
                replies.append({"processes": [{"container-id": workflow.CONTAINER,
                                               "process-id": "sinergia.ApprovalProcess"}]})
                with patch.object(workflow.os, "geteuid", return_value=0), \
                     patch.object(workflow.migration, "verify_package"), \
                     patch.object(workflow.migration, "Rocky", return_value=rocky), \
                     patch.object(workflow.migration, "safe_run", return_value=json.dumps(state).encode()), \
                     patch.object(workflow, "rest", side_effect=replies) as rest, \
                     patch.object(workflow, "install_artifacts") as install, \
                     patch("builtins.print"):
                    workflow.execute(args)
                install.assert_not_called()
                self.assertEqual(before, jar.read_bytes())
                put_calls = [call for call in rest.call_args_list if len(call.args) > 2]
                self.assertEqual(len(put_calls), 0 if present else 1)

    def test_native_endpoint_and_full_path(self):
        expected = "http://127.0.0.1:18180/kie-server/services/rest/server"
        self.assertEqual(workflow.endpoint("http://127.0.0.1:18180", 18180), expected)
        self.assertEqual(workflow.endpoint(expected + "/", 18180), expected)

    def test_different_host_port_credentials_and_path_rejected(self):
        for url in ["http://remote:18180", "http://127.0.0.1:8180",
                    "http://user:password@127.0.0.1:18180", "http://127.0.0.1:18180/wrong",
                    "http://127.0.0.1:18180/?token=x"]:
            with self.subTest(url=url), self.assertRaises(RuntimeError):
                workflow.endpoint(url, 18180)

    def test_started_and_real_process_required(self):
        requirement = [{"container": workflow.CONTAINER, "process": "sinergia.ApprovalProcess"}]
        container = {workflow.CONTAINER: {"status": "STARTED", "release-id": workflow.RELEASE}}
        processes = lambda _: {"processes": [{
            "container-id": workflow.CONTAINER, "process-id": "sinergia.ApprovalProcess"}]}
        workflow.verify_requirements(requirement, container, processes)
        with self.assertRaises(RuntimeError):
            workflow.verify_requirements(requirement, {}, processes)
        with self.assertRaises(RuntimeError):
            workflow.verify_requirements(requirement, container, lambda _: {"processes": []})
        container[workflow.CONTAINER]["status"] = "FAILED"
        with self.assertRaises(RuntimeError):
            workflow.verify_requirements(requirement, container, processes)

    def test_different_release_not_accepted(self):
        container = {workflow.CONTAINER: {"status": "STARTED", "release-id": {"version": "other"}}}
        with self.assertRaises(RuntimeError):
            workflow.verify_requirements([{"container": workflow.CONTAINER, "process": "x"}],
                                         container, lambda _: {})

    def test_success_http_not_enough(self):
        with self.assertRaises(RuntimeError):
            workflow.catalog({"type": "FAILURE", "result": None})

    def test_existing_different_artifact_never_overwritten(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            package = root / "package"
            (package / "artifacts").mkdir(parents=True)
            for extension in ("jar", "pom"):
                (package / "artifacts" / f"sinergia-workflows-1.0.0.{extension}").write_bytes(b"bundled")
            rocky = SimpleNamespace(root=root / "rocky",
                c={"user": pwd.getpwuid(os.getuid()).pw_name})
            workflow.install_artifacts(rocky, package)
            jar = rocky.root / "maven/it/csa/sinergia/sinergia-workflows/1.0.0/sinergia-workflows-1.0.0.jar"
            self.assertEqual(jar.read_bytes(), b"bundled")
            jar.write_bytes(b"existing-custom")
            with self.assertRaises(RuntimeError):
                workflow.install_artifacts(rocky, package)
            self.assertEqual(jar.read_bytes(), b"existing-custom")

    def test_redirect_disabled(self):
        self.assertIsNone(workflow.NoRedirect().redirect_request(
            None, None, 302, "redirect", {}, "https://other.example/"))

    def test_semantic_failure_rejected_and_credentials_not_printed(self):
        class Response:
            def __enter__(self): return self
            def __exit__(self, *args): pass
            def read(self, *args): return b'{"type":"FAILURE","result":null}'
        class Opener:
            def open(self, *args, **kwargs): return Response()
        with patch.object(workflow.urllib.request, "build_opener", return_value=Opener()):
            with self.assertRaises(RuntimeError) as error:
                workflow.rest("http://127.0.0.1:18180/",
                              {"username": "fixture", "password": "CONFIDENTIAL_FIXTURE"})
            self.assertNotIn("CONFIDENTIAL", str(error.exception))


if __name__ == "__main__":
    unittest.main()