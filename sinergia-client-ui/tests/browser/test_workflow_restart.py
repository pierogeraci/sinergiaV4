"""Offline guards for real-JVM restart and persistence orchestration."""
import json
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
        runner.items = [
            {"id": "item-v1", "instance": 10, "container": "v1"},
            {"id": "sentinel", "instance": 11, "container": "v1"},
            {"id": "item-v2", "instance": 12, "container": "v2"}]
        runner.version_policies = {"v1": "policy-v1", "v2": "policy-v2"}
        runner.args = SimpleNamespace(wildfly_home=Path("/cache/wildfly"), kie_controller="local")
        runner.report = {"checks": []}
        for method in ("install_oracle", "open_item", "action", "journal"):
            setattr(runner, method, Mock())
        runner.kie = Mock()
        return runner

    def snapshots(self, runner):
        return [{"state": 1, "container": item["container"], "process": runner.key,
                 "instance": item["instance"], "nodes": [("_review", 1)],
                 "tasks": [(item["instance"] + 100, "Reserved", "technical-owner")]}
                for item in runner.items]

    @patch("workflow_versions.KieRestart")
    def test_all_baselines_are_checked_before_manual_commands(self, restart):
        runner = self.scenario()
        states = self.snapshots(runner)
        runner.snapshot = Mock(side_effect=states + states)
        restart.return_value.restart.return_value = {"currentJvmStart": 200, "previousJvmStart": 100}
        runner.restart_with_open_instances(Mock(), runner.items[1])
        self.assertTrue(runner.report["restart"]["completed"])
        self.assertEqual(2, sum(call.args[1] == "Verifica persistenza collaudo"
                                for call in runner.action.call_args_list))
        self.assertEqual(3, len(runner.restart_baselines))
        code = runner.fixture_rule()
        self.assertIn('if ("CHECK".equals(command))', code)
        for item in runner.items:
            self.assertIn(f'sdk.getItemById("{item["id"]}"', code)
        self.assertIn("Restart changed persisted identity, task, owner or policy", code)
        self.assertNotEqual(runner.key[-24:], runner.assignment_owner)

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
