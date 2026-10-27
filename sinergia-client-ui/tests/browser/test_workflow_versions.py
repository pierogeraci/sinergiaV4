"""Offline controls for the version coexistence scenario and multi-container cleanup."""
import unittest
from xml.etree import ElementTree as ET

from workflow_fixture import NODES, bpmn
from workflow_versions import second_version
from workflow_state import Scenario, safe_failure
import test_workflow_state


class VersionFixtureTest(unittest.TestCase):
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
        self.assertEqual({"_v2" + n for n in NODES}, shapes)
        self.assertTrue(set(NODES).isdisjoint(shapes))
        for task in second.findall(".//b:userTask", ns):
            self.assertTrue(task.get("name").endswith(" V2"))
        self.assertIn('return "YES".equals(esito)', second_version("owned"))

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
