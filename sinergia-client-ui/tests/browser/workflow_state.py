#!/usr/bin/env python3
"""Real Admin designer -> publication -> Client item -> Stato -> both branches -> closure.

No intercepted requests, mocked SVGs or injected browser tokens. See the wiki for setup.
Credentials are consumed only from environment variables and never written to the report.
"""
import argparse
import base64
import json
import os
from pathlib import Path
import re
import sys
import time
import urllib.error
import urllib.request
import uuid

from playwright.sync_api import sync_playwright, expect

from workflow_assertions import assert_diagram, image_svg
from workflow_fixture import NODES, bpmn, signal_rule
from weakreferences import owned_record

OUTPUT = Path(__file__).resolve().parents[3] / "generated-artifacts" / "workflow-state"


class ApiError(AssertionError):
    """Diagnostics restricted to method, endpoint and HTTP status."""


class Api:
    def __init__(self, base, authorization=None):
        self.base, self.authorization = base.rstrip("/"), authorization

    def call(self, method, path, body=None, absent=False, extra_headers=None):
        headers = {"Content-Type": "application/json", "Accept": "application/json"}
        if self.authorization:
            headers["Authorization"] = self.authorization
        if extra_headers:
            headers.update(extra_headers)
        request = urllib.request.Request(self.base + path,
                                         json.dumps(body).encode() if body is not None else None,
                                         headers, method=method)
        try:
            with urllib.request.urlopen(request, timeout=240) as response:
                raw = response.read()
                result = json.loads(raw) if raw else None
                if isinstance(result, dict) and result.get("type") == "FAILURE" and not absent:
                    raise ApiError(f"{method} {path.split('?')[0]} KIE FAILURE")
                return result
        except urllib.error.HTTPError as error:
            if absent and error.code == 404:
                return None
            # Never include server bodies, headers or request payloads in diagnostics.
            raise ApiError(f"{method} {path.split('?')[0]} HTTP {error.code}") from None


def until(fn, message, timeout=90):
    end = time.monotonic() + timeout
    while True:
        result = fn()
        if result:
            return result
        if time.monotonic() >= end:
            raise AssertionError(message)
        time.sleep(1)


def walk(value):
    if isinstance(value, dict):
        yield value
        for child in value.values():
            yield from walk(child)
    elif isinstance(value, list):
        for child in value:
            yield from walk(child)


def safe_failure(error):
    """Playwright AssertionError can embed a full page snapshot, including account data."""
    if isinstance(error, ApiError):
        return str(error)
    if type(error) is AssertionError:
        text = str(error)
        return text if "\n" not in text and len(text) < 200 else "Browser expectation failed"
    return None


