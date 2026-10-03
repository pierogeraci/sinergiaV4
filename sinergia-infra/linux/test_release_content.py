import hashlib
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch
import zipfile

from common import ports
from release_content import (KEYCLOAK_PROVIDER, WILDFLY_PROVIDER, copy_sql_graph,
                             prepare_business_central, sql_graph)

spec = importlib.util.spec_from_file_location("installer", Path(__file__).with_name("install.py"))
installer = importlib.util.module_from_spec(spec)
spec.loader.exec_module(installer)


def fake_war(path, keycloak=True, wildfly=True, login=True):
    with zipfile.ZipFile(path, "w") as war:
        if keycloak:
            war.writestr(KEYCLOAK_PROVIDER, b"optional")
        if wildfly:
            war.writestr(WILDFLY_PROVIDER, b"local")
        war.writestr("WEB-INF/web.xml", b"<login-config/><security-constraint/>" if login else b"<web-app/>")
        war.writestr("WEB-INF/lib/other-keycloak-library.jar", b"must stay")
        war.writestr("index.html", b"unchanged")


class SqlContent(unittest.TestCase):
    def test_recursive_conditional_graph_and_relative_layout(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp) / "source"
            (root / "schemas").mkdir(parents=True)
            (root / "entry.sql").write_text("\\ir schemas/schema.sql\n\\if false\n\\ir optional.sql\n\\endif\n")
            (root / "schemas/schema.sql").write_text("\\ir nested.sql\n")
            (root / "schemas/nested.sql").write_text("SELECT 1;\n")
            (root / "optional.sql").write_text("SELECT 2;\n")
            self.assertEqual(len(sql_graph(root, ["entry.sql"])), 4)

    def test_missing_cycle_absolute_dynamic_and_cwd_includes_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for text in ("\\ir missing.sql", "\\ir entry.sql", "\\ir /etc/passwd",
                         "\\ir ../outside.sql", "\\ir :variable", "\\i entry.sql"):
                (root / "entry.sql").write_text(text)
                with self.subTest(text=text), self.assertRaises(ValueError):
                    sql_graph(root, ["entry.sql"])

    def test_ui_server_respects_instance_host_and_port(self):
        repo = Path(os.environ.get("SINERGIA_SOURCE", Path(__file__).resolve().parents[2]))
        script = repo / "sinergia-infra/scripts/serve-ui.js"
        if os.environ.get("SINERGIA_RELEASE"):
            script = Path(os.environ["SINERGIA_RELEASE"]) / "bin/serve-ui.js"
        with tempfile.TemporaryDirectory() as tmp:
            (Path(tmp) / "index.html").write_text("<html></html>")
            code = ("require('node:http').Server.prototype.listen=function(port,host){"
                    "console.log(JSON.stringify({port,host}));return this;};"
                    "process.argv=['node',process.argv[1],'client',process.argv[2]];"
                    "require(process.argv[1]);")
            result = subprocess.run(["node", "-e", code, str(script), tmp], check=True,
                                    capture_output=True, text=True,
                                    env={**os.environ, "SINERGIA_UI_PORT": "15000",
                                         "SINERGIA_UI_HOST": "127.0.0.1"})
            self.assertEqual(json.loads(result.stdout), dict(port=15000, host="127.0.0.1"))

    def test_current_source_graph_is_copied_byte_for_byte(self):
        repo = Path(os.environ.get("SINERGIA_SOURCE", Path(__file__).resolve().parents[2]))
        if not (repo / "sinergia-infra/db/postgres/install.sql").exists():
            self.skipTest("Source comparison requires SINERGIA_SOURCE")
        with tempfile.TemporaryDirectory() as tmp:
            target = Path(tmp)
            copy_sql_graph(repo, target)
            graph = sql_graph(target)
            self.assertTrue(any(p.name == "upgrade-history-identity.sql" for p in graph))
            self.assertTrue(any(p.name == "client-app-preferences.sql" for p in graph))
            self.assertEqual(graph, sql_graph(repo))
            for relative in graph:
                self.assertEqual((target / relative).read_bytes(), (repo / relative).read_bytes())


