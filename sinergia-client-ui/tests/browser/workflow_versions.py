#!/usr/bin/env python3
"""Real coexistence of two publications: old item stays pinned, new item uses V2."""
import argparse
import os
from pathlib import Path
import sys
import traceback

from playwright.sync_api import sync_playwright, expect

from workflow_fixture import NODES, bpmn
from workflow_state import Scenario, safe_failure, walk
from weakreferences import owned_record


def second_version(key):
    """Distinct IDs AND labels make a wrong-version diagram/configuration observable."""
    xml = bpmn(key)
    for node in sorted(NODES, key=len, reverse=True):
        xml = xml.replace(node, "_v2" + node)
    for label in sorted({n[1] for n in NODES.values()}, key=len, reverse=True):
        xml = xml.replace(label, label + " V2")
    return xml


class VersionScenario(Scenario):
    def create_item(self, page, branch):
        page.get_by_role("tab", name=self.label, exact=True).evaluate("e => e.click()")
        page.get_by_role("button", name="Nuovo", exact=True).first.click()
        marker = self.key + branch
        page.get_by_label("Titolo collaudo", exact=True).fill(marker)
        item = {"branch": branch, "marker": marker, "id": None, "instance": None,
                "container": self.container, "url": None}
        self.items.append(item)
        self.journal()
        result = self.action(page, "Salva")
        item["id"] = owned_record(result, marker)
        self.journal()
        rows = [r for r in walk(self.kie.call(
            "GET", f"/queries/containers/{self.container}/process/instances?status=1"))
                if "process-instance-id" in r]
        assert len(rows) == 1, "Exactly one owned active instance expected"
        item["instance"] = rows[0]["process-instance-id"]
        item["url"] = page.url
        self.journal()
        return item

    def chart(self, page, item, node, completed=False):
        """Use the existing rendered-image oracle with this item's exact version."""
        container = self.container
        prefix = "_v2" if item["branch"] == "v2" else ""
        mapping = {prefix + k: (v[0], v[1] + (" V2" if prefix else "")) for k, v in NODES.items()}
        try:
            self.container = item["container"]
            expected = prefix + node
            excluded = tuple(k for k in set(mapping) | set(NODES) if k != expected)
            self.check_chart(page, item, expected, excluded, completed, nodes=mapping)
            svg = (self.output / f"{item['branch']}-{expected}.svg").read_text()
            from xml.etree import ElementTree as ET
            ids = {value for element in ET.fromstring(svg).iter()
                   for attr, value in element.attrib.items()
                   if attr in ("id", "data-element-id", "bpmn2nodeid")}
            assert any(expected == value or value.startswith(expected + "?") for value in ids), \
                "Expected version node missing in rendered diagram"
            wrong = "_review" if prefix else "_v2_review"
            assert not any(wrong == value or value.startswith(wrong + "?") for value in ids), \
                "Popup contains the other process version"
            active = self.kie.call("GET", f"/queries/processes/instances/{item['instance']}/nodes/instances?activeOnly=true")
            if completed:
                assert not [r for r in walk(active) if "node-id" in r], "Completed instance still has active nodes"
            self.report["checks"].append({"item": item["id"], "container": item["container"],
                                          "instance": item["instance"], "versionNode": expected})
            self.journal()
        finally:
            self.container = container

    def replace_default(self):
        full = self.current_entity()
        old = next(w for w in full["workflows"] if w["id"] == full["defaultWorkflowId"])
        nodes = self.api.call("POST", "/api/workflow/nodes", {
            "containerId": self.container, "processId": self.key})
        policy = next(n["policyId"] for n in old["process"]["nodes"] if n.get("policyId"))
        mapping = {"_v2" + k: v for k, v in NODES.items()}
        configured = [{"jbpmId": n["nodeId"], "uniqueId": n["uniqueId"], "type": n["type"],
                       "policyId": policy, "labelIT": mapping[n["uniqueId"]][1] + " V2",
                       "labelEN": mapping[n["uniqueId"]][1] + " V2"}
                      for n in nodes if n["uniqueId"] in mapping]
        assert {n["uniqueId"] for n in configured} == set(mapping), "V2 catalog differs"
        workflow = self.api.call("POST", f"/api/sinergiaworkflow/{self.entity_id}/workflow", {
            "name": self.key + "WorkflowV2", "label": self.label + " V2", "entityId": self.entity_id,
            "process": {"jbpmId": self.key, "container": self.container, "nodes": configured}})
        full = self.current_entity()
        full["defaultWorkflowId"] = workflow["id"]
        self.api.call("PUT", f"/api/sinergiaentity/{self.entity_id}", full)
        full = self.current_entity()
        assert full["defaultWorkflowId"] == workflow["id"], "Default workflow change not persisted"
        if full.get("deliveryStatus") != 1:
            self.api.call("PUT", f"/api/sinergiaentity/{self.entity_id}/deliverystatus/1")
        self.report["checks"].append("Default changed to V2 while V1 instance remains active")
        self.journal()

    def coexist(self, admin, page):
        page.goto(self.args.client_url)
        page.locator("sinergia-widget-login input").first.fill(os.environ["SINERGIA_E2E_FULL_USER"])
        page.locator('sinergia-widget-login input[type=password]').fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        page.locator("sinergia-widget-login button[mat-flat-button]").click()
        expect(page.locator("sinergia-widget-login")).to_have_count(0, timeout=60000)
        old = self.create_item(page, "v1")
        self.chart(page, old, "_review")
        self.publish(admin, second_version(self.key), login=False)
        assert self.versions[0]["container"] != self.container, "V2 reused V1 container"
        self.replace_default()
        # Refresh configuration via a real navigation/login session, not token injection.
        page.reload()
        self.chart(page, old, "_review")
        self.action(page, "Approva collaudo")
        self.chart(page, old, "_yes")
        # Keep V1 open while creating V2; both instances must coexist.
        page.goto(self.args.client_url)
        new = self.create_item(page, "v2")
        assert new["instance"] != old["instance"], "New item reused the old instance"
        self.chart(page, new, "_review")
        self.action(page, "Rifiuta collaudo")
        self.chart(page, new, "_no")
        self.action(page, "Concludi collaudo")
        self.chart(page, new, "_endNo", True)
        self.action(page, "Elimina")
        new["deleted"] = True
        page.goto(self.args.client_url)
        page.get_by_role("tab", name=self.label, exact=True).evaluate("e => e.click()")
        page.get_by_role("link", name=old["marker"], exact=True).click()
        expect(page.get_by_label("Titolo collaudo", exact=True)).to_have_value(old["marker"])
        self.chart(page, old, "_yes")
        self.action(page, "Concludi collaudo")
        self.chart(page, old, "_endYes", True)
        self.action(page, "Elimina")
        old["deleted"] = True
        self.journal()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--admin-url", default="http://127.0.0.1:5000/admin")
    parser.add_argument("--client-url", default="http://127.0.0.1:5000")
    parser.add_argument("--engine-url", default="http://127.0.0.1:8085")
    parser.add_argument("--kie-url", default="http://127.0.0.1:18180/kie-server/services/rest/server")
    args = parser.parse_args()
    for key in ("SINERGIA_E2E_FULL_USER", "SINERGIA_E2E_FULL_PASSWORD", "KIE_SERVER_USER", "KIE_SERVER_PASSWORD"):
        if not os.environ.get(key):
            parser.error("Missing environment variable: " + key)
    scenario = VersionScenario(args)
    try:
        scenario.authenticate_api()
        with sync_playwright() as p:
            browser = p.chromium.launch(executable_path="/repl/tools/bin/chromium", args=["--no-sandbox"])
            try:
                admin = browser.new_page(viewport={"width": 1440, "height": 1000})
                admin.on("dialog", lambda d: d.accept())
                scenario.publish(admin)
                scenario.fixtures()
                client = browser.new_page(viewport={"width": 1440, "height": 1000})
                client.on("dialog", lambda d: d.accept())
                scenario.coexist(admin, client)
                scenario.report["passed"] = True
            finally:
                browser.close()
    except Exception as error:
        frames = [f for f in traceback.extract_tb(error.__traceback__)
                  if Path(f.filename).name in ("workflow_versions.py", "workflow_state.py", "workflow_assertions.py")]
        location = f"{Path(frames[-1].filename).name}:{frames[-1].lineno}" if frames else "setup"
        scenario.report["failure"] = {"type": type(error).__name__, "location": location}
        reason = safe_failure(error)
        if reason:
            scenario.report["failure"]["reason"] = reason
        print(f"FAIL {type(error).__name__} at {location}", file=sys.stderr)
    finally:
        try:
            scenario.cleanup()
        except Exception:
            scenario.report["passed"] = False
            print("FAIL cleanup: consult report.json", file=sys.stderr)
        scenario.journal()
        print("Report:", scenario.output / "report.json")
    return 0 if scenario.report.get("passed") and not scenario.report.get("cleanupErrors") else 1


if __name__ == "__main__":
    sys.exit(main())
