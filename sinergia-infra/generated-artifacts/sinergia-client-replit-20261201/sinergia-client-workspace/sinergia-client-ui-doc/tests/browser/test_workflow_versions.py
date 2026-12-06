"""Offline controls for the version coexistence scenario and multi-container cleanup."""
import os
from types import SimpleNamespace
import unittest
from xml.etree import ElementTree as ET
from unittest.mock import Mock, patch

from workflow_fixture import NODES, bpmn
from workflow_versions import second_version, version_bpmn, VersionScenario
from workflow_state import Scenario, safe_failure
import test_workflow_state


class VersionFixtureTest(unittest.TestCase):
    def test_restart_assignees_use_distinct_real_enabled_profiles(self):
        runner = object.__new__(VersionScenario)
        runner.args = SimpleNamespace(engine_url="http://engine")
        restricted_anonymous, restricted_authenticated = Mock(), Mock()
        full_anonymous, full_authenticated = Mock(), Mock()
        restricted_anonymous.call.return_value = {"success": True, "accessToken": "restricted-token"}
        restricted_authenticated.call.return_value = [{
            "jcrUUID": "64b000000000000000000001", "enabled": True,
            "current": True, "roleName": "backOffice"},
            {"jcrUUID": "64b000000000000000000003", "enabled": True,
             "current": False, "roleName": "Reviewer"}]
        full_anonymous.call.return_value = {"success": True, "accessToken": "full-token"}
        full_authenticated.call.return_value = [{
            "jcrUUID": "64b000000000000000000002", "enabled": True,
            "current": True, "roleName": "Administrator"}]
        with patch.dict(os.environ, {
                "SINERGIA_E2E_RESTRICTED_USER": "restricted-e2e",
                "SINERGIA_E2E_RESTRICTED_PASSWORD": "restricted-password",
                "SINERGIA_E2E_FULL_USER": "full-e2e",
                "SINERGIA_E2E_FULL_PASSWORD": "full-password"}), \
                patch("workflow_versions.Api", side_effect=[
                    restricted_anonymous, restricted_authenticated,
                    full_anonymous, full_authenticated]) as api:
            runner.resolve_test_assignee()

        self.assertEqual("64b000000000000000000001", runner.assignment_owner)
        self.assertEqual("64b000000000000000000003", runner.alternate_assignment_owner)
        self.assertEqual("64b000000000000000000002", runner.previous_assignment_owner)
        self.assertEqual("restricted-e2e", runner.assignee_username)
        self.assertEqual("full-e2e", runner.previous_profile_username)
        restricted_anonymous.call.assert_called_once_with(
            "POST", "/public/local-auth/login", {
                "username": "restricted-e2e", "password": "restricted-password"})
        restricted_authenticated.call.assert_called_once_with(
            "GET", "/ws-impl/auth/users/profiles",
            extra_headers={"x-username": "restricted-e2e", "x-tenant-id": "master"})
        full_anonymous.call.assert_called_once_with(
            "POST", "/public/local-auth/login", {"username": "full-e2e", "password": "full-password"})
        full_authenticated.call.assert_called_once_with(
            "GET", "/ws-impl/auth/users/profiles",
            extra_headers={"x-username": "full-e2e", "x-tenant-id": "master"})
        self.assertEqual(4, api.call_count)
        self.assertEqual(2, len(runner.assignee_profiles))
        self.assertEqual("restricted-e2e", runner.assignee_username)
        self.assertEqual("full-e2e", runner.previous_profile_username)

    def test_restart_assignee_requires_two_enabled_profiles(self):
        runner = object.__new__(VersionScenario)
        runner.args = SimpleNamespace(engine_url="http://engine")
        anonymous, authenticated = Mock(), Mock()
        anonymous.call.return_value = {"success": True, "accessToken": "local-test-token"}
        authenticated.call.return_value = [{
            "jcrUUID": "64b000000000000000000001", "enabled": True,
            "current": True, "roleName": "backOffice"}]
        with patch.dict(os.environ, {
                "SINERGIA_E2E_RESTRICTED_USER": "restricted-e2e",
                "SINERGIA_E2E_RESTRICTED_PASSWORD": "not-a-real-password"}), \
                patch("workflow_versions.Api", side_effect=[anonymous, authenticated]):
            with self.assertRaisesRegex(AssertionError, "at least two enabled profiles"):
                runner.resolve_test_assignee()

    def test_assigned_item_search_uses_clients_my_items_scope(self):
        runner = object.__new__(VersionScenario)
        runner.assignee_api = Mock()
        runner.assignee_username = "restricted-e2e"
        runner.assignment_owner = "64b000000000000000000001"
        runner.entity_name = "e2e-owned"
        runner.current_assignee_profile = Mock(return_value={"jcrUUID": "profile-current"})
        runner.assignee_api.call.return_value = [{"data": {"titolo": "assigned"}}]

        self.assertEqual([{"data": {"titolo": "assigned"}}], runner.assigned_items())

        runner.assignee_api.call.assert_called_once_with(
            "POST", "/ws-impl/item/search/paged",
            {"entityList": ["e2e-owned"], "pageNumber": 0, "pageSize": 50,
             "filters": [], "searchType": "MY_ITEMS"},
            extra_headers={"x-username": "restricted-e2e", "x-tenant-id": "master",
                           "x-profile-id": "profile-current"})

    def test_transfer_queue_deltas_preserve_unrelated_tasks_for_both_profiles(self):
        runner = object.__new__(VersionScenario)
        runner.assigned_items_for = Mock(side_effect=[
            [{"data": {"titolo": "fixture-item"}}, {"data": {"titolo": "unrelated-full"}}],
            [{"data": {"titolo": "unrelated-restricted"}}],
            [{"data": {"titolo": "unrelated-full"}}],
            [{"data": {"titolo": "fixture-item"}}, {"data": {"titolo": "unrelated-restricted"}}],
        ])
        item = {"marker": "fixture-item"}

        full_after, restricted_after = runner.assert_assignment_transfer(
            Mock(), "full", "profile-full", Mock(), "restricted", "profile-restricted",
            item, ["unrelated-full"], ["fixture-item", "unrelated-restricted"], assigned_to_former=True)
        self.assertEqual(["fixture-item", "unrelated-full"], full_after)
        self.assertEqual(["unrelated-restricted"], restricted_after)

        full_after, restricted_after = runner.assert_assignment_transfer(
            Mock(), "full", "profile-full", Mock(), "restricted", "profile-restricted",
            item, full_after, restricted_after, assigned_to_former=False)
        self.assertEqual(["unrelated-full"], full_after)
        self.assertEqual(["fixture-item", "unrelated-restricted"], restricted_after)
        self.assertEqual(4, runner.assigned_items_for.call_count)

    def test_client_task_list_snapshots_read_rows_and_badge_without_page_navigation(self):
        runner = object.__new__(VersionScenario)
        page = Mock()
        row_links = Mock()
        badge = Mock()
        row_links.all_text_contents.return_value = [" unrelated-b ", "fixture-item", "unrelated-a "]
        badge.inner_text.return_value = "3"
        page.locator.side_effect = [row_links, badge]

        self.assertEqual(["fixture-item", "unrelated-a", "unrelated-b"],
                         runner.client_task_markers(page))
        self.assertEqual(3, runner.client_todo_badge(page))
        self.assertEqual(
            ["sinergia-widget-entity tr[mat-row] a",
             "sinergia-widget-todo-list .mat-badge-content"],
            [call.args[0] for call in page.locator.call_args_list])

    def test_started_task_reassignment_preserves_identity_and_progress(self):
        before = {
            "state": 1, "container": "fixture-container", "process": "fixture-process",
            "instance": 501, "nodes": [("_review", 7)],
            "tasks": [(9001, "InProgress", "restricted-kie-owner"),
                      (9000, "Completed", "system")],
        }
        after = {
            **before,
            "tasks": [(9001, "InProgress", "full-kie-owner"),
                      (9000, "Completed", "system")],
        }

        VersionScenario.assert_started_task_progress_preserved(before, after, 9001)

        for changed in (
                {**after, "state": 2},
                {**after, "nodes": [("_yes", 8)]},
                {**after, "tasks": [(9001, "Reserved", "full-kie-owner"),
                                    (9000, "Completed", "system")]},
                {**after, "tasks": [(9002, "InProgress", "full-kie-owner"),
                                    (9000, "Completed", "system")]}):
            with self.subTest(changed=changed):
                with self.assertRaises(AssertionError):
                    VersionScenario.assert_started_task_progress_preserved(
                        before, changed, 9001)

    def test_browser_assertion_does_not_leak_page_or_account_data(self):
        self.assertEqual("Browser expectation failed", safe_failure(AssertionError(
            'Locator expected to be visible\nAria snapshot:\nprivate account data')))
        self.assertEqual("Wrong version", safe_failure(AssertionError("Wrong version")))

    def test_same_process_key_but_disjoint_nodes_and_labels(self):
        ns = {"b": "http://www.omg.org/spec/BPMN/20100524/MODEL",
              "di": "http://www.omg.org/spec/BPMN/20100524/DI"}
        first, second = ET.fromstring(bpmn("owned")), ET.fromstring(second_version("owned"))
        self.assertEqual(first.find("b:process", ns).get("id"), second.find("b:process", ns).get("id"))
        shapes = {s.get("bpmnElement") for s in second.findall(".//di:BPMNShape", ns)}
        self.assertEqual({"_v2" + n for n in set(NODES) | {"_manual", "_mergeYes"}}, shapes)
        self.assertTrue(set(NODES).isdisjoint(shapes))
        for task in second.findall(".//b:userTask", ns):
            self.assertTrue(task.get("name").endswith(" V2"))
        self.assertIn('return "YES".equals(esito)', second_version("owned"))

    def test_both_versions_catch_the_same_signal_on_their_own_review(self):
        ns = {"b": "http://www.omg.org/spec/BPMN/20100524/MODEL"}
        for xml, prefix in ((version_bpmn("owned"), ""), (second_version("owned"), "_v2")):
            root = ET.fromstring(xml)
            self.assertEqual("e2e.manual", root.find("b:signal", ns).get("name"))
            boundary = root.find(".//b:boundaryEvent", ns)
            self.assertEqual(prefix + "_review", boundary.get("attachedToRef"))
            self.assertEqual("true", boundary.get("cancelActivity"))
            self.assertEqual("manualSignal", boundary.find("b:signalEventDefinition", ns).get("signalRef"))
            flow = next(f for f in root.findall(".//b:sequenceFlow", ns)
                        if f.get("sourceRef") == prefix + "_manual")
            self.assertEqual(prefix + "_mergeYes", flow.get("targetRef"))
            merged = next(f for f in root.findall(".//b:sequenceFlow", ns)
                          if f.get("sourceRef") == prefix + "_mergeYes")
            self.assertEqual(prefix + "_yes", merged.get("targetRef"))

    def test_v2_rejection_node_leads_to_rejected_end_not_approval(self):
        ns = {"b": "http://www.omg.org/spec/BPMN/20100524/MODEL"}
        root = ET.fromstring(second_version("owned"))
        flows = root.findall(".//b:sequenceFlow", ns)
        rejection_targets = [flow.get("targetRef") for flow in flows
                             if flow.get("sourceRef") == "_v2_no"]

        self.assertEqual(["_v2_endNo"], rejection_targets)
        self.assertNotIn("_v2_yes", rejection_targets)

    def test_manual_oracle_reads_persisted_policy_without_reconciling_it_first(self):
        runner = object.__new__(VersionScenario)
        runner.key, runner.rule_name = "a" * 32, "OwnedRule"
        runner.assignment_owner = "64b000000000000000000001"
        runner.previous_assignment_owner = "64b000000000000000000002"
        runner.version_policies = {"container-v1": "policy-v1", "container-v2": "policy-v2"}
        runner.items = [{"id": "a" * 24}, {"id": "b" * 24}]
        runner.assignment_owner = "c" * 24
        runner.previous_assignment_owner = "2" * 24
        runner.assignment_owners = {"a" * 24: "d" * 24, "b" * 24: "e" * 24}
        runner.expected_action_profiles = {"a" * 24: "f" * 24, "b" * 24: "1" * 24}
        code = runner.fixture_rule()
        self.assertIn("sdk.assignTask(item,", code)
        self.assertIn('String owner = "ASSIGN_PREVIOUS".equals(command) ? '
                      '"222222222222222222222222" : assignedOwner;', code)
        self.assertIn('"aaaaaaaaaaaaaaaaaaaaaaaa".equals(item.getId().toHexString())', code)
        self.assertIn('assignedOwner = "dddddddddddddddddddddddd"', code)
        self.assertIn('assignedOwner = "eeeeeeeeeeeeeeeeeeeeeeee"', code)
        self.assertIn('expectedActionProfile = "ffffffffffffffffffffffff"', code)
        self.assertIn('expectedActionProfile = "111111111111111111111111"', code)
        self.assertIn('"ACTOR".equals(command)', code)
        self.assertIn('currentUserInfo.get("currentProfile")', code)
        self.assertIn('sdk.sendSignal(item, "e2e.manual"', code)
        self.assertIn('sdk.getItemById(', code)
        self.assertIn('getActualOwner()', code)
        self.assertIn('"policy-v1".equals(', code)
        self.assertIn('"policy-v2".equals(', code)
        self.assertIn('peers.put(ids[i], sdk.getItemById', code)
        self.assertIn('peers.get(peerId).equals(peer.getTaskSummary())', code)
        self.assertIn('"' + "a" * 24 + '"', code)
        self.assertIn('"' + "b" * 24 + '"', code)
        self.assertNotIn("Map.of", code)
        self.assertNotIn("reconcile", code)

    def test_cleanup_handles_both_versions_even_when_first_abort_fails(self):
        runner = test_workflow_state.CleanupAssertionsTest().runner()
        first = runner.container
        second = first.replace("_1.0.1", "_1.0.2")
        runner.versions = [{"id": "v1", "container": first}, {"id": "v2", "container": second}]
        runner.api.call.side_effect = [
            {"processKey": runner.key, "containerId": first},
            {"processKey": runner.key, "containerId": second},
            None, {"status": "UNPUBLISHED"}, None, {"status": "UNPUBLISHED"}, None,
        ]
        runner.kie.call.side_effect = [RuntimeError("offline"), {"process-instance": []}, None, None]
        with self.assertRaises(AssertionError):
            runner.cleanup()
        self.assertEqual(["abort-owned-active-instances-v1"], runner.report["cleanupErrors"])
        for version, container in (("v1", first), ("v2", second)):
            runner.api.call.assert_any_call("POST", f"/api/bpmn-process/{version}/unpublish")
            runner.kie.call.assert_any_call("GET", f"/containers/{container}", absent=True)
        runner.api.call.assert_any_call("DELETE", "/api/rule/owned-rule")

    def test_cleanup_aborts_only_active_or_suspended_owned_instances(self):
        runner = test_workflow_state.CleanupAssertionsTest().runner()
        runner.kie.call.side_effect = [
            {"process-instance": [{"process-instance-id": state, "process-instance-state": state,
                                   "process-id": runner.key} for state in (1, 2, 3, 4)]}, None, None, None]
        runner.cleanup()
        for state in (1, 4):
            runner.kie.call.assert_any_call(
                "DELETE", f"/containers/{runner.container}/processes/instances/{state}")
        deleted = [c for c in runner.kie.call.call_args_list if c.args[0] == "DELETE"]
        self.assertEqual(2, len(deleted))

    def test_unresolved_version_is_never_aborted_or_unpublished(self):
        runner = test_workflow_state.CleanupAssertionsTest().runner()
        runner.api.call.side_effect = None
        runner.api.call.return_value = {"processKey": "unrelated", "containerId": runner.container}
        with self.assertRaises(AssertionError):
            Scenario.cleanup(runner)
        runner.kie.call.assert_not_called()
        self.assertNotIn(
            unittest.mock.call("POST", "/api/bpmn-process/owned-version/unpublish"),
            runner.api.call.call_args_list)


if __name__ == "__main__":
    unittest.main()