class BusinessCentralContent(unittest.TestCase):
    def test_only_optional_provider_removed_original_and_login_preserved(self):
        with tempfile.TemporaryDirectory() as tmp:
            original, deployment = Path(tmp) / "original.war", Path(tmp) / "deployment.war"
            fake_war(original)
            before = original.read_bytes()
            prepare_business_central(original, deployment)
            self.assertEqual(original.read_bytes(), before)
            self.assert_war_contents(original, deployment)
            with self.assertRaises(ValueError):
                prepare_business_central(original, original)

    def assert_war_contents(self, original, deployment):
        with zipfile.ZipFile(original) as vendor, zipfile.ZipFile(deployment) as local:
            self.assertEqual(set(local.namelist()), set(vendor.namelist()) - {KEYCLOAK_PROVIDER})
            self.assertIn(WILDFLY_PROVIDER, local.namelist())
            for name in local.namelist():
                self.assertEqual(local.read(name), vendor.read(name), name)

    def test_unexpected_war_rejected_not_silently_patched(self):
        with tempfile.TemporaryDirectory() as tmp:
            original, deployment = Path(tmp) / "original.war", Path(tmp) / "deployment.war"
            for omitted in ("keycloak", "wildfly", "login"):
                fake_war(original, **{omitted: False})
                with self.subTest(omitted=omitted), self.assertRaises(ValueError):
                    prepare_business_central(original, deployment)

    def test_setup_wildfly_uses_prepared_copy_only_for_business_central(self):
        with tempfile.TemporaryDirectory() as tmp:
            root, release, conf = [Path(tmp) / name for name in ("instance", "release", "conf")]
            (release / "runtime").mkdir(parents=True)
            (release / "maven").mkdir()
            for suffix in ("jar", "pom"):
                (release / f"maven/sinergia-workflows-1.0.0.{suffix}").write_text("fixture")
            fake_war(release / "runtime/business-central.war")
            (release / "runtime/kie-server.war").write_bytes(b"original kie")

            def extract(archive, home, strip=False):
                (home / "standalone/configuration").mkdir(parents=True)
                (home / "standalone/deployments").mkdir()
                (home / "standalone/configuration/standalone-full.xml").write_text('port="4712" port="4713"')

            with patch.object(installer, "extract", side_effect=extract):
                installer.setup_wildfly(root, conf, dict(name="test", ports=ports(0), kie_password="fixture"), release)
            self.assert_war_contents(release / "runtime/business-central.war",
                                     root / "business-central/standalone/deployments/business-central.war")
            self.assertEqual((root / "kie/standalone/deployments/kie-server.war").read_bytes(), b"original kie")
            self.assertTrue((root / "business-central/standalone/deployments/business-central.war.dodeploy").is_file())
            self.assertEqual((conf / "business-central.env").stat().st_mode & 0o777, 0o600)
            self.assertEqual((root / "maven-settings.xml").stat().st_mode & 0o777, 0o640)


@unittest.skipUnless(os.environ.get("SINERGIA_RELEASE"), "Set SINERGIA_RELEASE for distributed-content checks")
class DistributedContent(BusinessCentralContent):
    def setUp(self):
        self.release = Path(os.environ["SINERGIA_RELEASE"]).resolve()
        self.repo = Path(os.environ["SINERGIA_SOURCE"]).resolve()

    def test_distributed_sql_and_source_tools_match(self):
        graph = sql_graph(self.release / "sql")
        self.assertEqual(graph, sql_graph(self.repo))
        for relative in graph:
            self.assertEqual((self.release / "sql" / relative).read_bytes(), (self.repo / relative).read_bytes())
        for file in (self.repo / "sinergia-infra/linux").iterdir():
            if file.suffix in (".py", ".sh", ".js") or file.name in ("package.json", "package-lock.json"):
                self.assertEqual((self.release / "bin" / file.name).read_bytes(), file.read_bytes())
        for source in ("sinergia-infra/scripts/serve-ui.js", "sinergia-infra/scripts/provision-sinergia-kie.js",
                       "sinergia-infra/db/mongodb/init-sinergia-engine.js"):
            self.assertEqual((self.release / "bin" / Path(source).name).read_bytes(), (self.repo / source).read_bytes())

    def test_real_vendor_war_local_preparation(self):
        original = self.release / "runtime/business-central.war"
        def digest():
            with original.open("rb") as stream:
                return hashlib.file_digest(stream, "sha256").hexdigest()
        before = digest()
        with tempfile.TemporaryDirectory() as tmp:
            deployment = Path(tmp) / "business-central.war"
            prepare_business_central(original, deployment)
            self.assert_war_contents(original, deployment)
        self.assertEqual(digest(), before)

    def test_runtime_lock_matches_unmodified_vendor_files(self):
        lock = json.loads((self.release / "runtime/runtime-lock.json").read_text())
        for name, record in lock.items():
            with (self.release / "runtime" / name).open("rb") as stream:
                self.assertEqual(hashlib.file_digest(stream, "sha256").hexdigest(), record["sha256"])

    def test_no_private_state_is_distributed(self):
        for file in self.release.rglob("*"):
            if file.is_file():
                self.assertNotIn(file.suffix, (".pem", ".dump", ".env"))
                self.assertNotIn(file.name, ("instance.json", "access.txt", "mongo-key", "mongo.conf", "maven-settings.xml"))
        self.assertEqual(json.loads((self.release / "release.json").read_text())["installMode"], "empty-databases")

    def test_lockfile_dependencies_are_installed(self):
        result = subprocess.run(["node", "-e", "require('mongodb');require('bcryptjs')"],
                                cwd=self.release / "bin", capture_output=True)
        self.assertEqual(result.returncode, 0, result.stderr.decode())


if __name__ == "__main__":
    unittest.main()