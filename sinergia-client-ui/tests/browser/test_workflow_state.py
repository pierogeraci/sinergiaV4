"""Fast negative controls for the E2E oracle; no services or credentials needed."""
import base64
import json
import unittest
from unittest.mock import MagicMock, patch
from xml.etree import ElementTree as ET

from workflow_assertions import assert_diagram, image_svg
from workflow_fixture import NODES, bpmn, signal_rule
from workflow_state import Api, ApiError, Scenario
from workflow_async_fixture import NODES as ASYNC_NODES, bpmn as async_bpmn
from workflow_async import AsyncScenario


def diagram(node="_review", state="active", extra=""):
    return f"""<svg xmlns="http://www.w3.org/2000/svg">
      <style>.sinergia-current-node{{filter:drop-shadow(0 0 5px blue)}}</style>
      <g data-element-id="{node}" class="sinergia-current-node" data-sinergia-state="{state}">
        <rect width="100" height="50"/><text>Task</text><path d="M0 0L1 1"/>
      </g>{extra}</svg>"""


class PublicationCompatibilityTest(unittest.TestCase):
    def test_publication_uses_async_fixture_by_default_and_keeps_explicit_versions(self):
        runner = AsyncScenario.__new__(AsyncScenario)
        runner.key = "e2eChartUnique"
        runner.admin_login = MagicMock()
        runner.publish_draft = MagicMock()
        page = object()
        runner.publish(page)
        runner.admin_login.assert_called_once_with(page)
        runner.publish_draft.assert_called_once_with(page, async_bpmn(runner.key))
        runner.admin_login.reset_mock()
        runner.publish_draft.reset_mock()
        runner.publish(page, "<explicit-version/>", login=False)
        runner.admin_login.assert_not_called()
        runner.publish_draft.assert_called_once_with(page, "<explicit-version/>")


class DiagramAssertionsTest(unittest.TestCase):
    def test_async_fixture_has_timer_scoped_signal_correlation_and_real_di(self):
        xml = ET.fromstring(async_bpmn("e2eChartUnique"))
        ns = {"b": "http://www.omg.org/spec/BPMN/20100524/MODEL",
              "di": "http://www.omg.org/spec/BPMN/20100524/DI"}
        process = xml.find("b:process", ns)
        self.assertEqual([], process.findall("b:userTask", ns))
        self.assertEqual("PT40S", process.find(".//b:timeDuration", ns).text)
        self.assertEqual("e2eChartUniqueSignal", process.find(".//b:signalEventDefinition", ns).get("signalRef"))
        self.assertEqual({"sinergiaItemId", "sinergiaCollection", "sinergiaTenantId"},
                         {p.get("name") for p in process.findall("b:property", ns)})
        self.assertEqual(set(ASYNC_NODES), {s.get("bpmnElement") for s in xml.findall(".//di:BPMNShape", ns)})

    def test_async_oracle_rejects_stale_timer_and_signal_after_completion(self):
        assert_diagram(diagram("_timer"), "_timer", ("_signal",))
        assert_diagram(diagram("_signal"), "_signal", ("_timer",))
        assert_diagram(diagram("_end", "completed"), "_end", ("_timer", "_signal"), True)
        for stale, expected, completed in (("_timer", "_signal", False), ("_signal", "_end", True)):
            with self.assertRaises(AssertionError):
                assert_diagram(diagram(stale), expected, completed=completed)

    def test_current_and_completed_markers(self):
        assert_diagram(diagram(), "_review", ("_yes", "_no"))
        assert_diagram(diagram("_endYes", "completed"), "_endYes", ("_review",), True)

    def test_stale_image_wrong_branch_empty_or_non_svg_fail(self):
        for svg in (diagram("_review"), diagram("_no"),
                    '<svg xmlns="http://www.w3.org/2000/svg"/>', "<html/>"):
            with self.subTest(svg=svg), self.assertRaises(AssertionError):
                assert_diagram(svg, "_yes", ("_review", "_no"))

    def test_previous_node_must_not_stay_highlighted(self):
        extra = '<g data-element-id="_review" class="sinergia-current-node" data-sinergia-state="active"/>'
        with self.assertRaises(AssertionError):
            assert_diagram(diagram("_yes", extra=extra), "_yes", ("_review",))

    def test_completed_must_not_be_reported_as_active(self):
        with self.assertRaises(AssertionError):
            assert_diagram(diagram("_endYes"), "_endYes", completed=True)

    def test_marking_attribute_without_style_class_is_not_enough(self):
        with self.assertRaises(AssertionError):
            assert_diagram(diagram().replace('class="sinergia-current-node"', ""), "_review")

    def test_transport_uses_the_actual_svg_image_not_legacy_png(self):
        encoded = base64.b64encode(diagram().encode()).decode()
        self.assertEqual(diagram(), image_svg("data:image/svg+xml;base64," + encoded))
        for url in ("", "data:image/png;base64," + encoded, "/diagram.svg"):
            with self.assertRaises(AssertionError):
                image_svg(url)

    def test_native_kie_active_and_completed_and_negative_controls(self):
        svg = """<svg xmlns="http://www.w3.org/2000/svg">
          <g id="_review" bpmn2nodeid="_review"><g>
            <path id="_review?shapeType=BACKGROUND" fill="white"/>
            <path id="_review?shapeType=BORDER&amp;renderType=STROKE" stroke="#1e90ff" stroke-width="2"/>
          </g></g><g id="_endYes" bpmn2nodeid="_endYes"><g>
            <path id="_endYes?shapeType=BACKGROUND" fill="white"/>
            <path id="_endYes?shapeType=BORDER&amp;renderType=FILL" fill="black"/>
          </g></g></svg>"""
        assert_diagram(svg, "_review")
        with self.assertRaises(AssertionError):
            assert_diagram(svg.replace("#1e90ff", "black"), "_review")
        with self.assertRaises(AssertionError):
            assert_diagram(svg, "_endYes", completed=True)
        finished = svg.replace("#1e90ff", "black").replace('fill="white"', 'fill="#C0C0C0"')
        assert_diagram(finished, "_endYes", ("_review", "_endNo"), True)
        with self.assertRaises(AssertionError):
            assert_diagram(finished, "_endNo", completed=True)

    def test_fixture_has_real_branch_human_waits_endings_and_di(self):
        xml = ET.fromstring(bpmn("e2eChartUnique"))
        ns = {"b": "http://www.omg.org/spec/BPMN/20100524/MODEL",
              "di": "http://www.omg.org/spec/BPMN/20100524/DI"}
        process = xml.find("b:process", ns)
        self.assertEqual("e2eChartUnique", process.get("id"))
        self.assertEqual(3, len(process.findall("b:userTask", ns)))
        self.assertEqual(2, len(process.findall("b:endEvent", ns)))
        self.assertEqual("_default", process.find("b:exclusiveGateway", ns).get("default"))
        self.assertIn('"YES".equals(esito)', bpmn("e2eChartUnique"))
        for task in process.findall("b:userTask", ns):
            self.assertIsNone(task.find("b:dataOutputAssociation", ns))
        self.assertEqual(set(NODES), {shape.get("bpmnElement") for shape in xml.findall(".//di:BPMNShape", ns)})
        self.assertIn("sdk.signal(item)", signal_rule("SignalUnique"))


