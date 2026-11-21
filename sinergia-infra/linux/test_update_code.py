import argparse
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("code_update", Path(__file__).with_name("update-code.py"))
updater = importlib.util.module_from_spec(spec)
spec.loader.exec_module(updater)
repair_spec = importlib.util.spec_from_file_location(
    "repair_code", Path(__file__).with_name("repair-code-update.py"))
repair_module = importlib.util.module_from_spec(repair_spec)
repair_spec.loader.exec_module(repair_module)


class CodeUpdateTests(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.base = Path(self.temporary.name)
        self.root = self.base / "server"
        self.conf = self.base / "conf"
        self.package = self.base / "package"
        self.conf.mkdir()
        for tree, value in ((self.root / "release", "old"), (self.package, "new")):
            (tree / "jars").mkdir(parents=True)
            (tree / "bin").mkdir()
            (tree / "bin/serve-ui.js").write_text(value)
            for service in updater.SERVICES:
                if not service.endswith("-ui"):
                    (tree / "jars" / (service + ".jar")).write_text(value)
            for kind in updater.UI_KINDS:
                settings = tree / f"ui/{kind}/assets/environment/environment.json"
                settings.parent.mkdir(parents=True)
                settings.write_text(json.dumps({"origin": value, "extra": {"unknown": True}}) + "\n")
                (tree / f"ui/{kind}/index.html").write_text(value)
        (self.package / "update.json").write_text(json.dumps({
            "format": updater.FORMAT, "services": list(updater.SERVICES), "builtUtc": "2026-10-04"
        }))
        self.seal()
        self.backup = self.base / "backup"
        self.backup.mkdir()
        self.state = {"applied": []}

    def seal(self):
        (self.package / "SHA256SUMS").write_text(updater.checksums(self.package))

    def args(self, **values):
        default = dict(package=self.package, instance="test", check=False, preflight=False,
                       maintenance=True, confirm_update="test", rollback=None,
                       leave_stopped=True, start_all=False, timeout=1)
        default.update(values)
        return argparse.Namespace(**default)

    def execute(self, args=None):
        with patch.object(updater.os, "geteuid", return_value=0), \
             patch.object(updater, "preflight", return_value=(self.root, self.conf, {"ports": {}})), \
             patch.object(updater, "active", return_value=False), \
             patch.object(updater, "stop"), patch.object(updater, "command"), \
             patch.object(updater, "start"), patch.object(updater, "disable_services"):
            updater.execute(args or self.args())

    def test_checksum_accepts_complete_package(self):
        updater.verify(self.package)

    def test_tampering_is_rejected(self):
        (self.package / "ui/client/index.html").write_text("changed")
        with self.assertRaises(ValueError):
            updater.verify(self.package)

    def test_extra_file_is_rejected(self):
        (self.package / "unexpected").write_text("extra")
        with self.assertRaises(ValueError):
            updater.verify(self.package)

    def test_missing_file_is_rejected(self):
        (self.package / "ui/client/index.html").unlink()
        with self.assertRaises(ValueError):
            updater.verify(self.package)

    def test_symlinks_are_rejected(self):
        (self.package / "jars/link").symlink_to(self.package / "ui/client/index.html")
        self.seal()
        with self.assertRaises(ValueError):
            updater.verify(self.package)

    def test_duplicate_checksum_is_rejected(self):
        checksum = self.package / "SHA256SUMS"
        checksum.write_text(checksum.read_text() + checksum.read_text().splitlines()[0] + "\n")
        with self.assertRaises(ValueError):
            updater.verify(self.package)

    def test_check_does_not_touch_services(self):
        with patch.object(updater, "command") as command:
            updater.execute(self.args(check=True))
        command.assert_not_called()

    def test_incomplete_binary_payload_is_rejected_even_with_valid_checksums(self):
        (self.package / "jars/sinergia-engine.jar").unlink()
        self.seal()
        with self.assertRaises(ValueError):
            updater.execute(self.args(check=True))

    def test_update_preserves_exact_ui_configuration(self):
        settings = self.root / "release/ui/client/assets/environment/environment.json"
        original = settings.read_bytes()
        work = self.base / "work"
        updater.prepare_targets(self.package, self.root, work)
        with patch.object(updater, "command"):
            updater.deploy_targets(self.root, work, self.state, self.backup)
        self.assertEqual(settings.read_bytes(), original)
        self.assertEqual((self.root / "release/ui/client/index.html").read_text(), "new")
        self.assertEqual(self.state["applied"], list(updater.TARGETS))

    def test_update_never_touches_branding_folder(self):
        branding = self.root / "branding"
        branding.mkdir()
        (branding / "cliente-logo.svg").write_text("logo-server")
        branding.chmod(0o750)
        work = self.base / "work"
        updater.prepare_targets(self.package, self.root, work)
        with patch.object(updater, "command") as command:
            updater.deploy_targets(self.root, work, self.state, self.backup)
            updater.ensure_branding(self.root)
        self.assertEqual((branding / "cliente-logo.svg").read_text(), "logo-server")
        self.assertEqual(branding.stat().st_mode & 0o777, 0o750)
        self.assertFalse(any(str(branding) in map(str, call.args) for call in command.call_args_list))

    def test_missing_branding_folder_is_created_readable(self):
        with patch.object(updater, "command") as command:
            updater.ensure_branding(self.root)
        branding = self.root / "branding"
        self.assertTrue(branding.is_dir())
        self.assertEqual(branding.stat().st_mode & 0o777, 0o755)
        self.assertEqual(list(branding.iterdir()), [])
        command.assert_any_call("chown", "root:root", branding)

    def test_restrictive_extraction_permissions_do_not_reach_runtime(self):
        for path in self.package.rglob("*"):
            if path.is_dir():
                path.chmod(0o700)
        self.seal()
        previous = updater.os.umask(0o077)
        try:
            work = self.base / "private-staging"
            updater.prepare_targets(self.package, self.root, work)
            with patch.object(updater, "command"):
                updater.deploy_targets(self.root, work, self.state, self.backup)
        finally:
            updater.os.umask(previous)
        for target in updater.TARGETS:
            path = self.root / "release" / target
            entries = [path, *path.rglob("*")] if path.is_dir() else [path]
            for entry in entries:
                self.assertEqual(entry.stat().st_mode & 0o777,
                                 0o755 if entry.is_dir() else 0o644, str(entry))

    def test_code_permissions_rejects_symlinks_before_chmod(self):
        directory = self.base / "code"
        directory.mkdir(mode=0o700)
        (directory / "link").symlink_to(self.package / "update.json")
        with self.assertRaises(ValueError):
            updater.code_permissions(directory)
        self.assertEqual(directory.stat().st_mode & 0o777, 0o700)

    def test_failed_target_swap_restores_that_target(self):
        work = self.base / "work"
        updater.prepare_targets(self.package, self.root, work)
        replace = updater.os.replace

        def fail(source, destination):
            if Path(source) == work / "new/ui":
                raise OSError("injected rename failure")
            return replace(source, destination)

        with patch.object(updater.os, "replace", side_effect=fail), patch.object(updater, "command"):
            with self.assertRaises(OSError):
                updater.deploy_targets(self.root, work, self.state, self.backup)
        self.assertEqual((self.root / "release/ui/client/index.html").read_text(), "old")

    def test_apply_then_rollback_recovers_old_binaries(self):
        self.execute()
        backups = list((self.root / "backups").glob("code-update-*"))
        self.assertEqual(len(backups), 1)
        updater.verify(backups[0] / "previous")
        self.assertEqual((self.root / "release/jars/sinergia-engine.jar").read_text(), "new")
        self.execute(self.args(rollback=backups[0]))
        self.assertEqual((self.root / "release/jars/sinergia-engine.jar").read_text(), "old")
        self.assertEqual((self.root / "release/ui/admin/index.html").read_text(), "old")
        self.assertEqual(json.loads((backups[0] / "state.json").read_text())["phase"], "rolled-back")

    def test_incomplete_previous_update_blocks_new_update(self):
        prior = self.root / "backups/code-update-incomplete"
        prior.mkdir(parents=True)
        (prior / "state.json").write_text(json.dumps({"phase": "failed"}))
        with self.assertRaises(ValueError):
            self.execute()

    def test_rollback_recovers_a_target_missing_after_interrupted_rename(self):
        self.execute()
        original = next((self.root / "backups").glob("code-update-*"))
        import shutil
        shutil.rmtree(self.root / "release/ui")
        state = json.loads((original / "state.json").read_text())
        state["phase"] = "failed"
        (original / "state.json").write_text(json.dumps(state))
        self.execute(self.args(rollback=original))
        self.assertEqual((self.root / "release/ui/client/index.html").read_text(), "old")
        settings = self.root / "release/ui/client/assets/environment/environment.json"
        self.assertEqual(json.loads(settings.read_text())["origin"], "old")

    def test_databases_kie_and_keycloak_are_not_managed(self):
        self.assertFalse(set(updater.SERVICES) & {"postgres", "mongo", "kie", "business-central", "keycloak"})
        self.assertEqual(updater.TARGETS, ("jars", "ui", "bin/serve-ui.js"))

    def test_original_client_services_are_never_started_or_left_startable(self):
        self.assertEqual(updater.DISABLED_SERVICES, ("sinergia-client", "client-ui"))
        with patch.object(updater, "command") as command, \
             patch.object(updater, "installed", return_value=True), \
             patch.object(updater, "active", return_value=True), patch.object(updater, "service_port", return_value=1), \
             patch.object(updater.socket, "create_connection"):
            updater.start("test", {"ports": {}, "offset": 0}, list(updater.SERVICES), 1)
        started = [c.args[1:] for c in command.call_args_list if c.args[0] == "systemctl"]
        self.assertFalse(any("sinergia-client.service" in a[-1] or a[-1].endswith("-client-ui.service")
                             for a in started))
        dropins = self.base / "systemd"
        real_path = updater.Path
        with patch.object(updater, "command") as command, patch.object(updater, "active", return_value=False), \
             patch.object(updater, "paths", return_value=(self.root, self.conf)), \
             patch.object(updater, "Path", side_effect=lambda *a: dropins.joinpath(*a[1:]) if a and a[0] == "/etc/systemd/system" else real_path(*a)):
            updater.disable_services("test")
        for service in updater.DISABLED_SERVICES:
            text = (dropins / f"sinergia-test-{service}.service.d/10-non-avviare.conf").read_text()
            self.assertIn("ConditionPathExists=" + str(self.conf / ("ABILITA-" + service)), text)

    def test_invalid_instance_names_are_rejected(self):
        for value in ("../other", "TEST", "test/other"):
            with self.assertRaises(ValueError):
                updater.paths(value)

    def recovery_backup(self):
        original = self.root / "backups/code-update-original"
        original.mkdir(parents=True)
        for target in updater.TARGETS:
            updater.copy(self.root / "release" / target, original / "previous" / target)
        (original / "previous/SHA256SUMS").write_text(updater.checksums(original / "previous"))
        updater.save_state(original, {
            "format": updater.FORMAT, "instance": "test", "phase": "installed",
            "applied": list(updater.TARGETS), "activeBefore": ["log-manager", "client-ui"]
        })
        return original

    def repair_args(self, original):
        return argparse.Namespace(instance="test", backup=original, maintenance=True,
                                  confirm_repair="test", leave_stopped=False, timeout=1)

    def test_repair_completes_without_replacing_content_or_configuration(self):
        original = self.recovery_backup()
        jar = self.root / "release/jars/log-manager.jar"
        before = jar.read_bytes()
        (self.root / "release/jars").chmod(0o700)
        (self.root / "release/ui").chmod(0o700)
        private = self.conf / "private-fixture"
        private.write_text("unchanged")
        private.chmod(0o600)
        r = repair_module.updater
        with patch.object(repair_module.os, "geteuid", return_value=0), \
             patch.object(r, "preflight", return_value=(self.root, self.conf, {"user": "fixture"})), \
             patch.object(r, "stop") as stop, patch.object(r, "command") as command, \
             patch.object(r, "start") as start:
            repair_module.repair(self.repair_args(original))
        stop.assert_called_once_with("test")
        start.assert_called_once_with("test", {"user": "fixture"}, ["log-manager", "client-ui"], 1)
        self.assertTrue(any(call.args[0] == "runuser" for call in command.call_args_list))
        self.assertEqual(jar.read_bytes(), before)
        self.assertEqual((self.root / "release/jars").stat().st_mode & 0o777, 0o755)
        self.assertEqual((self.root / "release/ui").stat().st_mode & 0o777, 0o755)
        self.assertEqual(private.read_text(), "unchanged")
        self.assertEqual(private.stat().st_mode & 0o777, 0o600)
        self.assertEqual(json.loads((original / "state.json").read_text())["phase"], "complete")
        updater.verify(original / "previous")

    def test_repair_does_not_start_services_if_account_cannot_read_code(self):
        original = self.recovery_backup()
        r = repair_module.updater

        def command(*args):
            if args[0] == "runuser":
                raise RuntimeError("Service account read check failed")
            return ""

        with patch.object(repair_module.os, "geteuid", return_value=0), \
             patch.object(r, "preflight", return_value=(self.root, self.conf, {"user": "fixture"})), \
             patch.object(r, "stop") as stop, patch.object(r, "command", side_effect=command), \
             patch.object(r, "start") as start:
            with self.assertRaises(RuntimeError):
                repair_module.repair(self.repair_args(original))
        start.assert_not_called()
        self.assertEqual(stop.call_count, 2)
        self.assertEqual(json.loads((original / "state.json").read_text())["phase"], "repair-failed")

    def test_repair_rejects_incomplete_swap_before_stopping_services(self):
        original = self.recovery_backup()
        state = json.loads((original / "state.json").read_text())
        state["applied"] = ["jars"]
        updater.save_state(original, state)
        r = repair_module.updater
        with patch.object(repair_module.os, "geteuid", return_value=0), \
             patch.object(r, "preflight", return_value=(self.root, self.conf, {"user": "fixture"})), \
             patch.object(r, "stop") as stop:
            with self.assertRaises(ValueError):
                repair_module.repair(self.repair_args(original))
        stop.assert_not_called()

    def test_repair_supports_original_updater_without_code_permissions(self):
        original = self.recovery_backup()
        r = repair_module.updater
        helper = r.__dict__.pop("code_permissions")
        try:
            with patch.object(repair_module.os, "geteuid", return_value=0), \
                 patch.object(r, "preflight", return_value=(self.root, self.conf, {"user": "fixture"})), \
                 patch.object(r, "stop"), patch.object(r, "command"), patch.object(r, "start"):
                repair_module.repair(self.repair_args(original))
        finally:
            r.code_permissions = helper
        self.assertEqual(json.loads((original / "state.json").read_text())["phase"], "complete")
        self.assertEqual((self.root / "release/jars").stat().st_mode & 0o777, 0o755)

    def test_repair_retries_after_missing_helper_failure(self):
        original = self.recovery_backup()
        state = json.loads((original / "state.json").read_text())
        state["phase"] = "repair-failed"
        updater.save_state(original, state)
        r = repair_module.updater
        with patch.object(repair_module.os, "geteuid", return_value=0), \
             patch.object(r, "preflight", return_value=(self.root, self.conf, {"user": "fixture"})), \
             patch.object(r, "stop"), patch.object(r, "command"), patch.object(r, "start"):
            repair_module.repair(self.repair_args(original))
        self.assertEqual(json.loads((original / "state.json").read_text())["phase"], "complete")


class OptionalServicesTests(unittest.TestCase):
    def test_documentale_is_optional_and_skipped_when_unit_missing(self):
        self.assertEqual(set(updater.OPTIONAL_SERVICES),
                         {"sinergia-client-doc", "client-doc-ui", "sinergia-client-api"})
        with patch.object(updater.Path, "is_file", return_value=False):
            self.assertFalse(updater.installed("test", "client-doc-ui"))
            self.assertFalse(updater.installed("test", "sinergia-client-api"))
            self.assertTrue(updater.installed("test", "sinergia-client"))
        with patch.object(updater.Path, "is_file", return_value=True):
            self.assertTrue(updater.installed("test", "sinergia-client-doc"))

    def test_stop_and_start_ignore_missing_documentale(self):
        calls = []
        with patch.object(updater, "installed", side_effect=lambda i, s: s not in updater.OPTIONAL_SERVICES), \
             patch.object(updater, "command", side_effect=lambda *a: calls.append(a)), \
             patch.object(updater, "active", return_value=False):
            updater.stop("test")
        self.assertFalse([c for c in calls if "doc" in str(c)])

    def test_legacy_instance_gets_default_ports_from_offset(self):
        self.assertEqual(updater.service_port({"ports": {}, "offset": 10}, "client-doc-ui"), 5010)
        self.assertEqual(updater.service_port({"ports": {"client-doc-ui": 7}}, "client-doc-ui"), 7)


if __name__ == "__main__":
    unittest.main()
