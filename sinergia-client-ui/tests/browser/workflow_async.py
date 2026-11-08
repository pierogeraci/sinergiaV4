#!/usr/bin/env python3
"""Real asynchronous workflow test. Reuses publication and strictly owned cleanup."""
import sys

from playwright.sync_api import expect

from workflow_async_fixture import NODES, bpmn
from workflow_state import Scenario, main, until, walk
from weakreferences import owned_record


class AsyncScenario(Scenario):
    nodes = NODES
    fixture_bpmn = staticmethod(bpmn)

    def client(self, page):
        page.goto(self.args.client_url)
        import os
        page.locator("sinergia-widget-login input").first.fill(os.environ["SINERGIA_E2E_FULL_USER"])
        page.locator('sinergia-widget-login input[type=password]').fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        page.locator("sinergia-widget-login button[mat-flat-button]").click()
        expect(page.locator("sinergia-widget-login")).to_have_count(0, timeout=60000)
        page.get_by_role("tab", name=self.label, exact=True).evaluate("e => e.click()")
        page.get_by_role("button", name="Nuovo", exact=True).first.click()
        marker = self.key + "async"
        page.get_by_label("Titolo collaudo", exact=True).fill(marker)
        item = {"branch": "async", "marker": marker, "id": None, "instance": None}
        self.items.append(item)
        self.journal()
        item["id"] = owned_record(self.action(page, "Salva"), marker)
        self.journal()
        instances = self.kie.call("GET", f"/queries/containers/{self.container}/process/instances?status=1")
        rows = [r for r in walk(instances) if "process-instance-id" in r]
        assert len(rows) == 1 and rows[0]["process-id"] == self.key
        item["instance"] = rows[0]["process-instance-id"]
        self.journal()
        # From here to completion, forbid navigation, reloads and Client actions.
        navigations, actions = [], []
        page.on("framenavigated", lambda frame: navigations.append(frame.url) if frame == page.main_frame else None)
        page.on("request", lambda request: actions.append(request.method)
                if "/items/actions" in request.url else None)
        unsaved = marker + " non salvato"
        page.get_by_label("Titolo collaudo", exact=True).fill(unsaved)
        self.check_chart(page, item, "_timer", ("_signal", "_end"), keep_open=True)
        until(lambda: self.active(item) == {"_signal"}, "Timer did not reach the signal wait", timeout=90)
        self.check_chart(page, item, "_signal", ("_timer", "_end"), already_open=True, keep_open=True)
        # Not SDK signal(item), not a Client action: target this KIE instance only.
        self.kie.call("POST", f"/containers/{self.container}/processes/instances/{item['instance']}/signal/{self.key}Signal", {})
        until(lambda: self.instance(item["instance"])["process-instance-state"] == 2,
              "External signal did not complete the instance")
        self.check_chart(page, item, "_end", ("_timer", "_signal"), completed=True, already_open=True)
        expect(page.get_by_label("Titolo collaudo", exact=True)).to_have_value(unsaved)
        assert not navigations, "A navigation hid a stale workflow view"
        assert not actions, "A Client action hid an asynchronous update"
        self.report["checks"].append("Timer and instance-scoped external signal: no navigation or Client actions")
        self.journal()
        self.action(page, "Elimina")
        item["deleted"] = True
        self.journal()

    def active(self, item):
        result = self.kie.call("GET", f"/queries/processes/instances/{item['instance']}/nodes/instances?activeOnly=true")
        return {r["node-id"] for r in walk(result) if "node-id" in r}


if __name__ == "__main__":
    sys.exit(main(AsyncScenario))
