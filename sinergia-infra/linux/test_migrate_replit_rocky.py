import hashlib
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location(
    "migration", Path(__file__).with_name("migrate-replit-rocky.py"))
migration = importlib.util.module_from_spec(spec)
spec.loader.exec_module(migration)


class PackageTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        (self.root / "manifest.json").write_text(json.dumps({
            "format": "sinergia-replit-rocky-db-v1", "tenant": "master"}))
        (self.root / "dump").write_bytes(b"not-real-data")
        self.checksums()

    def checksums(self):
        (self.root / "SHA256SUMS").write_text("".join(
            f"{migration.sha(p)}  {p.name}\n" for p in sorted(self.root.iterdir())
            if p.is_file() and p.name != "SHA256SUMS"))

    def test_complete(self):
        self.assertEqual(migration.verify_package(self.root)["tenant"], "master")

    def test_corruption(self):
        (self.root / "dump").write_bytes(b"changed")
        with self.assertRaises(RuntimeError):
            migration.verify_package(self.root)

    def test_extra_file(self):
        (self.root / "extra").touch()
        with self.assertRaises(RuntimeError):
            migration.verify_package(self.root)

    def test_missing_file(self):
        (self.root / "dump").unlink()
        with self.assertRaises(RuntimeError):
            migration.verify_package(self.root)

    def test_traversal(self):
        (self.root / "SHA256SUMS").write_text("a" * 64 + "  ../dump\n")
        with self.assertRaises(RuntimeError):
            migration.verify_package(self.root)

    def test_symlink(self):
        (self.root / "dump").unlink()
        (self.root / "dump").symlink_to(self.root / "manifest.json")
        self.checksums()
        with self.assertRaises(RuntimeError):
            migration.verify_package(self.root)

    def test_duplicate(self):
        file = self.root / "SHA256SUMS"
        file.write_text(file.read_text() * 2)
        with self.assertRaises(RuntimeError):
            migration.verify_package(self.root)

    def test_wrong_tenant(self):
        (self.root / "manifest.json").write_text(json.dumps({
            "format": "sinergia-replit-rocky-db-v1", "tenant": "another"}))
        self.checksums()
        with self.assertRaises(RuntimeError):
            migration.verify_package(self.root)


class ArgumentTests(unittest.TestCase):
    def test_public_url(self):
        self.assertEqual(migration.valid_url("https://client.example/sinergia/"),
                         "https://client.example/sinergia/")

    def test_bad_urls(self):
        for value in ("http://localhost/", "http://127.0.0.1/", "https://host",
                      "file:///tmp/", "https://user:password@host/",
                      "https://host/?x=1", "https://host/#fragment",
                      "https://host/'/", "https://host/\\", ""):
            with self.subTest(value=value), self.assertRaises(ValueError):
                migration.valid_url(value)

    def test_identifier(self):
        self.assertEqual(migration.identifier("sinergia_test"), '"sinergia_test"')
        for value in ('x";DROP DATABASE y', "../x", "name with spaces", ""):
            with self.assertRaises(ValueError):
                migration.identifier(value)

    def test_active_sql_connection_blocks_switch(self):
        class Fake:
            c = {"database": "sinergia_test"}
            def pg(self, query):
                if "pg_stat_activity" in query:
                    return "1"
                raise AssertionError("Must not execute ALTER DATABASE")
        with self.assertRaises(RuntimeError):
            migration.switch_pg(Fake(), "stage", "previous")

    def test_switch_is_transaction(self):
        calls = []
        class Fake:
            c = {"database": "sinergia_test"}
            def pg(self, query):
                calls.append(query)
                return "0"
        migration.switch_pg(Fake(), "stage", "previous")
        self.assertEqual(len(calls), 2)
        self.assertTrue(calls[-1].startswith("BEGIN;"))
        self.assertTrue(calls[-1].endswith("COMMIT;"))

    def test_disable_email_and_replace_exact_legacy_url(self):
        calls = []
        class Fake:
            def pg(self, query, database):
                calls.append(query)
        migration.corrections(Fake(), "stage", {}, "https://client.example/")
        self.assertIn("SET flg_att='0'", calls[0])
        self.assertIn("'http://localhost/zoon/','https://client.example/'", calls[0])
        self.assertNotIn("DROP", calls[0])

    def test_log_never_prints_driver_stderr(self):
        result = type("Result", (), {"returncode": 1, "stdout": b"",
                                     "stderr": b"CONFIDENTIAL_DRIVER_MESSAGE"})()
        with patch.object(migration.subprocess, "run", return_value=result):
            with self.assertRaises(RuntimeError) as error:
                migration.safe_run(["node", "helper"])
            self.assertNotIn("CONFIDENTIAL", str(error.exception))


if __name__ == "__main__":
    unittest.main()