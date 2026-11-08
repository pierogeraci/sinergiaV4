import unittest
import tempfile
from pathlib import Path
from unittest.mock import Mock, patch

from weakreferences import PREFIX, Regression, owned_record, restricted_payload, validate_manifest


class SafetyContractTest(unittest.TestCase):
    def test_cleanup_ownership_requires_exact_marker_and_unique_persisted_identity(self):
        marker = PREFIX + "run"
        row = {"data": {"title": marker, "itemId": "a" * 24}}
        self.assertEqual(owned_record({"item": row}, marker), "a" * 24)
        for payload in ({"data": {"title": "business", "itemId": "a" * 24}},
                        {"data": {"title": marker, "itemId": "not-an-id"}},
                        [row, {"data": {"title": marker, "itemId": "b" * 24}}]):
            with self.assertRaises(AssertionError):
                owned_record(payload, marker)

    def test_restricted_check_rejects_nested_private_fields_ids_and_values(self):
        case = {"privateFields": ["budget"], "privateValues": ["private-value"],
                "hidden": {"id": "hidden-id", "label": "Hidden project"}}
        restricted_payload({"items": [{"title": "Visible"}]}, case)
        for payload in ({"items": [{"nested": {"budget": 10}}]},
                        {"items": [{"itemId": "hidden-id"}]},
                        {"items": [{"title": "Hidden project"}]},
                        {"items": [{"value": "private-value"}]}):
            with self.assertRaises(AssertionError):
                restricted_payload(payload, case)

    def test_partial_matrix_is_an_error_not_a_successful_skip(self):
        with self.assertRaises(ValueError):
            validate_manifest({"cases": []})

    def test_logout_is_noop_if_login_failed_and_closes_real_session_when_authenticated(self):
        page = Mock()
        runner = Regression(page, "https://test.invalid", {}, "FULL", Path("/tmp/unused"))
        runner.logout()
        page.locator.assert_not_called()
        runner.authenticated = True
        with patch("weakreferences.expect"):
            runner.logout()
        page.locator.assert_any_call('button[aria-label="Profilo"]')
        page.locator.assert_any_call("sinergia-widget-profile button[mat-flat-button]")
        self.assertFalse(runner.authenticated)

    def test_cleanup_never_navigates_for_unknown_identity_or_non_test_marker(self):
        with tempfile.TemporaryDirectory() as folder:
            for identity, marker in ((None, PREFIX + "pending"), ("a" * 24, "business")):
                page = Mock()
                runner = Regression(page, "https://test.invalid", {}, "FULL", Path(folder) / "journal.json")
                runner.owned = [{"id": identity, "marker": marker, "case": {}}]
                with self.assertRaises(AssertionError):
                    runner.cleanup()
                page.goto.assert_not_called()
                page.get_by_role.assert_not_called()
                self.assertEqual(len(runner.owned), 1)

    def test_cleanup_keeps_journal_and_does_not_delete_if_marker_changed(self):
        with tempfile.TemporaryDirectory() as folder:
            page = Mock()
            runner = Regression(page, "https://test.invalid", {}, "FULL", Path(folder) / "journal.json")
            runner.owned = [{"id": "a" * 24, "marker": PREFIX + "owned",
                             "case": {"tab": "Tab", "titleLabel": "Titolo"}}]
            runner.persist_journal()
            with patch("weakreferences.expect") as expectation:
                expectation.return_value.to_have_value.side_effect = AssertionError("Marker changed")
                with self.assertRaises(AssertionError):
                    runner.cleanup()
            self.assertTrue(runner.journal.exists())
            self.assertEqual(len(runner.owned), 1)


if __name__ == "__main__":
    unittest.main()
