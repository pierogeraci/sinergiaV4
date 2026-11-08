import base64
import importlib.util
import json
from pathlib import Path
import tempfile
import unittest


spec = importlib.util.spec_from_file_location("recover_admin", Path(__file__).with_name("recover-admin.py"))
recovery = importlib.util.module_from_spec(spec)
spec.loader.exec_module(recovery)


class AdminRecoveryTests(unittest.TestCase):
    def test_private_atomic_write(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "config.json"
            path.write_text("old")
            recovery.write_private(path, "new")
            self.assertEqual(path.read_text(), "new")
            self.assertEqual(path.stat().st_mode & 0o777, 0o600)
            self.assertEqual(list(path.parent.glob("*.recovery-*")), [])

    def test_default_bootstrap_needs_no_restart(self):
        text = 'AUTH_MODE="local"\nOTHER="unchanged"\n'
        self.assertEqual(recovery.admin_environment(text), text)

    def test_explicit_list_preserved_and_admin_added_once(self):
        text = 'LOCAL_AUTH_ADMIN_USERS="existing"\nOTHER="unchanged"\n'
        updated = recovery.admin_environment(text)
        self.assertEqual(recovery.env_value(updated, "LOCAL_AUTH_ADMIN_USERS"), "existing,admin")
        self.assertIn('OTHER="unchanged"', updated)
        self.assertEqual(recovery.admin_environment(updated), updated)

    def test_empty_list_supported(self):
        self.assertEqual(recovery.env_value(recovery.admin_environment(
            'LOCAL_AUTH_ADMIN_USERS=""\n'), "LOCAL_AUTH_ADMIN_USERS"), "admin")

    def test_duplicate_config_rejected(self):
        with self.assertRaises(ValueError):
            recovery.admin_environment("LOCAL_AUTH_ADMIN_USERS=a\nLOCAL_AUTH_ADMIN_USERS=b\n")

    def test_sql_preserves_existing_identity_and_uses_lock(self):
        sql = recovery.recovery_sql("$2b$12$" + "a" * 53, "00000000-0000-4000-8000-000000000001")
        self.assertIn("LOCK TABLE", sql)
        self.assertIn("IF n > 1", sql)
        self.assertIn("SET pwd_hash =", sql)
        self.assertNotIn("SET jcr_uuid", sql)
        self.assertNotIn("CREATE ROLE", sql)
        self.assertIn("COMMIT;", sql)

    def test_invalid_hash_rejected(self):
        with self.assertRaises(ValueError):
            recovery.recovery_sql("invalid'; DROP TABLE users;", "00000000-0000-4000-8000-000000000001")

    @staticmethod
    def login(claims):
        body = base64.urlsafe_b64encode(json.dumps(claims).encode()).decode().rstrip("=")
        return {"success": True, "accessToken": "header." + body + ".signature"}

    def test_admin_role_checked(self):
        response = self.login({"preferred_username": "admin", "profile-roles": ["admin"]})
        self.assertTrue(recovery.admin_claims(response))

    def test_missing_role_wrong_subject_or_failed_login_rejected(self):
        for response in [
            {"success": False},
            self.login({"preferred_username": "other", "profile-roles": ["admin"]}),
            self.login({"preferred_username": "admin", "profile-roles": []}),
            self.login({"preferred_username": "admin", "profile-roles": "admin"}),
        ]:
            with self.subTest(response=response):
                with self.assertRaises(ValueError):
                    recovery.admin_claims(response)


if __name__ == "__main__":
    unittest.main()