class Scenario:
    nodes = NODES
    fixture_bpmn = staticmethod(bpmn)

    def __init__(self, args):
        self.args = args
        self.key = "e2eChart" + uuid.uuid4().hex
        self.entity_name = self.key
        self.label = "Collaudo " + self.key
        self.rule_name = "Signal" + self.key
        self.api = Api(args.engine_url)
        self.kie = Api(args.kie_url, "Basic " + base64.b64encode(
            (os.environ["KIE_SERVER_USER"] + ":" + os.environ["KIE_SERVER_PASSWORD"]).encode()).decode())
        self.draft = self.container = self.entity_id = self.rule_id = None
        self.versions = []
        self.items = []
        self.report = {"run": self.key, "checks": [], "cleanup": []}
        self.output = OUTPUT / self.key
        self.output.mkdir(parents=True)

    def journal(self):
        # No tokens, private account data, network traces or full response bodies.
        (self.output / "report.json").write_text(json.dumps({
            **self.report, "processVersion": self.draft, "container": self.container,
            "entity": self.entity_id, "rule": self.rule_id, "items": self.items,
            "versions": self.versions,
        }, indent=2), encoding="utf-8")

    def authenticate_api(self):
        token = self.api.call("POST", "/public/local-auth/login", {
            "username": os.environ["SINERGIA_E2E_FULL_USER"],
            "password": os.environ["SINERGIA_E2E_FULL_PASSWORD"]})["accessToken"]
        self.api.authorization = "Bearer " + token

    def publish(self, page, xml=None, login=True):
        if login:
            self.admin_login(page)
        self.publish_draft(page, xml or self.fixture_bpmn(self.key))

    def admin_login(self, page):
        page.goto(self.args.admin_url + "/auth")
        page.locator("input[type=text],input[name=username]").fill(os.environ["SINERGIA_E2E_FULL_USER"])
        page.locator("input[type=password]").fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        page.locator("button[type=submit]").click()
        page.wait_for_url("**/client/**", timeout=60000)

    def publish_draft(self, page, xml):
        # Seed only the XML, not the SVG: the real designer must generate and save its preview.
        draft = self.api.call("POST", "/api/bpmn-process", {
            "processKey": self.key, "name": self.label, "bpmn": xml})
        self.draft = draft["id"]
        version = {"id": self.draft, "container": None}
        self.versions.append(version)
        self.journal()
        page.goto(self.args.admin_url + "/bpmn-processes")
        row = page.locator("tr").filter(has=page.get_by_text(self.key, exact=True))
        row.get_by_role("button", name="Apri bozza", exact=True).click()
        publish = page.get_by_role("button", name="Pubblica", exact=True)
        expect(publish).to_be_enabled(timeout=180000)
        frame = next(f for f in page.frames if "/kie-bpmn/host.html" in f.url)
        content = frame.evaluate("async () => await window.__editor.getContent()")
        assert self.key in content and all(n in content for n in self.nodes), "Designer did not load the test process"
        with page.expect_response(lambda r: "/api/bpmn-process/" in r.url and
                                  r.request.method == "PUT", timeout=120000) as save:
            page.get_by_role("button", name="Salva bozza", exact=True).click()
        assert save.value.ok, "Designer save failed"
        saved = self.api.call("GET", "/api/bpmn-process/" + self.draft)
        assert "<svg" in saved["svg"], "Designer did not persist a real preview"
        (self.output / "designer.svg").write_text(saved["svg"])
        (self.output / f"designer-{self.draft}.svg").write_text(saved["svg"])
        expect(publish).to_be_enabled(timeout=30000)
        publish.click()
        published = until(lambda: self.publication_done(), "Publication did not finish", timeout=300)
        assert published["status"] == "PUBLISHED", "Real KIE publication failed"
        self.container = published["containerId"]
        version["container"] = self.container
        self.journal()
        expect(page.get_by_text(self.container, exact=True)).to_be_visible(timeout=30000)
        self.report["checks"].append("Admin designer preview saved and container published")

    def publication_done(self):
        state = self.api.call("GET", f"/api/bpmn-process/{self.draft}/status")
        return state if state["status"] in ("PUBLISHED", "FAILED") else None

    def current_entity(self):
        entities = self.api.call("GET", "/api/sinergiaentity/")
        matches = [e for e in entities if e["entityName"] == self.entity_name]
        assert len(matches) == 1, "Owned entity not uniquely resolved"
        self.entity_id = matches[0]["id"]
        self.journal()
        return self.api.call("GET", "/api/sinergiaentity/" + self.entity_id)

    def fixture_rule(self):
        return signal_rule(self.rule_name)

    def fixture_actions(self):
        return (
            ("save", "Salva", "Salva", None), ("yes", "Approva collaudo", "Custom", "YES"),
            ("no", "Rifiuta collaudo", "Custom", "NO"), ("finish", "Concludi collaudo", "Custom", "DONE"),
            ("delete", "Elimina", "Elimina", None))

    def fixtures(self):
        entity = self.api.call("POST", "/api/sinergiaentity/", {
            "entityName": self.entity_name, "custom": True, "labelSingleIT": self.label,
            "labelSingleEN": self.label, "labelMultiIT": self.label, "labelMultiEN": self.label,
            "searchable": True, "creatable": True, "templateHtml": "entity", "jsScript": "",
            "sinergiaEntity": True, "sinergiaDoc": False, "sinergiaFolder": False,
            "showInClientCatalog": True, "systemEntity": False, "deliveryStatus": 0})
        self.entity_id = entity["id"]
        self.journal()
        eid = self.entity_id
        prop = self.api.call("POST", f"/api/sinergiaentity/{eid}/property", {
            "propertyName": "titolo", "labelIT": "Titolo collaudo", "labelEN": "Titolo collaudo",
            "type": "STRING", "widget": "textbox", "entityId": eid, "option": "NONE",
            "searchable": True, "sortable": True, "tableColumn": True, "title": True})
        note_prop = self.api.call("POST", f"/api/sinergiaentity/{eid}/property", {
            "propertyName": "notaCollaudo", "labelIT": "Nota collaudo", "labelEN": "Nota collaudo",
            "type": "STRING", "widget": "textbox", "entityId": eid, "option": "NONE",
            "searchable": False, "sortable": False, "tableColumn": False, "title": False})
        rule = self.api.call("POST", "/api/rule/", {
            "name": self.rule_name, "code": self.fixture_rule(), "language": "java", "usage": "ACTION"})
        self.rule_id = rule["id"]
        self.journal()
        actions = []
        for name, label, kind, outcome in self.fixture_actions():
            actions.append(self.api.call("POST", f"/api/sinergiaentity/{eid}/action", {
                "name": name, "labelIT": label, "labelEN": label, "type": kind, "components": [],
                "ruleId": self.rule_id if kind == "Custom" else None, "workflowOutcome": outcome,
                "icon": "check_circle", "iconColor": "#194866"}))
        components = [
            {"id": prop["id"], "entityId": eid, "name": "titolo", "properties": True,
             "content": False, "structuredProperties": False},
            {"id": note_prop["id"], "entityId": eid, "name": "notaCollaudo", "properties": True,
             "content": False, "structuredProperties": False},
        ]
        permission = self.api.call("POST", f"/api/sinergiaentity/{eid}/permission", {
            "name": self.key + "Permission", "label": self.label, "entityId": eid,
            "readableComponent": components, "writableComponent": components,
            "addableComponent": [], "removableComponent": []})
        job = self.api.call("POST", f"/api/sinergiajob/{eid}/", {
            "jobName": self.key + "Job", "label": self.label, "permissions": [permission],
            "actions": [{**a, "entityId": eid} for a in actions]})
        job["entityId"] = eid
        for permission in job["permissions"]:
            permission["entityId"] = eid
        # Dedicated fixture policy only; never edit an existing business policy or account.
        policy = self.api.call("POST", f"/api/sinergiapolicy/{eid}/policy", {
            "name": self.key + "Policy", "label": self.label, "entityId": eid,
            "aces": [{"principalType": "EVERYONE", "principalSourceType": "LIST", "jobs": [job]}]})
        nodes = self.api.call("POST", "/api/workflow/nodes", {
            "containerId": self.container, "processId": self.key})
        workflow_nodes = []
        for node in nodes:
            uid = node["uniqueId"]
            if uid in self.nodes:
                workflow_nodes.append({"jbpmId": node["nodeId"], "uniqueId": uid,
                                       "type": node["type"], "policyId": policy["id"],
                                       "labelIT": self.nodes[uid][1], "labelEN": self.nodes[uid][1]})
        assert {n["uniqueId"] for n in workflow_nodes} == set(self.nodes), "KIE node catalog differs"
        workflow = self.api.call("POST", f"/api/sinergiaworkflow/{eid}/workflow", {
            "name": self.key + "Workflow", "label": self.label, "entityId": eid,
            "process": {"jbpmId": self.key, "container": self.container, "nodes": workflow_nodes}})
        cells = [
            {"componentId": prop["id"], "componentName": "titolo", "row": 1,
             "startingCol": 1, "endingCol": 6, "property": True, "content": False,
             "structProperty": False},
            {"componentId": note_prop["id"], "componentName": "notaCollaudo", "row": 2,
             "startingCol": 1, "endingCol": 6, "property": True, "content": False,
             "structProperty": False},
        ]
        layout = self.api.call("POST", f"/api/sinergialayout/{eid}/layout", {
            "name": self.key + "Layout", "entityId": eid, "accordions": [{
                "name": "Dati", "labelIT": "Dati", "labelEN": "Dati", "row": 0,
                "mobile": cells, "tablet": cells, "laptop": cells}]})
        full = self.current_entity()
        full.update(defaultWorkflowId=workflow["id"], defaultLayoutId=layout["id"])
        self.api.call("PUT", f"/api/sinergiaentity/{self.entity_id}", full)
        self.current_entity()
        self.api.call("PUT", f"/api/sinergiaentity/{self.entity_id}/deliverystatus/1")

    def action(self, page, label):
        page.get_by_role("button", name="Azioni", exact=True).click()
        with page.expect_response(lambda r: "/items/actions" in r.url
                                  and r.request.method in ("PUT", "POST"), timeout=90000) as pending:
            page.locator(".cdk-overlay-container").get_by_text(label, exact=True).click()
        if not pending.value.ok:
            # Do not read error bodies: nested service errors may never finish streaming.
            raise AssertionError(
                f"Client action failed: {label} (HTTP {pending.value.status})")
        result = pending.value.json()
        page.wait_for_load_state("networkidle")
        return result

    def instance(self, iid):
        return self.kie.call("GET", f"/containers/{self.container}/processes/instances/{iid}")

    def check_chart(self, page, item, node, excluded, completed=False, nodes=None,
                    keep_open=False, already_open=False):
        nodes = nodes or self.nodes
        iid = item["instance"]
        expected_state = 2 if completed else 1
        instance = until(
            lambda: (current if (current := self.instance(iid)).get("process-instance-state") == expected_state
                     else None),
            "Wrong real instance state")
        assert instance["process-instance-id"] == iid
        assert instance["container-id"] == self.container
        assert instance["process-id"] == self.key
        active = self.kie.call("GET", f"/queries/processes/instances/{iid}/nodes/instances?activeOnly=true")
        rows = [r for r in walk(active) if "node-id" in r]
        assert {r["node-id"] for r in rows} == (set() if completed else {node}), "KIE active nodes differ"
        # Click the real Stato link, reopen after every action (no page reload).
        state_link = page.locator('a[tabindex]').filter(has_text=nodes[node][1])
        expect(state_link).to_be_visible(timeout=60000)
        if not already_open:
            with page.expect_response(lambda r: "/items/workflow" in r.url, timeout=60000) as response:
                state_link.click()
            assert response.value.ok, "Popup chart request failed"
        dialog = page.locator("sinergia-item-workflow-chart")
        image = dialog.locator("img")
        expect(image).to_be_visible(timeout=30000)
        page.wait_for_function("""() => {
          const img = document.querySelector('sinergia-item-workflow-chart img');
          return img && img.complete && img.naturalWidth > 0 && img.naturalHeight > 0;
        }""")
        def rendered():
            svg = image_svg(image.get_attribute("src"))
            try:
                assert_diagram(svg, node, excluded, completed)
                return svg
            except AssertionError:
                return None
        svg = until(rendered, "Open popup did not update to the real KIE node", timeout=30)
        tag = f"{item['branch']}-{node}"
        (self.output / f"{tag}.svg").write_text(svg)
        marks = assert_diagram(svg, node, excluded, completed)
        page.locator("mat-dialog-container").screenshot(path=str(self.output / f"{tag}.png"),
                                                       animations="disabled")
        self.report["checks"].append({"branch": item["branch"], "node": node,
                                      "state": "completed" if completed else "active",
                                      "highlighted": marks,
                                      "kieActiveNodes": sorted({r["node-id"] for r in rows}),
                                      "kieInstance": iid,
                                      "kieProcessState": instance["process-instance-state"],
                                      "stateLabel": state_link.inner_text().strip()})
        self.journal()
        if not keep_open:
            dialog.get_by_role("button").click()
            expect(dialog).to_have_count(0)

    def client(self, page):
        page.goto(self.args.client_url)
        page.locator("sinergia-widget-login input").first.fill(os.environ["SINERGIA_E2E_FULL_USER"])
        page.locator('sinergia-widget-login input[type=password]').fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        page.locator("sinergia-widget-login button[mat-flat-button]").click()
        expect(page.locator("sinergia-widget-login")).to_have_count(0, timeout=60000)
        for branch, task, end, label in (
                ("yes", "_yes", "_endYes", "Approva collaudo"),
                ("no", "_no", "_endNo", "Rifiuta collaudo")):
            page.get_by_role("tab", name=self.label, exact=True).evaluate("e => e.click()")
            page.get_by_role("button", name="Nuovo", exact=True).first.click()
            marker = self.key + branch
            page.get_by_label("Titolo collaudo", exact=True).fill(marker)
            # Journal the ownership marker before creation, including ambiguous-response failures.
            item = {"branch": branch, "marker": marker, "id": None, "instance": None}
            self.items.append(item)
            self.journal()
            result = self.action(page, "Salva")
            item["id"] = owned_record(result, marker)
            self.journal()
            instances = self.kie.call("GET", f"/queries/containers/{self.container}/process/instances?status=1")
            rows = [r for r in walk(instances) if "process-instance-id" in r]
            assert len(rows) == 1, "Exactly one owned active instance expected"
            item["instance"] = rows[0]["process-instance-id"]
            self.journal()
            self.check_chart(page, item, "_review", ("_yes", "_no", "_endYes", "_endNo"))
            self.action(page, label)
            self.check_chart(page, item, task, ("_review", "_no" if branch == "yes" else "_yes"))
            self.action(page, "Concludi collaudo")
            self.check_chart(page, item, end, ("_review", "_yes", "_no",
                                             "_endNo" if branch == "yes" else "_endYes"), True)
            self.action(page, "Elimina")
            item["deleted"] = True
            self.journal()
        page.locator('button[aria-label="Profilo"]').click()
        page.locator("sinergia-widget-profile button[mat-flat-button]").click()
        expect(page.locator("sinergia-widget-login")).to_be_visible(timeout=30000)

    def cleanup(self):
        """Always attempt every cleanup stage; fail the run if any stage fails."""
        errors = []

        def attempt(name, fn):
            try:
                fn()
                self.report["cleanup"].append(name)
            except Exception:
                errors.append(name)
            self.journal()

        versions = getattr(self, "versions", None) or (
            [{"id": self.draft, "container": self.container}] if self.draft else [])
        for version in versions:
            version["resolved"] = False
            # Publication may have succeeded even if the browser lost its response.
            def resolve(version=version):
                saved = self.api.call("GET", f"/api/bpmn-process/{version['id']}")
                assert saved["processKey"] == self.key
                container = saved.get("containerId") or version["container"]
                if container:
                    assert re.fullmatch(r".+\." + re.escape(self.key) + r"_1\.0\.[1-9][0-9]*", container), \
                        "Refusing cleanup of an unowned container"
                version["container"] = container
                version["resolved"] = True
            attempt("resolve-owned-publication-" + version["id"], resolve)
            if not version["resolved"]:
                continue
            container = version["container"]
            if container:
                # Validate again if resolving failed, before making any destructive KIE call.
                assert re.fullmatch(r".+\." + re.escape(self.key) + r"_1\.0\.[1-9][0-9]*", container), \
                    "Refusing cleanup of an unowned container"

                def abort(container=container):
                    instances = self.kie.call("GET", f"/queries/containers/{container}/process/instances?status=1&status=4")
                    for row in walk(instances):
                        if "process-instance-id" in row and row.get("process-instance-state") in (1, 4):
                            assert row["process-id"] == self.key
                            self.kie.call("DELETE", f"/containers/{container}/processes/instances/{row['process-instance-id']}")
                attempt("abort-owned-active-instances-" + version["id"], abort)
        if any(not item.get("id") for item in self.items):
            def resolve_items():
                assert re.fullmatch(r"e2eChart[0-9a-f]{32}", self.entity_name)
                # Recover an item even when its create response was lost. Restrict the
                # query to the run's dedicated entity, then prove the exact marker.
                rows = self.api.call("POST", "/ws-impl/item/search/paged", {
                    "entityList": [self.entity_name], "pageNumber": 0, "pageSize": 10, "filters": []})
                for item in self.items:
                    if not item.get("id"):
                        matching = [row for row in rows if row.get("data", {}).get("titolo") == item["marker"]]
                        assert len(matching) <= 1, "Ambiguous owned item after lost response"
                        if matching:
                            item["id"] = owned_record(matching, item["marker"])
            attempt("resolve-items-after-ambiguous-creation", resolve_items)
        for item in self.items:
            if item.get("id") and not item.get("deleted"):
                def delete_item(item=item):
                    # Dedicated collection and exact ID; no search/delete against business data.
                    self.api.call("DELETE", f"/ws-impl/item/hierarchy/{item['id']}?cascade=false")
                    item["deleted"] = True
                attempt("delete-owned-item-" + item["branch"], delete_item)
            if item.get("id"):
                def verify_removed(item=item):
                    assert item.get("deleted"), "Owned item was not deleted"
                    remaining = self.api.call("GET", f"/ws-impl/entitiesCustom/{item['id']}?collectionName={self.entity_name}",
                                              absent=True)
                    assert remaining is None, "Owned item is still readable after delete"
                attempt("confirm-owned-item-removed-" + item["branch"], verify_removed)
        if self.entity_id:
            def delete_entity():
                entity = self.current_entity()
                assert entity["entityName"] == self.entity_name and self.entity_name.startswith("e2eChart")
                self.api.call("DELETE", f"/api/sinergiaentity/{self.entity_id}")
            attempt("retire-owned-entity", delete_entity)
        for version in versions:
            if not version["container"] or not version.get("resolved"):
                continue
            def unpublish(version=version):
                self.api.call("POST", f"/api/bpmn-process/{version['id']}/unpublish")
                state = self.api.call("GET", f"/api/bpmn-process/{version['id']}/status")
                assert state["status"] == "UNPUBLISHED"
                container = self.kie.call("GET", f"/containers/{version['container']}", absent=True)
                assert container is None or container.get("type") == "FAILURE", "Container still deployed"
            attempt("unpublish-and-confirm-container-removed-" + version["id"], unpublish)
        if self.rule_id:
            attempt("delete-owned-rule", lambda: self.api.call("DELETE", f"/api/rule/{self.rule_id}"))
        self.report["cleanupErrors"] = errors
        self.journal()
        assert not errors, "Cleanup incomplete: " + ", ".join(errors)


