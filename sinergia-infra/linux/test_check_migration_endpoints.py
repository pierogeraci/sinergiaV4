import importlib.util
import contextlib
import io
import json
from pathlib import Path
import unittest
from unittest.mock import patch


spec = importlib.util.spec_from_file_location(
    "check_endpoints", Path(__file__).with_name("check-migration-endpoints.py"))
check = importlib.util.module_from_spec(spec)
spec.loader.exec_module(check)


class EndpointTests(unittest.TestCase):
    def test_credentials_and_all_url_suffixes_are_omitted(self):
        result = check.endpoint("https://admin:secret@example.test:8443/secret?token=abc#private")
        self.assertEqual(result["origin"], "https://example.test:8443")
        for secret in ("admin", "secret", "abc", "private"):
            self.assertNotIn(secret, str(result))

    def test_local_and_ipv6(self):
        for url in ("http://localhost:18180/x", "http://127.0.0.1:8085/ws-impl",
                    "http://[::1]:8085/x"):
            self.assertTrue(check.endpoint(url)["local"])
        self.assertFalse(check.endpoint("https://remote.test")["local"])

    def test_invalid_or_missing_url_never_echoed(self):
        for value in (None, "", "http://example.test:secret", "http://\nsecret\x00/",
                      "mongodb://user:secret@host"):
            self.assertIsNone(check.endpoint(value)["origin"])
            self.assertNotIn("secret", str(check.endpoint(value)))

    def test_bare_host(self):
        self.assertIn("localhost", check.endpoint("localhost")["origin"])

    def test_report_allowlist_and_no_paths(self):
        rows = [{"id": 1, "organization": 1, "host": "http://localhost",
                 "port": "8085", "domain": "localhost", "web_path": "/secret",
                 "password": "never-print"}]
        mongo = [{"collection": "KieServerConfig", "documents": [
            {"tenantId": "master", "url": "http://u:never-print@localhost:18180/x",
             "password": "never-print"}]}]
        result = check.inspect(rows, mongo)
        self.assertNotIn("never-print", str(result))
        self.assertNotIn("/secret", str(result))
        self.assertTrue(result["read_only"])
        self.assertTrue(result["limits"])

    def test_pg_explicit_read_only_and_mongo_projection(self):
        self.assertIn("BEGIN READ ONLY", check.SQL)
        self.assertNotIn("pwd_utn_adm", check.SQL)
        self.assertIn("projection:", check.MONGO_JS)
        self.assertNotIn("password: 1", check.MONGO_JS)
        for operation in ("insertOne", "updateOne", "deleteMany", "createIndex"):
            self.assertNotIn(operation, check.MONGO_JS)

    def test_command_failure_hides_driver_error(self):
        import subprocess
        with patch.object(check.subprocess, "run", return_value=subprocess.CompletedProcess(
                [], 1, stdout="token-secret", stderr="password-secret")):
            with self.assertRaises(RuntimeError) as error:
                check.execute(["driver"])
        self.assertNotIn("secret", str(error.exception))

    def test_complete_cli_emits_only_sanitized_report(self):
        pg = [{"id": 1, "organization": 1, "host": "http://localhost",
               "port": "8085", "domain": "localhost", "web_path": "/secret"}]
        mongo = [{"collection": "KieServerConfig", "documents": [
            {"tenantId": "master", "url": "http://u:hidden@localhost:18180/?token=private"}]}]
        output = io.StringIO()
        with patch.object(check.sys, "argv", ["check", "--replit"]), \
                patch.object(check, "connection", return_value=(["psql"], "fake", Path("/module"))), \
                patch.object(Path, "is_dir", return_value=True), \
                patch.object(check, "execute", side_effect=[json.dumps(pg), json.dumps(mongo)]) as run, \
                contextlib.redirect_stdout(output):
            check.main()
        report = json.loads(output.getvalue())
        self.assertEqual(len(report["postgres"]), 1)
        self.assertNotIn("hidden", output.getvalue())
        self.assertNotIn("private", output.getvalue())
        self.assertIn("BEGIN READ ONLY", run.call_args_list[0].kwargs["data"])
        self.assertEqual(json.loads(run.call_args_list[1].kwargs["data"])["uri"], "fake")

    def test_replit_refuses_implicit_runtime(self):
        from types import SimpleNamespace
        with patch.dict(check.os.environ, {}, clear=True):
            with self.assertRaises(RuntimeError):
                check.connection(SimpleNamespace(replit=True))

    def test_timeout_is_explicit_without_sensitive_details(self):
        import subprocess
        with patch.object(check.subprocess, "run",
                          side_effect=subprocess.TimeoutExpired(["secret"], 60)):
            with self.assertRaises(RuntimeError) as error:
                check.execute(["driver"])
        self.assertNotIn("secret", str(error.exception))


if __name__ == "__main__":
    unittest.main()