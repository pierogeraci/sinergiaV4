import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile


SPEC = importlib.util.spec_from_file_location(
    "backup_comparison", Path(__file__).with_name("backup-databases-for-comparison.py"))
backup = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(backup)


class BackupComparisonTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.output = Path(self.temp.name) / "audit.zip"
        self.config = {
            "name": "test", "user": "sinergia-test", "tenant": "master",
            "ports": {"postgres": 15432, "mongo": 37017},
            "mongo_admin_password": "fake-private-password",
        }
        self.commands = []
        self.mongo_names = ["master", "SinergiaEngine", "admin"]
        self.databases = [{"name": "sinergia_test", "connectable": True},
                          {"name": "postgres", "connectable": True},
                          {"name": "odd=name with spaces", "connectable": True}]
        original_read = Path.read_text

        def read(path, *args, **kwargs):
            if path == Path("/etc/sinergia/test/instance.json"):
                return json.dumps(self.config)
            return original_read(path, *args, **kwargs)

        for mock in (
            patch.object(backup.os, "geteuid", return_value=0),
            patch.object(backup.shutil, "which", return_value="/fake/bin"),
            patch.object(Path, "read_text", read),
            patch.object(backup, "run", side_effect=self.fake_run),
            patch.dict(backup.os.environ, {}, clear=True),
        ):
            mock.start()
            self.addCleanup(mock.stop)
        old_umask = backup.os.umask(0o077)
        self.addCleanup(backup.os.umask, old_umask)

    def fake_run(self, command, *, output=None):
        self.commands.append(command)
        if "--version" in command:
            return b"fake tool version\n"
        if "psql" in command:
            return json.dumps(self.databases).encode()
        if output is not None:
            output.write(b"fake dump contents\n")
            return None
        if command[0] == "mongodump":
            private = Path(next(arg.split("=", 1)[1] for arg in command
                                if arg.startswith("--config=")))
            self.assertEqual(private.stat().st_mode & 0o777, 0o600)
            self.assertIn("fake-private-password", private.read_text())
            destination = Path(next(arg.split("=", 1)[1] for arg in command
                                    if arg.startswith("--out=")))
            for name in self.mongo_names:
                (destination / name).mkdir(parents=True)
                (destination / name / "collection.bson.gz").write_bytes(b"fake BSON")
                (destination / name / "collection.metadata.json.gz").write_bytes(b"fake metadata")
        return b""

    def test_complete_zip_inventory_checksums_and_confidentiality(self):
        result = backup.export("test", self.output)
        self.assertEqual(result, self.output)
        self.assertEqual(result.stat().st_mode & 0o777, 0o600)
        with zipfile.ZipFile(result) as bundle:
            self.assertIsNone(bundle.testzip())
            names = bundle.namelist()
            self.assertIn("postgres/globals.sql", names)
            self.assertIn("mongo/admin/collection.bson.gz", names)
            self.assertFalse(any("private" in name or "instance.json" in name for name in names))
            manifest = json.loads(bundle.read("manifest.json"))
            self.assertEqual(len(manifest["postgres"]), 3)
            self.assertEqual(manifest["format"], "database-comparison-only")
            self.assertIn("no coordinated snapshot", manifest["consistency"])
            self.assertNotIn(b"fake-private-password", bundle.read("manifest.json"))
            for line in bundle.read("SHA256SUMS").decode().splitlines():
                expected, name = line.split("  ", 1)
                import hashlib
                self.assertEqual(expected, hashlib.sha256(bundle.read(name)).hexdigest())
        self.assertEqual(list(Path(self.temp.name).iterdir()), [self.output])
        self.assertTrue(any("PGDATABASE=odd=name with spaces" in cmd for cmd in self.commands))
        self.assertFalse(any("systemctl" in cmd for cmd in self.commands))
        self.assertFalse(any("--no-acl" in cmd or "--no-owner" in cmd for cmd in self.commands))

    def test_existing_zip_not_overwritten(self):
        self.output.write_bytes(b"original")
        with self.assertRaises(RuntimeError):
            backup.export("test", self.output)
        self.assertEqual(self.output.read_bytes(), b"original")
        self.assertEqual(self.commands, [])

    def test_dangling_symlink_not_overwritten(self):
        self.output.symlink_to(Path(self.temp.name) / "missing")
        with self.assertRaises(RuntimeError):
            backup.export("test", self.output)
        self.assertTrue(self.output.is_symlink())

    def test_mongo_missing_engine_fails_without_zip(self):
        self.mongo_names = ["master"]
        with self.assertRaises(RuntimeError):
            backup.export("test", self.output)
        self.assertFalse(self.output.exists())
        self.assertEqual(list(Path(self.temp.name).iterdir()), [])

    def test_nonconnectable_database_fails_without_zip(self):
        self.databases[0]["connectable"] = False
        with self.assertRaises(RuntimeError):
            backup.export("test", self.output)
        self.assertFalse(self.output.exists())

    def test_dump_failure_does_not_produce_success_zip(self):
        with patch.object(backup, "run", side_effect=RuntimeError("fake failure")):
            with self.assertRaises(RuntimeError):
                backup.export("test", self.output)
        self.assertEqual(list(Path(self.temp.name).iterdir()), [])

    def test_invalid_instance_refused(self):
        with self.assertRaises(RuntimeError):
            backup.export("../invalid", self.output)
        self.assertEqual(self.commands, [])

    def test_without_root_refused(self):
        with patch.object(backup.os, "geteuid", return_value=1000):
            with self.assertRaises(RuntimeError):
                backup.export("test", self.output)


if __name__ == "__main__":
    unittest.main()