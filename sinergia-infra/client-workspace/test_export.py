import importlib.util
import json
import os
from pathlib import Path
import subprocess
import tempfile
import tomllib
import unittest
from unittest.mock import patch
import zipfile

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("client_export", HERE / "export.py")
exporter = importlib.util.module_from_spec(spec)
spec.loader.exec_module(exporter)
spec = importlib.util.spec_from_file_location("client_workspace", HERE / "template/tools/workspace.py")
workspace = importlib.util.module_from_spec(spec)
spec.loader.exec_module(workspace)


class ExportTests(unittest.TestCase):
    def test_originals_supplement_never_overwrites_current_artifacts(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            relative = exporter.catalog.artifact_relative("it.csa.example", "workflow", "1.0.0", ".jar")
            original = root / "backup" / relative
            original.parent.mkdir(parents=True)
            original.write_bytes(b"original-from-backup")
            target = root / "workspace/runtime/maven" / relative
            target.parent.mkdir(parents=True)
            target.write_bytes(b"already-present-current-version")
            self.assertEqual(exporter.supplement_maven(root / "workspace", root / "backup"), 0)
            self.assertEqual(target.read_bytes(), b"already-present-current-version")

    def test_catalog_keeps_available_and_preserves_accepted_missing_metadata(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source, output = root / "catalog.xml", root / "filtered.xml"
            source.write_text(
                '<server><containers><container><containerId>available</containerId>'
                '<releaseId><groupId>it.csa.example</groupId><artifactId>available</artifactId>'
                '<version>1.0.0</version></releaseId></container>'
                '<container><containerId>missing</containerId><releaseId>'
                '<groupId>it.csa.example</groupId><artifactId>missing</artifactId>'
                '<version>1.0.0</version></releaseId></container></containers>'
                '<configuration><config-item><name>controller.password</name>'
                '<value>synthetic-secret-not-real</value></config-item></configuration></server>')
            for extension in (".jar", ".pom"):
                artifact = root / "maven" / exporter.catalog.artifact_relative(
                    "it.csa.example", "available", "1.0.0", extension)
                artifact.parent.mkdir(parents=True, exist_ok=True)
                artifact.write_bytes(b"synthetic-existing-artifact")
            decision = [{"groupId": "it.csa.example", "artifactId": "missing", "version": "1.0.0"}]
            skipped = exporter.catalog.prepare_catalog(
                source, output, root / "maven", decision, root / "originals",
                "http://127.0.0.1:18180/kie-server")
            self.assertEqual(skipped, decision)
            import xml.etree.ElementTree as ET
            tree = ET.parse(output)
            self.assertEqual([x.text for x in tree.iter("containerId")], ["available"])
            preserved = root / "originals/catalog.xml"
            self.assertEqual(len(list(ET.parse(preserved).iter("containerId"))), 2)
            self.assertNotIn("synthetic-secret-not-real", preserved.read_text())
            self.assertTrue(source.read_text().find("synthetic-secret-not-real") >= 0)

    def test_catalog_rejects_unapproved_missing_artifact_without_writing_destination(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = root / "catalog.xml"
            source.write_text('<server><container><releaseId><groupId>it.csa.example</groupId>'
                              '<artifactId>unknown</artifactId><version>1</version>'
                              '</releaseId></container></server>')
            with self.assertRaises(ValueError):
                exporter.catalog.prepare_catalog(source, root / "output.xml", root / "maven",
                                                  [], root / "originals", "http://127.0.0.1")
            self.assertFalse((root / "output.xml").exists())

    def test_workflow_coordinates_reject_paths_and_unsupported_files(self):
        for group, artifact, version, extension in (
                ("../outside", "a", "1", ".jar"),
                ("it.csa", "../outside", "1", ".pom"),
                ("it.csa", "a", "../outside", ".jar"),
                ("it.csa", "a", "1", ".java")):
            with self.assertRaises(ValueError):
                exporter.catalog.artifact_relative(group, artifact, version, extension)

    def test_export_rejects_missing_runtime_inventory(self):
        from argparse import Namespace
        with tempfile.TemporaryDirectory() as tmp:
            with self.assertRaises(ValueError):
                exporter.export(Namespace(snapshot=Path(tmp) / "snapshot.enc"))

    def test_export_rejects_incomplete_or_mismatched_runtime_inventory(self):
        from argparse import Namespace
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            snapshot = root / "snapshot.enc"
            snapshot.write_bytes(b"SINWSP01synthetic-fixture")
            for complete, checksum in ((False, exporter.digest(snapshot)), (True, "0" * 64)):
                (root / "runtime-artifacts.json").write_text(json.dumps({
                    "format": "sinergia-runtime-artifacts-v1",
                    "snapshotSha256": checksum, "complete": complete,
                    "missing": [] if complete else [{"artifactId": "synthetic"}],
                }))
                with self.assertRaises(ValueError):
                    exporter.export(Namespace(snapshot=snapshot))

    def test_exact_five_modules(self):
        self.assertEqual(set(exporter.EDITABLE), {
            "sinergia-client-ui-doc", "sinergia-client-doc", "sinergia-client-ui",
            "sinergia-client", "sinergia-client-api"})

    def test_private_and_generated_files_excluded(self):
        for p in ("node_modules/a/index.js", "target/App.class", ".git/config",
                  "src/.env", "src/private.pem", "dist/index.html",
                  "generated-artifacts/report.json", ".gitlab-ci.yml"):
            self.assertFalse(exporter.allowed_source(Path(p)), p)
        for p in ("src/main/java/Test.java", "src/app/component.ts",
                  "package.json", "pom.xml", "tsconfig.spec.json", "tests/test.py"):
            self.assertTrue(exporter.allowed_source(Path(p)), p)

    def test_module_copy_prunes_node_modules_before_symlinks(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source, out = root / "module", root / "out"
            (source / "src").mkdir(parents=True)
            (source / "src/main.ts").write_text("export const x=1;")
            (source / "node_modules/.bin").mkdir(parents=True)
            (source / "node_modules/.bin/tool").symlink_to("/etc/passwd")
            (source / "src/private.pem").write_text("fixture must not be copied")
            exporter.copy_module(source, out)
            self.assertTrue((out / "src/main.ts").is_file())
            self.assertFalse((out / "node_modules").exists())
            self.assertFalse((out / "src/private.pem").exists())

    def test_module_source_symlink_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "module/src").mkdir(parents=True)
            (root / "module/src/leak.ts").symlink_to("/etc/passwd")
            with self.assertRaises(ValueError):
                exporter.copy_module(root / "module", root / "out")

    def test_bad_archive_paths_rejected(self):
        for p in ("../secret", "/etc/passwd", "a/../../b", "a\\b"):
            with self.assertRaises(ValueError):
                exporter.archive_path(p)

    def test_generated_project_config_does_not_touch_active_project(self):
        data = tomllib.loads((HERE / "template/replit-config.toml.in").read_text())
        workflow = data["workflows"]["workflow"][0]
        self.assertEqual(workflow["tasks"][0]["waitForPort"], 5000)
        self.assertEqual(workflow["tasks"][0]["args"], "python3 tools/workspace.py start")
        self.assertNotIn("userenv", data)

    def test_runtime_not_built_from_excluded_sources(self):
        text = (HERE / "template/tools/workspace.py").read_text()
        self.assertNotIn("clean install", text)
        for name in exporter.FROZEN:
            self.assertNotIn("build " + name, text)

    def test_mutable_build_allowlist(self):
        with patch.object(workspace, "verify"):
            for name in exporter.FROZEN:
                with self.assertRaises(ValueError):
                    workspace.build(name)

    def test_checksum_validation_rejects_modification_and_traversal(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            file = root / "file"
            file.write_text("original")
            sums = root / "SHA256SUMS"
            sums.write_text(exporter.digest(file) + "  file\n")
            workspace.verify_sums(sums, root)
            file.write_text("modified")
            with self.assertRaises(ValueError):
                workspace.verify_sums(sums, root)
            sums.write_text("0" * 64 + "  ../secret\n")
            with self.assertRaises(ValueError):
                workspace.verify_sums(sums, root)

    def test_database_existing_port_not_adopted(self):
        with patch.object(workspace, "is_open", return_value=True):
            with self.assertRaises(ValueError):
                workspace.database_processes(initialize=True)

    def test_import_rejects_preexisting_ready_marker(self):
        with tempfile.TemporaryDirectory() as tmp:
            state = Path(tmp)
            (state / "READY").write_text("existing")
            with patch.object(workspace, "verify", return_value={}), \
                    patch.object(workspace, "STATE", state):
                with self.assertRaises(ValueError):
                    workspace.import_data()

    def test_start_requires_explicit_authorization_to_resume_workflows(self):
        with tempfile.TemporaryDirectory() as tmp:
            with patch.object(workspace, "verify"), \
                    patch.object(workspace, "STATE", Path(tmp)):
                with self.assertRaises(ValueError):
                    workspace.start()

    def test_services_do_not_inherit_transfer_key_or_old_remote_settings(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "callback-token").write_text("synthetic-callback")
            (root / "workspace.json").write_text('{"workflowRuleTask":{}}')
            (root / "kie-user.json").write_text(
                '{"username":"synthetic","password":"synthetic-test-only"}')
            with patch.object(workspace, "STATE", root), \
                    patch.object(workspace, "ROOT", root), \
                    patch.dict(os.environ, {
                        "SINERGIA_TRANSFER_KEY": "synthetic-transfer-password-not-a-secret",
                        "SPRING_APPLICATION_JSON": '{"old":"configuration"}',
                        "POSTGRES_URI": "jdbc:postgresql://remote.invalid/database",
                        "EXTERNAL_API_KEY": "synthetic-test-only",
                    }):
                env = workspace.runtime_env()
                self.assertNotIn("SINERGIA_TRANSFER_KEY", env)
                self.assertNotIn("EXTERNAL_API_KEY", env)
                self.assertNotIn("SPRING_APPLICATION_JSON", env)
                self.assertTrue(env["POSTGRES_URI"].startswith("jdbc:postgresql://127.0.0.1:"))
                self.assertEqual(env["SINERGIA_WORKSPACE_PG_PORT"], str(workspace.PG_PORT))
                self.assertEqual(env["SINERGIA_WORKSPACE_MONGO_PORT"], str(workspace.MONGO_PORT))

    def test_tar_traversal_rejected(self):
        import io
        import tarfile
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            archive = root / "bad.tar.gz"
            with tarfile.open(archive, "w:gz") as tar:
                info = tarfile.TarInfo("../escaped")
                info.size = 1
                tar.addfile(info, io.BytesIO(b"x"))
            with self.assertRaises(ValueError):
                workspace.extract_tar(archive, root / "out")
            self.assertFalse((root / "escaped").exists())

    def test_tar_symlink_escape_rejected(self):
        import tarfile
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            archive = root / "bad.tar.gz"
            with tarfile.open(archive, "w:gz") as tar:
                info = tarfile.TarInfo("link")
                info.type = tarfile.SYMTYPE
                info.linkname = "/etc"
                tar.addfile(info)
            with self.assertRaises(tarfile.FilterError):
                workspace.extract_tar(archive, root / "out")


class EncryptionTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        self.source = self.root / "source"
        self.source.write_bytes(b"synthetic fixture, no user data\x00" * 4096)
        # Synthetic, public test password; never a real workspace secret.
        self.env = {**os.environ, "SINERGIA_TRANSFER_KEY": "synthetic-test-password-not-a-secret"}
        self.encrypted = self.root / "encrypted"
        self.clear = self.root / "decrypted"

    def tearDown(self):
        self.tmp.cleanup()

    def command(self, action, source, target, env=None):
        return subprocess.run(["node", str(HERE / "transfer.cjs"),
                               action, str(source), str(target)],
                              env=env or self.env, capture_output=True)

    def test_roundtrip(self):
        self.assertEqual(self.command("encrypt", self.source, self.encrypted).returncode, 0)
        self.assertNotIn(b"synthetic fixture", self.encrypted.read_bytes())
        self.assertEqual(self.command("decrypt", self.encrypted, self.clear).returncode, 0)
        self.assertEqual(self.source.read_bytes(), self.clear.read_bytes())
        self.assertEqual(self.clear.stat().st_mode & 0o777, 0o600)

    def test_wrong_key_cannot_publish_plaintext(self):
        self.assertEqual(self.command("encrypt", self.source, self.encrypted).returncode, 0)
        bad = {**self.env, "SINERGIA_TRANSFER_KEY": "different-synthetic-test-password"}
        self.assertNotEqual(self.command("decrypt", self.encrypted, self.clear, bad).returncode, 0)
        self.assertFalse(self.clear.exists())
        self.assertFalse(Path(str(self.clear) + ".partial").exists())

    def test_tampering_rejected(self):
        self.assertEqual(self.command("encrypt", self.source, self.encrypted).returncode, 0)
        content = bytearray(self.encrypted.read_bytes())
        content[-30] ^= 1
        self.encrypted.write_bytes(content)
        self.assertNotEqual(self.command("decrypt", self.encrypted, self.clear).returncode, 0)
        self.assertFalse(self.clear.exists())

    def test_existing_destination_never_overwritten(self):
        self.encrypted.write_bytes(b"keep")
        self.assertNotEqual(self.command("encrypt", self.source, self.encrypted).returncode, 0)
        self.assertEqual(self.encrypted.read_bytes(), b"keep")

    def test_short_password_rejected(self):
        bad = {**self.env, "SINERGIA_TRANSFER_KEY": "short"}
        self.assertNotEqual(self.command("encrypt", self.source, self.encrypted, bad).returncode, 0)
        self.assertFalse(self.encrypted.exists())


if __name__ == "__main__":
    unittest.main()
