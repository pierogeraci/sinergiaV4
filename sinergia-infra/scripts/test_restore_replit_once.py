import hashlib
import importlib.util
import json
import os
import pathlib
import shutil
import signal
import socket
import subprocess
import tempfile
import time
import unittest
from unittest.mock import Mock, patch

SCRIPT = pathlib.Path(__file__).with_name("restore-replit-once.py")
spec = importlib.util.spec_from_file_location("restore_once", SCRIPT)
restore = importlib.util.module_from_spec(spec)
spec.loader.exec_module(restore)


class RestoreOnceTests(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.root = pathlib.Path(self.temporary.name)
        self.state = self.root / "sinergia-infra/db-backup"
        self.snapshot = self.state / "snapshots/authorized"
        (self.snapshot / "postgres").mkdir(parents=True)
        self.entries = [
            {"database": db, "file": f"postgres/{db}.dump"}
            for db in ["postgres", "sinergia_acceptance"]
        ]
        (self.snapshot / "manifest.json").write_text(json.dumps({
            "format": "sinergia-replit-database-snapshot-bson-v1",
            "postgres": self.entries,
        }))
        (self.snapshot / "postgres/globals.sql").write_text(
            "CREATE ROLE postgres;\nALTER ROLE postgres WITH LOGIN;\nCREATE ROLE application;\n")
        sums = self.snapshot / "SHA256SUMS"
        sums.write_text("fixture checksum\n")
        self.request = {
            "snapshot": str(self.snapshot.relative_to(self.root)),
            "sha256sums": hashlib.sha256(sums.read_bytes()).hexdigest(),
            "replaceExistingData": True,
            "allowEmptyClusterInitialization": True,
        }
        self.pending = self.state / "restore-next-start.json"
        self.pending.write_text(json.dumps(self.request))
        self.failed = self.state / "restore-next-start.failed"
        self.patchers = [
            patch.object(restore, "ROOT", self.root),
            patch.object(restore, "STATE", self.state),
            patch.object(restore, "REQUEST", self.pending),
            patch.object(restore, "FAILED", self.failed),
        ]
        for patcher in self.patchers:
            patcher.start()

    def tearDown(self):
        for patcher in reversed(self.patchers):
            patcher.stop()
        self.temporary.cleanup()

    def test_check_only_never_restores_or_consumes_request(self):
        with patch.object(restore, "run") as commands, \
             patch.object(restore, "restore") as operation, \
             patch("sys.argv", ["restore", "--check-only"]):
            restore.main()
            operation.assert_not_called()
            self.assertTrue(self.pending.exists())
            self.assertEqual(commands.call_args_list[0].kwargs["cwd"], self.snapshot)

    def test_modified_checksum_fails_before_any_command(self):
        (self.snapshot / "SHA256SUMS").write_text("changed")
        with patch.object(restore, "run") as commands:
            with self.assertRaises(ValueError):
                restore.preflight()
            commands.assert_not_called()

    def test_missing_authorization_rejected(self):
        self.request["replaceExistingData"] = False
        self.pending.write_text(json.dumps(self.request))
        with self.assertRaises(ValueError):
            restore.preflight()

    def test_path_outside_snapshot_directory_rejected(self):
        self.request["snapshot"] = "../other-backup"
        self.pending.write_text(json.dumps(self.request))
        with self.assertRaises(ValueError):
            restore.preflight()

    def test_active_service_blocks_all_database_commands(self):
        with patch.object(socket, "create_connection", return_value=Mock()), \
             patch.object(restore, "run") as commands:
            with self.assertRaises(RuntimeError):
                restore.restore(self.request, self.snapshot, self.entries)
            commands.assert_not_called()
            self.assertTrue(self.pending.exists())

    def test_success_consumes_request_after_both_restores(self):
        with patch.object(socket, "create_connection", side_effect=OSError), \
             patch.object(restore, "run") as commands, \
             patch.object(subprocess, "check_output", return_value="postgres\n"):
            restore.restore(self.request, self.snapshot, self.entries)
            calls = commands.call_args_list
            pg = [call for call in calls if call.args[0][0] == "pg_restore"]
            self.assertEqual(len(pg), 2)
            self.assertEqual(calls[-1].args[0][2], "restore")
            roles = next(call for call in calls if call.args[0][0] == "psql")
            self.assertNotIn("CREATE ROLE postgres;", roles.kwargs["input"])
            self.assertIn("CREATE ROLE application;", roles.kwargs["input"])
            self.assertFalse(self.pending.exists())
            result = json.loads((self.state / "restore-last-result.json").read_text())
            self.assertEqual(result["status"], "completed")
            commands.reset_mock()
            with patch("sys.argv", ["restore"]):
                restore.main()
            commands.assert_not_called()

    def test_failure_retains_authorization_and_blocks_startup(self):
        with patch.object(restore, "preflight", return_value=(self.request, self.snapshot, self.entries)), \
             patch.object(restore, "restore", side_effect=RuntimeError("fixture failure")), \
             patch("sys.argv", ["restore"]):
            with self.assertRaises(SystemExit):
                restore.main()
            self.assertTrue(self.pending.exists())
            self.assertTrue(self.failed.exists())
            self.assertFalse((self.state / "restore-last-result.json").exists())

    def test_backend_waits_until_request_consumed(self):
        wait = SCRIPT.with_name("wait-replit-restore.sh")
        process = subprocess.Popen(["bash", str(wait), str(self.state)])
        try:
            time.sleep(0.15)
            self.assertIsNone(process.poll())
            self.pending.unlink()
            self.assertEqual(process.wait(timeout=3), 0)
        finally:
            if process.poll() is None:
                process.kill()
                process.wait()

    def test_backend_refuses_failed_restore(self):
        self.failed.write_text("fixture")
        result = subprocess.run(
            ["bash", str(SCRIPT.with_name("wait-replit-restore.sh")), str(self.state)],
            capture_output=True, timeout=3)
        self.assertEqual(result.returncode, 1)
        self.assertTrue(self.pending.exists())

    def coordinator_fixture(self, valid):
        scripts = self.root / "sinergia-infra/scripts"
        infra = self.root / "sinergia-infra/infrastructure"
        scripts.mkdir(parents=True)
        infra.mkdir()
        source = SCRIPT.parent.parent / "infrastructure/infrastructure-start.sh"
        shutil.copy2(source, infra / source.name)
        shutil.copy2(SCRIPT.with_name("wait-replit-restore.sh"), scripts)
        (scripts / "require-new-runtime.sh").write_text("true\n")
        (scripts / "restore-replit-once.py").write_text(
            "import sys\nsys.exit(" + ("0" if valid else "1") + ")\n")
        launcher = scripts / "fake-databases.sh"
        launcher.write_text(
            f"test ! -f '{self.failed}' || exit 98\n"
            f"touch '{self.root / 'databases-started'}'\n"
            f"rm '{self.pending}'\nsleep 30\n")
        for ui in ("sinergia-admin-ui", "sinergia-client-ui"):
            (self.root / ui).mkdir()
        bin = self.root / "bin"
        bin.mkdir()
        for name, command in (
                ("npm", 'touch "$PWD/.build-ran"\nexit 0'),
                ("node", 'touch "$FIXTURE_ROOT/ui-$2-ready"\nsleep 30')):
            tool = bin / name
            tool.write_text("#!/bin/sh\n" + command + "\n")
            tool.chmod(0o755)
        env = dict(os.environ, SINERGIA_RUNTIME_CONFIG="fixture",
                   SINERGIA_INFRA_START_SCRIPT=str(launcher),
                   FIXTURE_ROOT=str(self.root),
                   PATH=str(bin) + ":" + os.environ["PATH"])
        self.failed.write_text("previous failure")
        return infra / source.name, env

    def test_coordinator_retries_stale_failure_before_launching_child(self):
        script, env = self.coordinator_fixture(valid=True)
        process = subprocess.Popen(["bash", str(script)], env=env,
            stdout=subprocess.PIPE, stderr=subprocess.PIPE, start_new_session=True)
        try:
            deadline = time.monotonic() + 15
            while not (self.root / "databases-started").exists() and time.monotonic() < deadline:
                time.sleep(.05)
            self.assertTrue((self.root / "databases-started").exists(),
                            f"coordinator exit={process.poll()}")
            self.assertFalse(self.failed.exists())
        finally:
            os.killpg(process.pid, signal.SIGTERM)
            process.communicate(timeout=5)

    def test_coordinator_invalid_snapshot_preserves_failure_and_never_starts_databases(self):
        script, env = self.coordinator_fixture(valid=False)
        process = subprocess.run(["bash", str(script)], env=env,
            stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=5)
        self.assertNotEqual(process.returncode, 0)
        self.assertTrue(self.failed.exists())
        self.assertTrue(self.pending.exists())
        self.assertFalse((self.root / "databases-started").exists())

    def test_ui_build_reused_only_when_newer_than_inputs(self):
        for stale in (False, True):
            with self.subTest(stale=stale):
                # Each subcase uses its own fixture; no real npm or server runs.
                original_root, original_state = self.root, self.state
                original_pending, original_failed = self.pending, self.failed
                self.root = original_root / ("stale" if stale else "fresh")
                self.state = self.root / "sinergia-infra/db-backup"
                self.state.mkdir(parents=True)
                self.pending = self.state / "restore-next-start.json"
                self.pending.write_text("{}")
                self.failed = self.state / "restore-next-start.failed"
                script, env = self.coordinator_fixture(valid=True)
                for kind in ("admin", "client"):
                    ui = self.root / f"sinergia-{kind}-ui"
                    (ui / "src").mkdir()
                    source = ui / "src/input.ts"
                    source.write_text("// fixture")
                    index = ui / f"dist/sinergia-{kind}-ui/index.html"
                    index.parent.mkdir(parents=True)
                    index.write_text("<html></html>")
                    os.utime(source, (200, 200))
                    os.utime(index, (100 if stale else 300, 100 if stale else 300))
                process = subprocess.Popen(["bash", str(script)], env=env,
                    stdout=subprocess.PIPE, stderr=subprocess.PIPE, start_new_session=True)
                try:
                    deadline = time.monotonic() + 15
                    while not all((self.root / f"ui-{kind}-ready").exists()
                                  for kind in ("admin", "client")) and time.monotonic() < deadline:
                        time.sleep(.05)
                    for kind in ("admin", "client"):
                        self.assertTrue((self.root / f"ui-{kind}-ready").exists(),
                                        f"{kind} coordinator exit={process.poll()}")
                        self.assertEqual((self.root / f"sinergia-{kind}-ui/.build-ran").exists(), stale)
                finally:
                    os.killpg(process.pid, signal.SIGTERM)
                    process.communicate(timeout=5)
                    self.root, self.state = original_root, original_state
                    self.pending, self.failed = original_pending, original_failed


if __name__ == "__main__":
    unittest.main()