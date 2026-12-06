"""Offline guards for real-JVM restart and persistence orchestration."""
import json
from contextlib import nullcontext
from pathlib import Path
from types import SimpleNamespace
import unittest
from unittest.mock import Mock, patch

from workflow_restart import KieRestart
from workflow_versions import VersionScenario


class RestartTest(unittest.TestCase):
    def runner(self):
        return KieRestart("/cache/wildfly", "127.0.0.1:20090", timeout=10)

    @patch("workflow_restart.subprocess.run")
    def test_management_uses_only_shutdown_restart_not_infrastructure(self, run):
        run.return_value = SimpleNamespace(returncode=0, stdout=json.dumps(
            {"outcome": "success", "result": 123}))
        runner = self.runner()
        self.assertEqual(123, runner.started_at())
        runner.operation(":shutdown(restart=true)")
        command = run.call_args.args[0]
        self.assertEqual("--command=:shutdown(restart=true)", command[-1])
        self.assertIn("/cache/wildfly/bin/jboss-cli.sh", command)
        self.assertTrue(run.call_args.kwargs["capture_output"])
        self.assertEqual("/cache/jdk11", run.call_args.kwargs["env"]["JAVA_HOME"])

    @patch("workflow_restart.subprocess.run")
    def test_management_diagnostics_never_include_output(self, run):
        run.return_value = SimpleNamespace(returncode=1, stdout="private server data")
        with self.assertRaisesRegex(AssertionError, "^KIE management operation failed$"):
            self.runner().started_at()

    @patch("workflow_restart.time.sleep")
    def test_waits_for_new_jvm_and_both_started_containers(self, sleep):
        runner = self.runner()
        runner.started_at = Mock(side_effect=[100, 100, AssertionError("offline"), 200, 200])
        runner.operation = Mock()
        kie = Mock()
        kie.call.side_effect = [
            {"result": {"kie-container": {"status": "STARTED"}}},
            {"result": {"kie-container": {"status": "CREATING"}}},
            {"result": {"kie-container": {"status": "STARTED"}}},
            {"result": {"kie-container": {"status": "STARTED"}}}]
        evidence = runner.restart(kie, ["v1", "v2"])
        runner.operation.assert_called_once_with(":shutdown(restart=true)")
        self.assertGreater(evidence["currentJvmStart"], evidence["previousJvmStart"])
        self.assertFalse(evidence["databaseRestore"])
        self.assertEqual(3, sleep.call_count)

    @patch("workflow_restart.time.monotonic", side_effect=[0, 0, 11])
    @patch("workflow_restart.time.sleep")
    def test_same_jvm_cannot_pass(self, sleep, clock):
        runner = self.runner()
        runner.started_at = Mock(return_value=100)
        runner.operation = Mock()
        kie = Mock()
        with self.assertRaisesRegex(AssertionError, "did not restart"):
            runner.restart(kie, ["v1", "v2"])
        kie.call.assert_not_called()

    def scenario(self):
        runner = object.__new__(VersionScenario)
        runner.key, runner.rule_name = "e2eChart" + "a" * 31 + "b", "OwnedRule"
        runner.assignment_owner = runner.key[-24:][::-1]
        runner.items = [
            {"id": "item-v1", "instance": 10, "container": "v1", "branch": "v1",
             "expectedNode": "_review"},
            {"id": "sentinel", "instance": 11, "container": "v1", "branch": "sentinel",
             "expectedNode": "_review"},
            {"id": "item-v2", "instance": 12, "container": "v2", "branch": "v2",
             "expectedNode": "_review"}]
        runner.version_policies = {"v1": "policy-v1", "v2": "policy-v2"}
        runner.args = SimpleNamespace(wildfly_home=Path("/cache/wildfly"), kie_controller="local",
                                      restart_kie=False)
        runner.report = {"checks": []}
        for method in ("install_oracle", "open_item", "action", "journal",
                       "nonterminal_action_with_lost_response_retry"):
            setattr(runner, method, Mock())
        runner.kie = Mock()
        return runner

    def snapshots(self, runner):
        return [{"state": 1, "container": item["container"], "process": runner.key,
                 "instance": item["instance"], "nodes": [("_review", 1)],
                 "tasks": [(item["instance"] + 100, "Reserved", runner.key[-24:])]}
                for item in runner.items]

    @patch("workflow_versions.KieRestart")
    def test_first_restart_checks_in_progress_task_and_persisted_baselines(self, restart):
        runner = self.scenario()
        states = self.snapshots(runner)
        states[0]["tasks"] = [(110, "InProgress", runner.key[-24:])]
        states[0]["nodes"] = [("_yes", 1)]
        runner.items[0]["expectedNode"] = "_yes"
        runner.snapshot = Mock(side_effect=states + states)
        restart.return_value.restart.return_value = {"currentJvmStart": 200, "previousJvmStart": 100}
        after = runner.restart_with_open_instances(Mock(), runner.items[1])
        self.assertTrue(runner.report["restart"]["completed"])
        self.assertEqual(states, after)
        self.assertEqual(2, sum(call.args[1] == "Verifica persistenza collaudo"
                                for call in runner.action.call_args_list))
        self.assertEqual(3, len(runner.restart_baselines))
        self.assertEqual("InProgress", runner.restart_baselines[0]["status"])
        code = runner.fixture_rule()
        self.assertIn('if ("CHECK".equals(command))', code)
        for item in runner.items:
            self.assertIn(f'sdk.getItemById("{item["id"]}"', code)
        for reason in (
                "Restart oracle: persisted identity mismatch",
                "Restart oracle: persisted task summary missing",
                "Restart oracle: application owner mismatch",
                "Restart oracle: workflow node mismatch",
                "Restart oracle: workflow policy mismatch"):
            self.assertIn(reason, code)
        self.assertNotEqual(runner.key[-24:], runner.assignment_owner)

    @patch("workflow_versions.KieRestart")
    def test_second_restart_checks_signaled_tasks_and_keeps_sentinel_unchanged(self, restart):
        runner = self.scenario()
        states = self.snapshots(runner)
        for index, node, owner in (
                (0, "_yes", "new-owner-v1"),
                (1, "_review", runner.key[-24:]),
                (2, "_v2_yes", "new-owner-v2")):
            states[index]["nodes"] = [(node, index + 1)]
            status = "InProgress" if index == 0 else "Reserved"
            states[index]["tasks"] = [(states[index]["instance"] + 200, status, owner)]
            runner.items[index]["expectedNode"] = node
        runner.snapshot = Mock(side_effect=states + states)
        runner.report["restart"] = {"completed": True, "after": states}
        restart.return_value.restart.return_value = {
            "currentJvmStart": 300, "previousJvmStart": 200, "databaseRestore": False}

        runner.restart_after_manual_commands(Mock(), states)

        self.assertTrue(runner.report["secondRestart"]["completed"])
        self.assertTrue(runner.report["secondRestart"]["persistedTaskOwnerNodeAndPolicyChecked"])
        self.assertTrue(runner.report["secondRestart"]["sameTasksAsFirstRestart"])
        self.assertEqual(["v1", "v2"], runner.report["secondRestart"]["signaledVersions"])
        self.assertEqual(states, runner.report["secondRestart"]["before"])
        self.assertEqual(states, runner.report["secondRestart"]["after"])
        restart.return_value.restart.assert_called_once_with(runner.kie, ["v1", "v2"])
        self.assertEqual(
            [runner.assignment_owner, runner.key[-24:], runner.assignment_owner],
            [item["owner"] for item in runner.restart_baselines])
        self.assertTrue(all(item["checkOwner"] for item in runner.restart_baselines))
        self.assertEqual("InProgress", runner.restart_baselines[0]["status"])
        self.assertEqual([{
            "item": runner.items[0]["id"], "taskId": states[0]["instance"] + 200,
            "status": "InProgress", "owner": runner.assignment_owner,
            "kieOwner": "new-owner-v1", "node": "_yes", "policy": "policy-v1",
        }], runner.report["secondRestart"]["resumedTasks"])
        self.assertEqual(states, runner.report["restart"]["after"])
        self.assertEqual(states, runner.report["secondRestart"]["before"])
        self.assertEqual(states, runner.report["secondRestart"]["after"])
        code = runner.fixture_rule()
        self.assertIn(f'java.util.Objects.equals("{runner.assignment_owner}"', code)
        self.assertIn(f'java.util.Objects.equals("{runner.key[-24:]}"', code)
        for node in ("_yes", "_v2_yes", "_review"):
            self.assertIn(
                f'!"{node}".equals(persisted.getTaskSummary().getZoonWorkflowNode().getUniqueId())',
                code)

    def test_manual_commands_assigns_the_active_successor_before_second_restart(self):
        runner = self.scenario()
        runner.args.restart_kie = True
        runner.signal_with_lost_response_reload = Mock()
        target, *others = runner.items
        runner.chart = Mock(side_effect=lambda _page, item, node, completed=False:
                            item.update(expectedNode=node))
        unchanged = {"state": 1, "tasks": []}
        runner.snapshot = Mock(side_effect=[
            unchanged, unchanged,  # peers before either command
            {"tasks": [(101, "Reserved", "kie-review-owner")]},  # review task
            unchanged, unchanged,  # peers after initial assignment
            {"tasks": [(202, "Reserved", "kie-successor-owner")]},  # new task
            {"tasks": [(202, "InProgress", "kie-successor-owner")]},  # started successor
            unchanged, unchanged,  # peers after signal and reassignment
        ])

        runner.manual_commands(Mock(), target, others)

        self.assertEqual(
            ["Riassegna collaudo", "Riassegna collaudo"],
            [call.args[1] for call in runner.action.call_args_list])
        runner.signal_with_lost_response_reload.assert_called_once_with(
            runner.action.call_args.args[0], target)
        self.assertEqual(["_review", "_yes", "_yes"],
                         [call.args[2] for call in runner.chart.call_args_list])
        result = runner.report["checks"][-1]
        self.assertEqual(["assignTask", "sendSignal", "sendSignal(retry)",
                          "assignTask(successor)", "startTask"],
                         result["manualCommands"])
        self.assertEqual(202, result["postSignalTaskId"])
        self.assertEqual("InProgress", result["postSignalTaskStatus"])
        self.assertEqual(202, target["resumeTaskId"])
        self.assertEqual("kie-successor-owner", target["resumeKieOwner"])
        runner.kie.call.assert_called_once_with(
            "PUT", "/containers/v1/tasks/202/states/started", {})
        self.assertTrue(result["activeSuccessorOwnerChecked"])
        self.assertEqual("_yes", result["postSignalNode"])

    def test_lost_nonterminal_response_reloads_and_reopens_the_same_item(self):
        runner = self.scenario()
        runner.label = "Owned workflow"
        item = runner.items[0]
        item["marker"] = "owned-item-marker"
        before = {"state": 1, "tasks": [(101, "Reserved", "owner")],
                  "nodes": [("_review", 1)]}
        successor_state = {
            "state": 1, "tasks": [(101, "Completed", "owner"), (202, "Ready", None)],
            "nodes": [("_yes", 2)],
        }
        runner.snapshot = Mock(side_effect=[
            before, successor_state, successor_state, successor_state, successor_state])
        runner.chart = Mock()
        page = Mock()
        page.url = "http://client/item"
        page.go_back.side_effect = lambda **_kwargs: setattr(page, "url", "http://client/")
        page.go_forward.side_effect = lambda **_kwargs: setattr(page, "url", "http://client/item")
        page.expect_event.return_value = nullcontext()
        intercepted = {}
        response = SimpleNamespace(status=204)
        route = Mock()
        route.fetch.return_value = response
        page.route.side_effect = lambda _pattern, handler: intercepted.update(handler=handler)
        page.locator.return_value.get_by_text.return_value.click.side_effect = (
            lambda **_kwargs: intercepted["handler"](route))

        with patch("workflow_versions.expect") as browser_expect:
            successor = runner.signal_with_lost_response_reload(page, item)

        self.assertEqual((202, "Ready", None), successor)
        page.get_by_label.assert_any_call("Nota collaudo", exact=True)
        page.get_by_label.assert_any_call("Titolo collaudo", exact=True)
        page.get_by_label.return_value.fill.assert_called_once_with(
            "saved-after-lost-response-v1")
        page.go_back.assert_called_once_with(wait_until="commit")
        page.go_forward.assert_called_once_with(wait_until="commit")
        page.reload.assert_called_once_with()
        runner.open_item.assert_called_once_with(page, item)
        self.assertEqual(2, runner.chart.call_count)
        self.assertEqual([call.args for call in runner.chart.call_args_list],
                         [(page, item, "_yes"), (page, item, "_yes")])
        self.assertEqual(2, browser_expect.call_count)
        route.abort.assert_called_once_with("failed")
        reload_check = runner.report["checks"][-1]["midProcessLostResponseReload"]
        history_check = runner.report["checks"][-1]["midProcessLostResponseHistory"]
        self.assertTrue(reload_check["firstResponseDropped"])
        self.assertTrue(reload_check["reloadedAndReopened"])
        self.assertEqual("notaCollaudo", reload_check["submittedField"])
        self.assertEqual("saved-after-lost-response-v1", reload_check["submittedFieldValue"])
        self.assertTrue(reload_check["submittedFieldPersistedAfterReload"])
        self.assertTrue(reload_check["clientChartMatchesKieAfterReload"])
        self.assertTrue(history_check["navigatedBackAndForward"])
        self.assertEqual(1, history_check["activeTaskCountAfterRestore"])
        self.assertEqual("_yes", history_check["activeNodeAfterRestore"])
        self.assertTrue(history_check["clientChartMatchesKieAfterRestore"])

    def test_kie_restart_fixture_skips_only_the_separate_browser_history_check(self):
        runner = self.scenario()
        runner.args.restart_kie = True
        item = runner.items[0]
        item["marker"] = "owned-item-marker"
        before = {"state": 1, "tasks": [(101, "Reserved", "owner")],
                  "nodes": [("_review", 1)]}
        successor_state = {
            "state": 1, "tasks": [(101, "Completed", "owner"), (202, "Ready", None)],
            "nodes": [("_yes", 2)],
        }
        runner.snapshot = Mock(side_effect=[before, successor_state, successor_state, successor_state])
        runner.chart = Mock()
        page = Mock()
        page.expect_event.return_value = nullcontext()
        intercepted = {}
        route = Mock()
        route.fetch.return_value = SimpleNamespace(status=204)
        page.route.side_effect = lambda _pattern, handler: intercepted.update(handler=handler)
        page.locator.return_value.get_by_text.return_value.click.side_effect = (
            lambda **_kwargs: intercepted["handler"](route))

        with patch("workflow_versions.expect"):
            runner.signal_with_lost_response_reload(page, item)

        page.go_back.assert_not_called()
        page.go_forward.assert_not_called()
        page.reload.assert_called_once_with()
        self.assertIn("midProcessLostResponseReload", runner.report["checks"][-1])
        self.assertNotIn("midProcessLostResponseHistory", runner.report["checks"][-1])

    def test_reopening_item_checks_the_submitted_field_value(self):
        runner = object.__new__(VersionScenario)
        runner.args = SimpleNamespace(client_url="http://client")
        runner.select_catalog = Mock()
        page = Mock()
        item = {"marker": "stable-item-marker", "expectedNote": "saved-after-lost-response-v1"}
        browser_expect = Mock()

        with patch("workflow_versions.expect", browser_expect):
            runner.open_item(page, item)

        page.goto.assert_called_once_with("http://client")
        runner.select_catalog.assert_called_once_with(page)
        page.get_by_role.assert_called_once_with(
            "link", name="stable-item-marker", exact=True)
        self.assertEqual(
            ["stable-item-marker", "saved-after-lost-response-v1"],
            [call.args[0] for call in browser_expect.return_value.to_have_value.call_args_list])

    def test_completion_snapshot_accepts_one_completed_task_without_active_nodes(self):
        completed = {"state": 2, "tasks": [(202, "Completed", "synthetic-owner")], "nodes": []}
        task = VersionScenario.assert_completed_snapshot(completed, 202)
        self.assertEqual(202, task[0])
        self.assertEqual("Completed", task[1])

    def test_completion_oracle_rejects_duplicate_tasks_and_active_nodes(self):
        duplicated = {"state": 2, "tasks": [(202, "Completed", "owner"),
                                            (202, "Completed", "owner")], "nodes": []}
        active_node = {"state": 2, "tasks": [(202, "Completed", "owner")],
                       "nodes": [("_yes", 4)]}
        with self.assertRaisesRegex(AssertionError, "missing or duplicated"):
            VersionScenario.assert_completed_snapshot(duplicated, 202)
        with self.assertRaisesRegex(AssertionError, "active node"):
            VersionScenario.assert_completed_snapshot(active_node, 202)

    def test_mid_process_retry_oracle_requires_one_successor_and_expected_node(self):
        after_signal = {
            "state": 1,
            "tasks": [(101, "Completed", "review-owner"), (202, "Ready", None)],
            "nodes": [("_yes", 4)],
        }
        successor = VersionScenario.assert_single_successor_snapshot(
            after_signal, 101, "_yes")
        self.assertEqual((202, "Ready", None), successor)
        self.assertEqual(
            successor,
            VersionScenario.assert_single_successor_snapshot(
                after_signal, 101, "_yes", expected_task_id=202))

        duplicate_successor = {
            **after_signal,
            "tasks": after_signal["tasks"] + [(203, "Ready", None)],
        }
        skipped_node = {**after_signal, "nodes": [("_endYes", 5)]}
        with self.assertRaisesRegex(AssertionError, "exactly one successor task"):
            VersionScenario.assert_single_successor_snapshot(
                duplicate_successor, 101, "_yes")
        with self.assertRaisesRegex(AssertionError, "expected active workflow node"):
            VersionScenario.assert_single_successor_snapshot(
                skipped_node, 101, "_yes", expected_task_id=202)

    def test_rejection_retry_uses_the_rejection_action_and_node(self):
        runner = self.scenario()
        item = runner.items[0]
        peer = runner.items[1]
        runner.nonterminal_action_with_lost_response_retry.return_value = (202, "Ready", None)

        result = runner.reject_with_lost_response_retry("same-client-page", item, [peer])

        self.assertEqual((202, "Ready", None), result)
        runner.nonterminal_action_with_lost_response_retry.assert_called_once_with(
            "same-client-page", item, "Rifiuta collaudo", "_no", "rejection", [peer])

    def test_v2_rejection_retry_targets_the_versioned_rejection_node(self):
        runner = self.scenario()
        item = runner.items[2]
        runner.nonterminal_action_with_lost_response_retry.return_value = (202, "Ready", None)

        result = runner.reject_with_lost_response_retry("same-client-page", item)

        self.assertEqual((202, "Ready", None), result)
        runner.nonterminal_action_with_lost_response_retry.assert_called_once_with(
            "same-client-page", item, "Rifiuta collaudo", "_no", "rejection", ())
        self.assertEqual("v2", item["branch"])
        self.assertEqual("_v2_review", runner.versioned_node(item, "_review"))
        self.assertEqual("_v2_no", runner.versioned_node(item, "_no"))

    def test_rejection_retry_oracle_requires_one_task_on_rejection_node(self):
        after_rejection = {
            "state": 1,
            "tasks": [(101, "Completed", "review-owner"), (202, "Ready", None)],
            "nodes": [("_no", 4)],
        }
        successor = VersionScenario.assert_single_successor_snapshot(
            after_rejection, 101, "_no")
        self.assertEqual((202, "Ready", None), successor)
        self.assertEqual(
            successor,
            VersionScenario.assert_single_successor_snapshot(
                after_rejection, 101, "_no", expected_task_id=202))

        duplicate_successor = {
            **after_rejection,
            "tasks": after_rejection["tasks"] + [(203, "Ready", None)],
        }
        advanced_to_approval = {**after_rejection, "nodes": [("_yes", 5)]}
        with self.assertRaisesRegex(AssertionError, "exactly one successor task"):
            VersionScenario.assert_single_successor_snapshot(
                duplicate_successor, 101, "_no")
        with self.assertRaisesRegex(AssertionError, "expected active workflow node"):
            VersionScenario.assert_single_successor_snapshot(
                advanced_to_approval, 101, "_no", expected_task_id=202)

    def test_peer_snapshot_oracle_detects_task_node_and_state_changes(self):
        before = {"peer-1": {
            "state": 1,
            "tasks": [(301, "Ready", None)],
            "nodes": [("_yes", 7)],
        }}
        VersionScenario.assert_peer_snapshots_unchanged(before, dict(before), "Request")

        changed_task = {"peer-1": {**before["peer-1"], "tasks": [(302, "Ready", None)]}}
        changed_node = {"peer-1": {**before["peer-1"], "nodes": [("_no", 8)]}}
        changed_state = {"peer-1": {**before["peer-1"], "state": 2}}
        for changed in (changed_task, changed_node, changed_state):
            with self.subTest(snapshot=changed):
                with self.assertRaisesRegex(AssertionError, "changed another active workflow"):
                    VersionScenario.assert_peer_snapshots_unchanged(before, changed, "Request")

    def test_v2_rejection_retry_oracle_requires_one_task_on_v2_rejection_node(self):
        after_rejection = {
            "state": 1,
            "tasks": [(101, "Completed", "review-owner"), (202, "Ready", None)],
            "nodes": [("_v2_no", 4)],
        }
        successor = VersionScenario.assert_single_successor_snapshot(
            after_rejection, 101, "_v2_no")
        self.assertEqual((202, "Ready", None), successor)

        duplicate_successor = {
            **after_rejection,
            "tasks": after_rejection["tasks"] + [(203, "Ready", None)],
        }
        advanced_to_approval = {**after_rejection, "nodes": [("_v2_yes", 5)]}
        with self.assertRaisesRegex(AssertionError, "exactly one successor task"):
            VersionScenario.assert_single_successor_snapshot(
                duplicate_successor, 101, "_v2_no")
        with self.assertRaisesRegex(AssertionError, "expected active workflow node"):
            VersionScenario.assert_single_successor_snapshot(
                advanced_to_approval, 101, "_v2_no", expected_task_id=202)

    def test_completed_process_can_omit_closed_task_from_kie_active_task_query(self):
        runner = self.scenario()
        item = runner.items[0]
        item["resumeTaskId"] = 202
        before = {"state": 1, "tasks": [(202, "InProgress", "kie-owner")], "nodes": [("_yes", 4)]}
        after = {"state": 2, "tasks": [], "nodes": []}
        runner.snapshot = Mock(side_effect=[before, after])

        runner.complete_resumed_process(Mock(), item)

        runner.action.assert_called_once_with(unittest.mock.ANY, "Concludi collaudo")
        result = runner.report["checks"][-1]["resumedProcessCompleted"]
        self.assertEqual(1, result["completionActions"])
        self.assertEqual(2, result["processState"])

    @patch("workflow_versions.KieRestart")
    def test_second_restart_fails_if_a_signaled_task_or_node_changes(self, restart):
        runner = self.scenario()
        states = self.snapshots(runner)
        for index, node in ((0, "_yes"), (1, "_review"), (2, "_v2_yes")):
            states[index]["nodes"] = [(node, index + 1)]
            runner.items[index]["expectedNode"] = node
        changed = [dict(state) for state in states]
        changed[0]["tasks"] = [(999, "Ready", None)]
        runner.snapshot = Mock(side_effect=states + changed)
        runner.report["restart"] = {"completed": True, "after": states}
        restart.return_value.restart.return_value = {}

        with self.assertRaisesRegex(AssertionError, "Second KIE restart changed"):
            runner.restart_after_manual_commands(Mock(), states)

        self.assertFalse(runner.report["secondRestart"]["completed"])
        self.assertNotIn("after", runner.report["secondRestart"])

    @patch("workflow_versions.KieRestart")
    def test_second_restart_requires_the_same_task_and_unchanged_sentinel(self, restart):
        runner = self.scenario()
        states = self.snapshots(runner)
        changed = [dict(state) for state in states]
        changed[0]["tasks"] = [(999, "InProgress", "new-owner-v1")]
        runner.snapshot = Mock(return_value=changed)
        runner.report["restart"] = {"completed": True, "after": states}

        with self.assertRaisesRegex(AssertionError, "between consecutive KIE restarts"):
            runner.restart_after_manual_commands(Mock(), states)

        restart.assert_not_called()

    @patch("workflow_versions.KieRestart")
    def test_changed_task_after_restart_fails_before_manual_signal(self, restart):
        runner = self.scenario()
        states = self.snapshots(runner)
        runner.snapshot = Mock(side_effect=states + [
            {**state, "tasks": [(999, "Ready", None)]} for state in states])
        restart.return_value.restart.return_value = {}
        with self.assertRaisesRegex(AssertionError, "changed original instances"):
            runner.restart_with_open_instances(Mock(), runner.items[1])
        self.assertFalse(runner.report["restart"]["completed"])
        self.assertFalse(any(call.args[1] == "Segnale manuale collaudo"
                             for call in runner.action.call_args_list))


if __name__ == "__main__":
    unittest.main()
