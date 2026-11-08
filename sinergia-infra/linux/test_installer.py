import hashlib
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

from common import SERVICES, mongo_uri, paths, ports, unit, verify

spec = importlib.util.spec_from_file_location("installer", Path(__file__).with_name("install.py"))
installer = importlib.util.module_from_spec(spec)
spec.loader.exec_module(installer)


class InstallerContracts(unittest.TestCase):
    def config(self):
        return dict(name="test", user="sinergia-test", tenant="master", database="sinergia_test",
                    ports=ports(0), pg_password="example", mongo_password="example",
                    mongo_admin_password="example", kie_password="example", internal_key="example")

    def test_unique_and_shifted_ports(self):
        self.assertEqual(len(ports(0)), len(set(ports(0).values())))
        for key, port in ports(0).items():
            self.assertEqual(ports(10000)[key], port + 10000)

    def test_instance_name_traversal_rejected(self):
        for value in ("../test", "", "test name", "test;id", "A"):
            with self.assertRaises(ValueError):
                paths(value)

    def test_bounds(self):
        for offset in (-1, 20001):
            with self.assertRaises(ValueError):
                ports(offset)

    def test_processes_are_independent_and_persistent(self):
        for service in SERVICES:
            text = unit(self.config(), service, "/bin/true", "/opt/sinergia-test")
            self.assertIn("Restart=always", text)
            self.assertIn("StartLimitIntervalSec=0", text)
            self.assertIn("StandardOutput=journal", text)
            for forbidden in ("Requires=", "BindsTo=", "PartOf=", "ExecStopPost="):
                self.assertNotIn(forbidden, text)

    def test_selinux_exception_is_postgres_only(self):
        for service in SERVICES:
            text = unit(self.config(), service, "/bin/true", "/opt/sinergia-test")
            expected = "false" if service == "postgres" else "true"
            self.assertIn(f"NoNewPrivileges={expected}\n", text)
            self.assertIn("UMask=0027", text)
            self.assertIn("PrivateTmp=true", text)

    def test_runtime_permissions_are_targeted(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for relative in ("runtime", "runtime/jdk11", "runtime/jdk11/bin", "runtime/jdk24"):
                (root / relative).mkdir(mode=0o700)
            (root / "runtime/jdk24").chmod(0o770)
            for relative in ("mongo.conf", "maven-settings.xml", "data/mongo-key",
                             "conf/instance.json", "conf/private_pkcs8.pem"):
                (root / relative).parent.mkdir(parents=True, exist_ok=True)
                (root / relative).write_text("test fixture")
                (root / relative).chmod(0o600)
            binary = root / "runtime/jdk11/bin/java"
            binary.write_text("fixture")
            binary.chmod(0o755)
            with patch.object(installer, "run") as run:
                installer.grant_runtime_access(root, "sinergia-test")
            for relative in ("mongo.conf", "maven-settings.xml"):
                self.assertEqual((root / relative).stat().st_mode & 0o777, 0o640)
                run.assert_any_call("chgrp", "sinergia-test", root / relative)
            for relative in ("runtime", "runtime/jdk11", "runtime/jdk11/bin", "runtime/jdk24"):
                self.assertEqual((root / relative).stat().st_mode & 0o777, 0o750)
                run.assert_any_call("chgrp", "sinergia-test", root / relative)
            for relative in ("data/mongo-key", "conf/instance.json", "conf/private_pkcs8.pem"):
                self.assertEqual((root / relative).stat().st_mode & 0o777, 0o600)
                self.assertFalse(any(root / relative in call.args for call in run.call_args_list))
            self.assertEqual(binary.stat().st_mode & 0o777, 0o755)
            run.assert_any_call("chown", "-R", "root:root", root / "runtime")

    def test_environment_files_remain_private(self):
        with tempfile.TemporaryDirectory() as tmp:
            file = Path(tmp) / "service.env"
            installer.envfile(file, {"EXAMPLE": "not-a-secret"})
            self.assertEqual(file.stat().st_mode & 0o777, 0o600)

    def test_dump_uri_does_not_fix_a_database(self):
        self.assertIn("/?authSource", mongo_uri(self.config(), True))
        self.assertIn("/master?", mongo_uri(self.config()))

    def test_manifest_rejects_modified_content(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "a").write_text("a")
            (root / "SHA256SUMS").write_text(hashlib.sha256(b"a").hexdigest() + "  a\n")
            verify(root)
            (root / "a").write_text("b")
            with self.assertRaises(ValueError):
                verify(root)

    def test_manifest_rejects_traversal(self):
        with tempfile.TemporaryDirectory() as tmp:
            (Path(tmp) / "SHA256SUMS").write_text("00  ../outside\n")
            with self.assertRaises(ValueError):
                verify(tmp)

    def test_env_and_secret_contract(self):
        env = installer.environment(self.config(), Path("/opt/sinergia-test"), Path("/etc/sinergia/test"))
        self.assertEqual(env["SPRING_LIQUIBASE_ENABLED"], "false")
        self.assertEqual(env["SPRING_JPA_HIBERNATE_DDL_AUTO"], "none")
        self.assertEqual(env["AUTH_MODE"], "local")
        self.assertIn("directConnection=true", env["SPRING_DATA_MONGODB_URI"])
        self.assertIn("127.0.0.1", env["POSTGRES_URI"])

    def test_empty_and_restore_paths_are_explicit(self):
        source = Path(__file__).with_name("install.py").read_text()
        self.assertIn('p.add_argument("--restore"', source)
        self.assertNotIn("DROP DATABASE", source)
        self.assertNotIn("--drop", source)
        self.assertNotIn("setenforce", source)


if __name__ == "__main__":
    unittest.main()