def main(scenario_type=Scenario):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--admin-url", default="http://127.0.0.1:5000/admin")
    parser.add_argument("--client-url", default="http://127.0.0.1:5000")
    parser.add_argument("--engine-url", default="http://127.0.0.1:8085")
    parser.add_argument("--kie-url", default="http://127.0.0.1:18180/kie-server/services/rest/server")
    args = parser.parse_args()
    for key in ("SINERGIA_E2E_FULL_USER", "SINERGIA_E2E_FULL_PASSWORD", "KIE_SERVER_USER", "KIE_SERVER_PASSWORD"):
        if not os.environ.get(key):
            parser.error("Missing environment variable: " + key)
    scenario = scenario_type(args)
    try:
        scenario.authenticate_api()
        with sync_playwright() as playwright:
            browser = playwright.chromium.launch(executable_path="/repl/tools/bin/chromium", args=["--no-sandbox"])
            try:
                admin = browser.new_page(viewport={"width": 1440, "height": 1000})
                admin.on("dialog", lambda d: d.accept())
                scenario.publish(admin)
                scenario.fixtures()
                client = browser.new_page(viewport={"width": 1440, "height": 1000})
                client.on("dialog", lambda d: d.accept())
                scenario.client(client)
                scenario.report["passed"] = True
            finally:
                browser.close()
    except Exception as error:
        # Only controlled errors are displayed: Playwright call logs can contain password fills.
        import traceback
        frames = traceback.extract_tb(error.__traceback__)
        local = [f for f in frames if Path(f.filename).name in ("workflow_state.py", "workflow_assertions.py", "workflow_async.py")]
        location = f"{Path(local[-1].filename).name}:{local[-1].lineno}" if local else "setup"
        scenario.report["failure"] = {"type": type(error).__name__, "location": location}
        if isinstance(error, ApiError):
            scenario.report["failure"]["endpoint"] = str(error)
        elif type(error) is AssertionError:
            scenario.report["failure"]["assertion"] = safe_failure(error)
        print(f"FAIL {type(error).__name__} at {location}", file=sys.stderr)
        return 1
    finally:
        try:
            scenario.cleanup()
        except Exception:
            scenario.report["passed"] = False
            print("FAIL cleanup: consult report.json", file=sys.stderr)
        scenario.journal()
        print("Report:", scenario.output / "report.json")
    if not scenario.report.get("passed") or scenario.report.get("cleanupErrors"):
        return 1
    print("OK: designer, publication, rendered workflow states, KIE comparison, cleanup")
    return 0


if __name__ == "__main__":
    sys.exit(main())
