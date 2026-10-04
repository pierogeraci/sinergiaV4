import importlib.util
from pathlib import Path
import tempfile
import os
import pwd
from types import SimpleNamespace
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location(
    "workflows", Path(__file__).with_name("check-rocky-workflows.py"))
workflow = importlib.util.module_from_spec(spec)
spec.loader.exec_module(workflow)


class WorkflowTests(unittest.TestCase):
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