class CleanupAssertionsTest(unittest.TestCase):
    def runner(self):
        runner = Scenario.__new__(Scenario)
        runner.key = runner.entity_name = "e2eChart" + "a" * 32
        runner.container = "master." + runner.key + "_1.0.1"
        runner.draft = "owned-version"
        runner.rule_id = "owned-rule"
        runner.entity_id = None
        runner.items = []
        runner.report = {"cleanup": []}
        runner.journal = MagicMock()
        runner.api = MagicMock()
        runner.kie = MagicMock()
        runner.api.call.side_effect = [
            {"processKey": runner.key, "containerId": runner.container},
            None, {"status": "UNPUBLISHED"}, None,
        ]
        runner.kie.call.side_effect = [{"process-instance": []}, None]
        return runner

    def test_cleanup_retires_exact_publication_and_confirms_container_absent(self):
        runner = self.runner()
        runner.cleanup()
        runner.api.call.assert_any_call("POST", "/api/bpmn-process/owned-version/unpublish")
        runner.kie.call.assert_any_call("GET", "/containers/" + runner.container, absent=True)
        self.assertEqual([], runner.report["cleanupErrors"])

    def test_cleanup_failure_does_not_skip_remaining_stages_or_succeed_silently(self):
        runner = self.runner()
        runner.kie.call.side_effect = [RuntimeError("unavailable"), None]
        with self.assertRaises(AssertionError):
            runner.cleanup()
        self.assertIn("abort-owned-active-instances-owned-version", runner.report["cleanupErrors"])
        runner.api.call.assert_any_call("DELETE", "/api/rule/owned-rule")

    def test_cleanup_refuses_unrelated_container(self):
        runner = self.runner()
        runner.api.call.return_value = {"processKey": runner.key, "containerId": "business-container"}
        runner.api.call.side_effect = None
        with self.assertRaises(AssertionError):
            runner.cleanup()
        runner.kie.call.assert_not_called()

    def test_kie_http_200_failure_is_not_a_successful_empty_result(self):
        with patch("workflow_state.urllib.request.urlopen") as urlopen:
            urlopen.return_value.__enter__.return_value.read.return_value = json.dumps(
                {"type": "FAILURE", "msg": "private server details"}).encode()
            with self.assertRaises(ApiError) as caught:
                Api("https://test.invalid").call("GET", "/containers/owned")
            self.assertNotIn("private server details", str(caught.exception))


if __name__ == "__main__":
    unittest.main()
