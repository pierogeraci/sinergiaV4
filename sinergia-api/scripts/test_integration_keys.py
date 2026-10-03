import datetime as dt
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest


class CredentialLifecycleTest(unittest.TestCase):
    def test_issue_rotate_revoke_without_printing_secrets(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            registry = root / "registry.json"
            tool = Path(__file__).with_name("integration-keys.py")
            base = [sys.executable, str(tool), "--registry", str(registry)]
            args = ["--integration-id", "lab", "--tenant-id", "tenant", "--user-id", "user",
                    "--username", "lab", "--profile-id", "profile",
                    "--expires-at", (dt.datetime.now(dt.timezone.utc) + dt.timedelta(days=1)).isoformat(),
                    "--permission", "POST /v1/api/hl7/postMessageHL7/"]
            first, second = root / "first.key", root / "second.key"
            output = subprocess.check_output(base + ["issue"] + args + ["--key-file", str(first)], text=True)
            self.assertNotIn(first.read_text().strip(), output)
            entries = json.loads(registry.read_text())
            self.assertTrue(entries[0]["enabled"])
            self.assertNotIn(first.read_text().strip().split(".")[1], registry.read_text())
            self.assertEqual(first.stat().st_mode & 0o777, 0o600)
            self.assertEqual(registry.stat().st_mode & 0o777, 0o600)
            subprocess.check_output(base + ["rotate"] + args + ["--key-file", str(second)])
            entries = json.loads(registry.read_text())
            self.assertFalse(entries[0]["enabled"])
            self.assertTrue(entries[1]["enabled"])
            self.assertNotEqual(first.read_text(), second.read_text())
            subprocess.check_output(base + ["revoke", "--integration-id", "lab"])
            self.assertTrue(all(not entry["enabled"] for entry in json.loads(registry.read_text())))
            before = registry.read_text()
            failed = subprocess.run(base + ["rotate"] + args + ["--key-file", str(first)], capture_output=True)
            self.assertNotEqual(failed.returncode, 0)
            self.assertEqual(before, registry.read_text())


if __name__ == "__main__":
    unittest.main()