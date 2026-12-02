import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location(
    "binary_update", Path(__file__).with_name("binary_update.py"))
updater = importlib.util.module_from_spec(spec)
spec.loader.exec_module(updater)


class BinaryUpdateTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.workspace, self.package = self.root / "workspace", self.root / "package"
        self.workspace.mkdir()
        self.package.mkdir()
        (self.workspace / "workspace.json").write_text(json.dumps({
            "format": "sinergia-client-workspace-v1", "frozenServices": list(updater.FROZEN)}))
        self.files, original = {}, {}
        for module in updater.FROZEN:
            name = f"runtime/jars/{module}.jar"
            self.write(self.workspace / name, b"old-" + module.encode())
            self.write(self.package / "payload" / name, b"new-" + module.encode())
            file = self.package / "payload" / name
            self.files[name] = {"bytes": file.stat().st_size, "sha256": updater.digest(file)}
            original[name] = updater.digest(self.workspace / name)
        self.utils = "runtime/maven/it/csa/sinergia-utils/1.0.0/sinergia-utils-1.0.0.jar"
        self.write(self.workspace / self.utils, b"old-utils")
        self.write(self.package / "payload" / self.utils, b"new-utils")
        self.files[self.utils] = {"bytes": 9, "sha256": updater.digest(self.package / "payload" / self.utils)}
        original[self.utils] = updater.digest(self.workspace / self.utils)
        self.write(self.workspace / ".state/maven/it/csa/sinergia-utils/1.0.0/sinergia-utils-1.0.0.jar", b"old-utils")
        self.write(self.workspace / "runtime/SHA256SUMS", updater.sum_bytes(original))
        outer = {**original, "runtime/SHA256SUMS": updater.digest(self.workspace / "runtime/SHA256SUMS")}
        self.write(self.workspace / "SHA256SUMS", updater.sum_bytes(outer))
        self.write(self.workspace / "sinergia-client-doc/src/custom.java", b"preserve source")
        self.write(self.workspace / ".state/databases/keep", b"preserve data")
        self.write(self.workspace / ".replit", b"preserve configuration")
        self.save()

    def write(self, file, value):
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_bytes(value)

    def save(self):
        (self.package / "update.json").write_text(json.dumps({
            "format": updater.FORMAT, "files": self.files}))

    def snapshot(self):
        return {str(f.relative_to(self.workspace)): f.read_bytes()
                for f in self.workspace.rglob("*") if f.is_file() and "binary-updates" not in f.parts}

    def apply(self, **kwargs):
        return updater.apply(self.package, self.workspace, **kwargs)

    def add_admin(self):
        existing = {
            "runtime/ui/admin/index.html": b"old index",
            "runtime/ui/admin/obsolete.js": b"old bundle",
            "runtime/ui/admin/assets/environment/environment.json": b"original config",
        }
        original = updater.sums(self.workspace / "runtime/SHA256SUMS")
        outer = updater.sums(self.workspace / "SHA256SUMS")
        for name, contents in existing.items():
            self.write(self.workspace / name, contents)
            original[name] = outer[name] = updater.digest(self.workspace / name)
        self.write(self.workspace / "runtime/SHA256SUMS", updater.sum_bytes(original))
        outer["runtime/SHA256SUMS"] = updater.digest(self.workspace / "runtime/SHA256SUMS")
        self.write(self.workspace / "SHA256SUMS", updater.sum_bytes(outer))
        self.write(self.workspace / "runtime/ui/admin/assets/environment/environment.json", b"custom config")
        for name, contents in {
            "runtime/ui/admin/index.html": b'<script src="main-new.js"></script>',
            "runtime/ui/admin/main-new.js": b"new admin bundle",
        }.items():
            self.write(self.package / "payload" / name, contents)
            file = self.package / "payload" / name
            self.files[name] = {"bytes": file.stat().st_size, "sha256": updater.digest(file)}
        self.save()
        manifest = json.loads((self.package / "update.json").read_text())
        manifest["adminUiIncluded"] = True
        self.write(self.package / "update.json", json.dumps(manifest).encode())

    def test_admin_update_preserves_environment_and_removes_obsolete_bundles(self):
        self.add_admin()
        before = self.snapshot()
        self.assertEqual(self.apply()["removedAdminFiles"], 1)
        self.assertEqual(before, self.snapshot())
        result = self.apply(commit=True, services_stopped=True)
        self.assertEqual(result["removedAdminFiles"], 1)
        self.assertFalse((self.workspace / "runtime/ui/admin/obsolete.js").exists())
        self.assertEqual((self.workspace / "runtime/ui/admin/main-new.js").read_bytes(), b"new admin bundle")
        self.assertEqual((self.workspace / "runtime/ui/admin/assets/environment/environment.json").read_bytes(), b"custom config")
        for inventory in ("runtime/SHA256SUMS", "SHA256SUMS"):
            for name, sha in updater.sums(self.workspace / inventory).items():
                self.assertEqual(updater.digest(self.workspace / name), sha)
        for name in ("sinergia-client-doc/src/custom.java", ".replit", ".state/databases/keep"):
            self.assertEqual((self.workspace / name).read_bytes(), before[name])

    def test_modified_obsolete_admin_bundle_is_not_deleted(self):
        self.add_admin()
        self.write(self.workspace / "runtime/ui/admin/obsolete.js", b"local modification")
        before = self.snapshot()
        with self.assertRaisesRegex(ValueError, "modificato"):
            self.apply(commit=True, services_stopped=True)
        self.assertEqual(before, self.snapshot())

    def test_admin_configuration_and_source_payload_are_rejected(self):
        for name in ("runtime/ui/admin/assets/environment/environment.json",
                     "runtime/ui/admin/main.js.map", "runtime/ui/admin/source.ts",
                     "sinergia-client-ui-doc/dist/index.html"):
            with self.subTest(name=name):
                self.assertFalse(updater.allowed(name))

    def test_incomplete_admin_payload_is_rejected(self):
        self.add_admin()
        del self.files["runtime/ui/admin/index.html"]
        manifest = {"format": updater.FORMAT, "files": self.files, "adminUiIncluded": True}
        self.write(self.package / "update.json", json.dumps(manifest).encode())
        with self.assertRaisesRegex(ValueError, "incompleta"):
            self.apply()

    def test_failure_after_admin_deletion_restores_files_config_and_inventories(self):
        self.add_admin()
        before = self.snapshot()
        real = updater.atomic_copy
        def interrupted(source, target):
            if target == self.workspace / "runtime/SHA256SUMS":
                raise OSError("failure after obsolete bundle deletion")
            return real(source, target)
        with patch.object(updater, "atomic_copy", interrupted), self.assertRaises(OSError):
            self.apply(commit=True, services_stopped=True)
        self.assertEqual(before, self.snapshot())

    def test_dry_run_never_changes_files(self):
        before = self.snapshot()
        self.assertFalse(self.apply()["applied"])
        self.assertEqual(self.snapshot(), before)

    def test_apply_preserves_sources_data_and_config_and_updates_cache_and_sums(self):
        result = self.apply(commit=True, services_stopped=True)
        self.assertTrue(result["applied"])
        for name, sha in updater.sums(self.workspace / "runtime/SHA256SUMS").items():
            self.assertEqual(updater.digest(self.workspace / name), sha)
        for name, sha in updater.sums(self.workspace / "SHA256SUMS").items():
            self.assertEqual(updater.digest(self.workspace / name), sha)
        cache = self.workspace / ".state/maven/it/csa/sinergia-utils/1.0.0/sinergia-utils-1.0.0.jar"
        self.assertEqual(cache.read_bytes(), b"new-utils")
        self.assertEqual((self.workspace / "sinergia-client-doc/src/custom.java").read_bytes(), b"preserve source")
        self.assertEqual((self.workspace / ".state/databases/keep").read_bytes(), b"preserve data")
        self.assertEqual((self.workspace / ".replit").read_bytes(), b"preserve configuration")
        self.assertTrue((Path(result["backup"]) / "original/runtime/SHA256SUMS").is_file())

    def test_services_must_be_stopped(self):
        before = self.snapshot()
        with self.assertRaisesRegex(ValueError, "Fermare"):
            self.apply(commit=True)
        self.assertEqual(self.snapshot(), before)

    def test_modified_local_binary_refused(self):
        self.write(self.workspace / "runtime/jars/sinergia-engine.jar", b"custom")
        with self.assertRaisesRegex(ValueError, "modificato"):
            self.apply()

    def test_corrupted_package_refused(self):
        self.write(self.package / "payload/runtime/jars/sinergia-engine.jar", b"corrupted")
        with self.assertRaises(ValueError):
            self.apply()

    def test_editable_modules_cannot_be_overwritten(self):
        self.files["sinergia-client-doc/src/custom.java"] = {"bytes": 0, "sha256": "0" * 64}
        self.save()
        with self.assertRaisesRegex(ValueError, "fuori ambito"):
            self.apply()

    def test_traversal_and_symlink_refused(self):
        with self.assertRaises(ValueError):
            updater.safe(self.workspace, "../outside")
        jar = self.workspace / "runtime/jars/sinergia-engine.jar"
        jar.unlink()
        jar.symlink_to(self.workspace / ".replit")
        with self.assertRaisesRegex(ValueError, "simbolico"):
            self.apply()

    def test_partial_update_rolls_back(self):
        before = self.snapshot()
        real = updater.atomic_copy
        count = 0
        def interrupted(*args):
            nonlocal count
            count += 1
            if count == 3:
                raise OSError("simulated disk failure")
            return real(*args)
        with patch.object(updater, "atomic_copy", interrupted), self.assertRaises(OSError):
            self.apply(commit=True, services_stopped=True)
        self.assertEqual(self.snapshot(), before)


if __name__ == "__main__":
    unittest.main()
