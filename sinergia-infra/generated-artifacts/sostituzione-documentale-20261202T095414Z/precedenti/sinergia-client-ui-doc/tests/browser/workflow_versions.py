#!/usr/bin/env python3
"""Real coexistence of two publications: old item stays pinned, new item uses V2."""
import argparse
import os
from pathlib import Path
import sys
import traceback

from playwright.sync_api import sync_playwright, expect

from workflow_fixture import NODES, bpmn
from workflow_state import Api, Scenario, safe_failure, walk
from workflow_restart import KieRestart
from weakreferences import owned_record


def version_bpmn(key):
    """An interrupting, instance-scoped manual signal moves review to the YES task."""
    xml = bpmn(key)
    xml = xml.replace(' <bpmn2:process ', ' <bpmn2:signal id="manualSignal" name="e2e.manual"/>\n <bpmn2:process ')
    xml = xml.replace('sourceRef="_choice" targetRef="_yes"', 'sourceRef="_choice" targetRef="_mergeYes"')
    return xml.replace('  <bpmn2:exclusiveGateway', """
  <bpmn2:boundaryEvent id="_manual" name="Segnale manuale" attachedToRef="_review" cancelActivity="true">
    <bpmn2:signalEventDefinition signalRef="manualSignal"/>
  </bpmn2:boundaryEvent>
  <bpmn2:sequenceFlow id="_manualFlow" sourceRef="_manual" targetRef="_mergeYes"/>
  <bpmn2:exclusiveGateway id="_mergeYes" name="Unione" gatewayDirection="Converging"/>
  <bpmn2:sequenceFlow id="_mergedFlow" sourceRef="_mergeYes" targetRef="_yes"/>
  <bpmn2:exclusiveGateway""").replace("</bpmndi:BPMNPlane>", """
  <bpmndi:BPMNShape id="shape_manual" bpmnElement="_manual">
    <dc:Bounds x="280" y="240" width="36" height="36"/>
  </bpmndi:BPMNShape>
  <bpmndi:BPMNShape id="shape_mergeYes" bpmnElement="_mergeYes">
    <dc:Bounds x="440" y="78" width="46" height="46"/>
  </bpmndi:BPMNShape>
  <bpmndi:BPMNEdge id="edge_manualFlow" bpmnElement="_manualFlow">
    <di:waypoint x="298" y="258"/><di:waypoint x="460" y="258"/>
    <di:waypoint x="463" y="124"/>
  </bpmndi:BPMNEdge>
  <bpmndi:BPMNEdge id="edge_mergedFlow" bpmnElement="_mergedFlow">
    <di:waypoint x="486" y="101"/><di:waypoint x="500" y="101"/>
  </bpmndi:BPMNEdge>
 </bpmndi:BPMNPlane>""")


def second_version(key):
    """Distinct IDs AND labels make a wrong-version diagram/configuration observable."""
    xml = version_bpmn(key)
    for node in sorted(set(NODES) | {"_manual", "_mergeYes"}, key=len, reverse=True):
        xml = xml.replace(node, "_v2" + node)
    for label in sorted({n[1] for n in NODES.values()}, key=len, reverse=True):
        xml = xml.replace(label, label + " V2")
    return xml


class VersionScenario(Scenario):
    @staticmethod
    def versioned_node(item, node):
        return ("_v2" if item["branch"] == "v2" else "") + node

    def publish(self, page, xml=None, login=True):
        super().publish(page, xml or version_bpmn(self.key), login)

    def fixture_actions(self):
        return super().fixture_actions() + (
            ("assign", "Riassegna collaudo", "Custom", "ASSIGN"),
            ("assignPrevious", "Riassegna al profilo precedente collaudo", "Custom", "ASSIGN_PREVIOUS"),
            ("manual", "Segnale manuale collaudo", "Custom", "MANUAL"),
            ("check", "Verifica persistenza collaudo", "Custom", "CHECK"),
            ("actor", "Verifica profilo collaudo", "Custom", "ACTOR"))

    def fixture_rule(self):
        # Offline rule-generation tests use disposable fallback IDs; E2E resolves both real profiles.
        assignee = getattr(self, "assignment_owner", self.key[-24:])
        previous_assignee = getattr(self, "previous_assignment_owner", self.key[-24:])
        assignment_owners = getattr(self, "assignment_owners", {})
        assignment_owner_checks = "\n".join(
            f'   if ("{item_id}".equals(item.getId().toHexString())) assignedOwner = "{owner}";'
            for item_id, owner in assignment_owners.items())
        expected_action_profiles = getattr(self, "expected_action_profiles", {})
        expected_action_profile_checks = "\n".join(
            f'   if ("{item_id}".equals(item.getId().toHexString())) expectedActionProfile = "{owner}";'
            for item_id, owner in expected_action_profiles.items())
        peer_ids = ", ".join('"' + item["id"] + '"' for item in getattr(self, "items", []) if item.get("id"))
        checks = ""
        baseline_checks = ""
        for item in getattr(self, "restart_baselines", []):
            owner = "null" if item["owner"] is None else f'"{item["owner"]}"'
            owner_check = (f"!java.util.Objects.equals({owner}, persisted.getTaskSummary().getActualOwner())"
                           if item.get("checkOwner", True) else "false")
            baseline_checks += f"""
   {{
    Item persisted = sdk.getItemById("{item['id']}", item.getCollectionName(), parameters);
    if (!"{item['container']}".equals(persisted.getContainerId()) ||
        !"{self.key}".equals(persisted.getProcessId()) ||
        !"{item['instance']}".equals(String.valueOf(persisted.getWorkflowInstanceId())) ||
         !"{item['task']}".equals(String.valueOf(persisted.getWorkflowTaskId()))) {{
       throw new IllegalStateException("Restart oracle: persisted identity mismatch");
     }}
     if (persisted.getTaskSummary() == null) {{
       throw new IllegalStateException("Restart oracle: persisted task summary missing");
     }}
     if ({owner_check}) {{
       throw new IllegalStateException("Restart oracle: application owner mismatch");
     }}
     if (persisted.getTaskSummary().getZoonWorkflowNode() == null ||
         !"{item['node']}".equals(persisted.getTaskSummary().getZoonWorkflowNode().getUniqueId())) {{
       throw new IllegalStateException("Restart oracle: workflow node mismatch");
     }}
     if (persisted.getTaskSummary().getZoonWorkflowNode().getPolicyId() == null ||
         !"{self.version_policies[item['container']]}".equals(
           persisted.getTaskSummary().getZoonWorkflowNode().getPolicyId().toHexString())) {{
       throw new IllegalStateException("Restart oracle: workflow policy mismatch");
    }}
   }}"""
        for container, policy in getattr(self, "version_policies", {}).items():
            checks += f"""
   if ("{container}".equals(item.getContainerId()) &&
       (saved.getTaskSummary().getZoonWorkflowNode() == null ||
        !"{policy}".equals(saved.getTaskSummary().getZoonWorkflowNode().getPolicyId().toHexString()))) {{
     throw new IllegalStateException("Wrong persisted version policy");
   }}"""
        return f"""
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.service.ActionOutcomeContext;
import java.util.List;
import java.util.Map;
public class {self.rule_name} {{
 public Object run(Map parameters) {{
  SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");
  Item item = (Item) ((List) parameters.get("itemList")).get(0);
  String command = ActionOutcomeContext.get();
   String assignedOwner = "{assignee}";
{assignment_owner_checks}
  if ("CHECK".equals(command)) {{
   {baseline_checks}
   return null;
  }}
   if ("ACTOR".equals(command)) {{
    String expectedActionProfile = null;
{expected_action_profile_checks}
    Map currentUserInfo = (Map) parameters.get("currentUserInfo");
    if (expectedActionProfile == null ||
        !expectedActionProfile.equals(currentUserInfo.get("currentProfile"))) {{
     throw new IllegalStateException("Client action used a different profile identity");
    }}
    return null;
   }}
  Map peers = new java.util.LinkedHashMap();
  if ("ASSIGN".equals(command) || "ASSIGN_PREVIOUS".equals(command) || "MANUAL".equals(command)) {{
   String[] ids = new String[] {{{peer_ids}}};
   for (int i = 0; i < ids.length; i++) {{
    if (!ids[i].equals(item.getId().toHexString())) {{
     peers.put(ids[i], sdk.getItemById(ids[i], item.getCollectionName(), parameters).getTaskSummary());
    }}
   }}
  }}
  if ("ASSIGN".equals(command) || "ASSIGN_PREVIOUS".equals(command)) {{
   String owner = "ASSIGN_PREVIOUS".equals(command) ? "{previous_assignee}" : assignedOwner;
   sdk.assignTask(item, owner);
  }} else if ("MANUAL".equals(command)) {{
   sdk.sendSignal(item, "e2e.manual", java.util.Collections.singletonMap("source", "sdk"));
  }} else {{
   sdk.signal(item);
  }}
  Item saved = sdk.getItemById(item.getId().toHexString(), item.getCollectionName(), parameters);
  if (!item.getContainerId().equals(saved.getContainerId()) ||
      !item.getProcessId().equals(saved.getProcessId()) ||
      !item.getWorkflowInstanceId().equals(saved.getWorkflowInstanceId())) {{
   throw new IllegalStateException("Manual command changed process identity");
  }}
  if ("ASSIGN".equals(command) || "ASSIGN_PREVIOUS".equals(command)) {{
   String expectedOwner = "ASSIGN_PREVIOUS".equals(command) ? "{previous_assignee}" : assignedOwner;
   if (!expectedOwner.equals(saved.getTaskSummary().getActualOwner()) ||
       !item.getWorkflowTaskId().equals(saved.getWorkflowTaskId())) {{
    throw new IllegalStateException("Assignment did not preserve the task or change the owner");
   }}
  }}
  {checks}
  for (Object peerId : peers.keySet()) {{
   Item peer = sdk.getItemById((String) peerId, item.getCollectionName(), parameters);
   if (!peers.get(peerId).equals(peer.getTaskSummary())) {{
    throw new IllegalStateException("Manual command changed another item's persisted workflow");
   }}
  }}
  return null;
 }}
}}"""

    def select_catalog(self, page):
        # Initial dashboard requests can replace the selected panel after a premature click.
        page.wait_for_load_state("networkidle")
        page.get_by_role("tab", name=self.label, exact=True).evaluate("e => e.click()")
        expect(page.get_by_role("tab", name=self.label, exact=True)).to_have_attribute(
            "aria-selected", "true")
        page.wait_for_load_state("networkidle")

    def create_item(self, page, branch, marker_suffix=None):
        self.select_catalog(page)
        page.get_by_role("button", name="Nuovo", exact=True).first.click()
        marker = self.key + (marker_suffix or branch)
        page.get_by_label("Titolo collaudo", exact=True).fill(marker)
        item = {"branch": branch, "marker": marker, "id": None, "instance": None,
                "container": self.container, "url": None, "expectedNode": "_review"}
        self.items.append(item)
        self.journal()
        result = self.action(page, "Salva")
        item["id"] = owned_record(result, marker)
        self.journal()
        rows = [r for r in walk(self.kie.call(
            "GET", f"/queries/containers/{self.container}/process/instances?status=1"))
                if "process-instance-id" in r]
        known = {i["instance"] for i in self.items if i["instance"] is not None}
        created = [r for r in rows if r["process-instance-id"] not in known]
        assert len(created) == 1 and created[0]["process-id"] == self.key, \
            "Exactly one new owned active instance expected"
        item["instance"] = created[0]["process-instance-id"]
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
            expected = self.versioned_node(item, node)
            excluded = tuple(k for k in set(mapping) | set(NODES) if k != expected)
            self.check_chart(page, item, expected, excluded, completed, nodes=mapping)
            if not completed:
                item["expectedNode"] = expected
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
        source = next(p for p in full["policies"] if p["id"] == policy)
        second_policy = self.api.call("POST", f"/api/sinergiapolicy/{self.entity_id}/policy", {
            "name": self.key + "PolicyV2", "label": self.label + " V2",
            "entityId": self.entity_id, "aces": source["aces"]})
        # Adding a relation versions the entity; never POST the workflow against its retired ID.
        full = self.current_entity()
        old = next(w for w in full["workflows"] if w["id"] == full["defaultWorkflowId"])
        policy = next(n["policyId"] for n in old["process"]["nodes"] if n.get("policyId"))
        second_policy = next(p for p in full["policies"] if p["name"] == self.key + "PolicyV2")
        assert second_policy["id"] != policy, "Version policies must differ"
        mapping = {"_v2" + k: v for k, v in NODES.items()}
        configured = [{"jbpmId": n["nodeId"], "uniqueId": n["uniqueId"], "type": n["type"],
                       "policyId": second_policy["id"], "labelIT": mapping[n["uniqueId"]][1] + " V2",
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
        self.version_policies = {old["process"]["container"]: policy, self.container: second_policy["id"]}
        self.report["checks"].append("Default changed to V2 while V1 instance remains active")
        self.journal()

    def snapshot(self, item):
        """Read only; no item reconciliation that could hide a command's bad write."""
        instance = self.kie.call("GET", f"/containers/{item['container']}/processes/instances/{item['instance']}")
        active = self.kie.call("GET", f"/queries/processes/instances/{item['instance']}/nodes/instances?activeOnly=true")
        tasks = self.kie.call("GET", f"/queries/tasks/instances/process/{item['instance']}")
        return {"state": instance["process-instance-state"],
                "container": instance["container-id"], "process": instance["process-id"],
                "instance": instance["process-instance-id"],
                "tasks": sorted((r["task-id"], r["task-status"], r.get("task-actual-owner"))
                                for r in walk(tasks) if "task-id" in r),
                "nodes": sorted((r["node-id"], r["node-instance-id"])
                                for r in walk(active) if "node-id" in r)}

    def install_oracle(self):
        updated_rule = self.api.call("PUT", f"/api/rule/{self.rule_id}", {
            "id": self.rule_id, "name": self.rule_name, "code": self.fixture_rule(),
            "language": "java", "usage": "ACTION"})
        self.rule_id = updated_rule["id"]
        self.manual_oracle_installed = True
        self.journal()

    def resolve_test_assignee(self):
        """Resolve a restricted account with two enabled profiles and a distinct former owner."""
        username = os.environ["SINERGIA_E2E_RESTRICTED_USER"]
        password = os.environ["SINERGIA_E2E_RESTRICTED_PASSWORD"]
        restricted = self.resolve_test_profile(username, password)
        current = restricted["profile"]
        enabled = [profile for profile in restricted["profiles"]
                   if profile.get("enabled") is True
                   and isinstance(profile.get("jcrUUID"), str)
                   and len(profile["jcrUUID"]) == 24
                   and all(character in "0123456789abcdefABCDEF" for character in profile["jcrUUID"])]
        assert len({profile["jcrUUID"] for profile in enabled}) >= 2, \
            "Restricted E2E account must have at least two enabled profiles"
        alternate = next(profile for profile in enabled
                         if profile["jcrUUID"] != current["jcrUUID"])
        full_username = os.environ["SINERGIA_E2E_FULL_USER"]
        full = self.resolve_test_profile(full_username, os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        assert full["profile_id"] != restricted["profile_id"], \
            "The E2E accounts must resolve to distinct active profiles"
        self.assignee_api = restricted["api"]
        self.assignee_username = username
        self.assignment_owner = restricted["profile_id"]
        self.alternate_assignment_owner = alternate["jcrUUID"]
        self.assignee_profiles = [current, alternate]
        self.previous_profile_api = full["api"]
        self.previous_profile_username = full_username
        self.previous_assignment_owner = full["profile_id"]

    def current_assignee_profile(self):
        """Read which profile the account currently has selected."""
        profiles = self.assignee_api.call(
            "GET", "/ws-impl/auth/users/profiles",
            extra_headers={"x-username": self.assignee_username, "x-tenant-id": "master"})
        current = [profile for profile in profiles if profile.get("current") is True]
        assert len(current) == 1, "The Client account must have exactly one selected profile"
        return current[0]

    def resolve_test_profile(self, username, password, role_name=None):
        anonymous = Api(self.args.engine_url)
        login = anonymous.call("POST", "/public/local-auth/login",
                               {"username": username, "password": password})
        assert login.get("success") and login.get("accessToken"), \
            "E2E account could not authenticate"
        account_api = Api(self.args.engine_url, "Bearer " + login["accessToken"])
        profiles = account_api.call(
            "GET", "/ws-impl/auth/users/profiles",
            extra_headers={"x-username": username, "x-tenant-id": "master"})
        matching = [profile for profile in profiles
                    if profile.get("enabled") is True
                    and profile.get("current") is True
                    and (role_name is None or (profile.get("roleName") or "").casefold() == role_name)
                    and isinstance(profile.get("jcrUUID"), str)
                    and len(profile["jcrUUID"]) == 24
                    and all(character in "0123456789abcdefABCDEF"
                            for character in profile["jcrUUID"])]
        assert len(matching) == 1, \
            f"E2E account must have exactly one active{(' ' + role_name) if role_name else ''} profile"
        return {"api": account_api, "username": username, "profile": matching[0],
                "profiles": profiles, "profile_id": matching[0]["jcrUUID"]}

    def select_assignee_profile(self, page, profile_id):
        """Switch through the Client picker and confirm the server-selected identity."""
        if self.current_assignee_profile().get("jcrUUID") == profile_id:
            return

        profiles = self.assignee_api.call(
            "GET", "/ws-impl/auth/users/profiles",
            extra_headers={"x-username": self.assignee_username, "x-tenant-id": "master"})
        target = next(profile for profile in profiles if profile.get("jcrUUID") == profile_id)
        current_id = self.current_assignee_profile()["jcrUUID"]
        switchable = [profile for profile in profiles if profile.get("jcrUUID") != current_id]
        target_index = next(index for index, profile in enumerate(switchable)
                            if profile.get("jcrUUID") == profile_id)

        page.locator("button[mat-mini-fab][aria-label]").last.click()
        profile_rows = page.locator(
            "sinergia-list-profiles .sinergia-widget-profile__profile-line")
        expect(profile_rows).to_have_count(len(switchable), timeout=30000)
        row = profile_rows.nth(target_index)
        descriptions = target.get("roleDescriptionMultilingual") or {}
        visible_name = next((value for value in descriptions.values() if value), None)
        if visible_name:
            expect(row).to_contain_text(visible_name)
        with page.expect_response(lambda response:
                                  "currentlyUsed" in response.url
                                  and response.request.method == "PUT",
                                  timeout=30000):
            with page.expect_response(
                    lambda response: "entities/todolist" in response.url
                    and response.request.method == "GET",
                    timeout=60000) as chart_response:
                row.click()
        expect(page.locator("sinergia-list-profiles")).to_have_count(0, timeout=30000)
        page.wait_for_load_state("networkidle")
        assert self.current_assignee_profile().get("jcrUUID") == profile_id, \
            "Client profile picker did not select the requested profile identity"
        return self.todo_count_from_response(chart_response.value)

    def assigned_items(self):
        """Use the same MY_ITEMS scope as the Client to identify this profile's tasks."""
        return self.assigned_items_for(
            self.assignee_api, self.assignee_username,
            self.current_assignee_profile()["jcrUUID"])

    def assigned_items_for(self, account_api, username, profile_id):
        return account_api.call(
            "POST", "/ws-impl/item/search/paged",
            {"entityList": [self.entity_name], "pageNumber": 0, "pageSize": 50,
             "filters": [], "searchType": "MY_ITEMS"},
            extra_headers={"x-username": username, "x-tenant-id": "master",
                           "x-profile-id": profile_id})

    @staticmethod
    def assigned_markers(rows):
        return sorted(row.get("data", {}).get("titolo") for row in rows)

    @staticmethod
    def client_task_markers(page):
        return sorted(value.strip() for value in page.locator(
            "sinergia-widget-entity tr[mat-row] a").all_text_contents() if value.strip())

    @staticmethod
    def client_todo_badge(page):
        return int(page.locator(
            "sinergia-widget-todo-list .mat-badge-content").inner_text().strip())

    def assert_assignment_transfer(self, former_api, former_username,
                                   former_profile_id, new_api, new_username, new_profile_id,
                                   item, former_before, new_before, assigned_to_former):
        former_after = self.assigned_markers(self.assigned_items_for(
            former_api, former_username, former_profile_id))
        new_after = self.assigned_markers(self.assigned_items_for(new_api, new_username, new_profile_id))
        marker = item["marker"]
        expected_former = sorted(
            former_before + [marker] if assigned_to_former
            else [value for value in former_before if value != marker])
        expected_new = sorted(
            ([value for value in new_before if value != marker] if assigned_to_former
             else new_before + [marker]))
        assert former_after == expected_former, \
            "Reassignment changed the former profile's unrelated Client tasks"
        assert new_after == expected_new, \
            "Reassignment changed the new profile's unrelated Client tasks"
        assert (marker in former_after) is assigned_to_former, \
            "Task visibility does not match its new owner for the former profile"
        assert (marker in new_after) is (not assigned_to_former), \
            "Task visibility does not match its new owner for the receiving profile"
        return former_after, new_after

    @staticmethod
    def assert_started_task_progress_preserved(before, after, task_id):
        """Reassignment may change ownership, but must not restart or advance the task."""
        for field in ("state", "container", "process", "instance", "nodes"):
            assert before[field] == after[field], \
                f"Reassignment changed the workflow {field}"
        assert before["state"] == after["state"] == 1, \
            "Reassignment changed the active process state"
        before_task = [task for task in before["tasks"] if task[0] == task_id]
        after_task = [task for task in after["tasks"] if task[0] == task_id]
        assert len(before_task) == len(after_task) == 1, \
            "Reassignment lost or duplicated the started task"
        assert before_task[0][1] == after_task[0][1] == "InProgress", \
            "Reassignment changed the started task's workflow status"
        assert [(task[0], task[1]) for task in before["tasks"]] == [
            (task[0], task[1]) for task in after["tasks"]], \
            "Reassignment changed task identities or statuses"

    def client_todo_count(self, page):
        """Read the actual Client To-do widget response after a full profile refresh."""
        with page.expect_response(
                lambda response: "entities/todolist" in response.url
                and response.request.method == "GET",
                timeout=60000) as chart_response:
            page.reload(wait_until="networkidle")
        return self.todo_count_from_response(chart_response.value)

    @staticmethod
    def todo_count_from_response(response):
        payload = response.json()
        entries = payload.get("data", payload) if isinstance(payload, dict) else payload
        assert isinstance(entries, list), "Client To-do chart must return an entry list"
        return sum(int(entry.get("value", 0)) for entry in entries if isinstance(entry, dict))

    def login_restricted_client(self, page):
        page.goto(self.args.client_url)
        page.locator("sinergia-widget-login input").first.fill(self.assignee_username)
        page.locator('sinergia-widget-login input[type=password]').fill(
            os.environ["SINERGIA_E2E_RESTRICTED_PASSWORD"])
        page.locator("sinergia-widget-login button[mat-flat-button]").click()
        expect(page.locator("sinergia-widget-login")).to_have_count(0, timeout=60000)

    def login_previous_profile_client(self, page):
        page.goto(self.args.client_url)
        page.locator("sinergia-widget-login input").first.fill(self.previous_profile_username)
        page.locator('sinergia-widget-login input[type=password]').fill(
            os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        page.locator("sinergia-widget-login button[mat-flat-button]").click()
        expect(page.locator("sinergia-widget-login")).to_have_count(0, timeout=60000)

    def resume_task_as_assignee(self, admin_page, item, peers):
        """Verify that Client task visibility and actions follow the selected profile."""
        other_item = peers[0]
        self.assignment_owners = {
            item["id"]: self.assignment_owner,
            other_item["id"]: self.alternate_assignment_owner,
            peers[1]["id"]: self.assignment_owner,
        }
        self.expected_action_profiles = {
            item["id"]: self.assignment_owner,
            other_item["id"]: self.alternate_assignment_owner,
        }
        self.install_oracle()
        for target in (other_item, item):
            self.open_item(admin_page, target)
            self.action(admin_page, "Riassegna collaudo")
            active = [task for task in self.snapshot(target)["tasks"] if task[1] == "Reserved"]
            assert len(active) == 1, "Each enabled profile must receive one active task"
        peer_before = [self.snapshot(peer) for peer in peers]
        assigned = [task for task in self.snapshot(item)["tasks"] if task[1] == "Reserved"]
        assert len(assigned) == 1, "Selected profile must own exactly one active V2 task"

        browser = admin_page.context.browser
        assignee_page = browser.new_page(viewport={"width": 1440, "height": 1000})
        assignee_page.on("dialog", lambda dialog: dialog.accept())
        former_page = browser.new_page(viewport={"width": 1440, "height": 1000})
        former_page.on("dialog", lambda dialog: dialog.accept())
        try:
            self.login_restricted_client(assignee_page)
            expect(assignee_page.locator("sinergia-widget-todo-list")).to_be_visible(timeout=60000)
            expect(assignee_page.locator(
                "sinergia-widget-todo-list .mat-badge-content")).to_be_visible(timeout=60000)
            task_rows = self.assigned_items()
            markers = self.assigned_markers(task_rows)
            assert set(markers) == {item["marker"], peers[1]["marker"]}, \
                "Selected profile must see only its two assigned Client tasks"
            assert other_item["marker"] not in markers, \
                "Client task search included a task assigned to another profile"
            assert self.client_todo_count(assignee_page) == 2, \
                "Client To-do widget must show both tasks assigned to the selected profile"
            primary_actor_requests = []
            assignee_page.on(
                "request",
                lambda request: primary_actor_requests.append(request.url)
                if "/items/actions" in request.url and request.method in ("PUT", "POST") else None)
            before_primary_actor_check = self.snapshot(item)
            self.action(assignee_page, "Verifica profilo collaudo")
            assert len(primary_actor_requests) == 1 \
                and self.snapshot(item) == before_primary_actor_check, \
                "The primary profile action must use its selected identity without changing the task"

            # Start the exact reserved task, then transfer it while KIE reports InProgress.
            self.kie.call(
                "PUT", f"/containers/{item['container']}/tasks/{assigned[0][0]}/states/started", {})
            before_transfer = self.snapshot(item)
            started = [task for task in before_transfer["tasks"] if task[0] == assigned[0][0]]
            assert len(started) == 1 and started[0][1] == "InProgress", \
                "The reassignment fixture task must be InProgress before transfer"
            assert before_transfer["instance"] == item["instance"] \
                and before_transfer["container"] == item["container"] \
                and before_transfer["process"] == self.key \
                and before_transfer["state"] == 1, \
                "Started fixture task has the wrong active process identity"

            restricted_before = markers
            full_before = self.assigned_markers(self.assigned_items_for(
                self.previous_profile_api, self.previous_profile_username,
                self.previous_assignment_owner))
            assert item["marker"] not in full_before, \
                "The receiving profile already sees a task assigned to the restricted profile"
            self.open_item(admin_page, item)
            self.action(admin_page, "Riassegna al profilo precedente collaudo")
            after_transfer = self.snapshot(item)
            self.assert_started_task_progress_preserved(
                before_transfer, after_transfer, assigned[0][0])
            restricted_after, full_after = self.assert_assignment_transfer(
                self.assignee_api, self.assignee_username, self.assignment_owner,
                self.previous_profile_api, self.previous_profile_username, self.previous_assignment_owner,
                item, restricted_before, full_before, assigned_to_former=False)

            self.login_previous_profile_client(former_page)
            expect(former_page.locator("sinergia-widget-todo-list")).to_be_visible(timeout=60000)
            expect(former_page.get_by_role("link", name=item["marker"], exact=True)).to_be_visible(
                timeout=60000)
            former_unrelated_before = [
                marker for marker in self.client_task_markers(former_page) if marker != item["marker"]]
            restricted_unrelated_before = [
                marker for marker in self.client_task_markers(assignee_page) if marker != item["marker"]]
            former_badge_before = self.client_todo_badge(former_page)
            restricted_badge_before = self.client_todo_badge(assignee_page)
            former_url = former_page.url
            restricted_url = assignee_page.url

            self.open_item(admin_page, item)
            self.action(admin_page, "Riassegna collaudo")
            full_after_final, restricted_after_final = self.assert_assignment_transfer(
                self.previous_profile_api, self.previous_profile_username, self.previous_assignment_owner,
                self.assignee_api, self.assignee_username, self.assignment_owner,
                item, full_after, restricted_after, assigned_to_former=False)
            final_transfer = self.snapshot(item)
            self.assert_started_task_progress_preserved(
                before_transfer, final_transfer, assigned[0][0])

            expect(former_page.get_by_role("link", name=item["marker"], exact=True)).to_have_count(
                0, timeout=45000)
            expect(assignee_page.get_by_role("link", name=item["marker"], exact=True)).to_be_visible(
                timeout=45000)
            assert [marker for marker in self.client_task_markers(former_page)
                    if marker != item["marker"]] == former_unrelated_before, \
                "The former profile's unrelated Client task rows changed during reassignment"
            assert [marker for marker in self.client_task_markers(assignee_page)
                    if marker != item["marker"]] == restricted_unrelated_before, \
                "The receiving profile's unrelated Client task rows changed during reassignment"
            expect(former_page.locator(
                "sinergia-widget-todo-list .mat-badge-content")).to_have_text(
                    str(former_badge_before - 1), timeout=45000)
            expect(assignee_page.locator(
                "sinergia-widget-todo-list .mat-badge-content")).to_have_text(
                    str(restricted_badge_before + 1), timeout=45000)
            assert former_page.url == former_url and assignee_page.url == restricted_url, \
                "Client task lists navigated instead of refreshing in place"
            assert item["marker"] not in full_after_final and item["marker"] in restricted_after_final

            self.open_item(assignee_page, item)
            before_task = self.snapshot(item)
            self.assert_started_task_progress_preserved(
                before_transfer, before_task, assigned[0][0])
            active = [task for task in before_task["tasks"] if task[1] == "InProgress"]
            assert len(active) == 1 and active[0][0] == assigned[0][0], \
                "Client opened a different InProgress task than the one assigned"
            action_requests = []
            assignee_page.on(
                "request",
                lambda request: action_requests.append(request.url)
                if "/items/actions" in request.url and request.method in ("PUT", "POST") else None)
            self.action(assignee_page, "Segnale manuale collaudo")
            assert len(action_requests) == 1, \
                "The receiving profile's Client must submit the workflow action exactly once"
            self.chart(assignee_page, item, "_yes")
            after_task = self.snapshot(item)
            completed = [task for task in after_task["tasks"] if task[0] == active[0][0]]
            assert len(completed) == 1 and completed[0][1] == "Completed", \
                "The reassigned InProgress task must be completed exactly once"
            successors = [task for task in after_task["tasks"]
                          if task[1] in ("Ready", "Reserved", "InProgress", "Suspended")]
            assert len(successors) == 1 and successors[0][0] != active[0][0], \
                "Completing the reassigned task must leave exactly one successor"
            assert after_task["state"] == before_task["state"] == 1 \
                and after_task["instance"] == before_task["instance"] \
                and after_task["container"] == before_task["container"] \
                and after_task["process"] == before_task["process"], \
                "Receiving profile action changed the process identity or state"
            assert peer_before == [self.snapshot(peer) for peer in peers], \
                "The assignee action changed an unassigned V1 or sentinel instance"

            assert self.current_assignee_profile().get("jcrUUID") == self.assignment_owner, \
                "The V2 Client action must run with its assigned profile selected"
            alternate_todo_count = self.select_assignee_profile(
                assignee_page, self.alternate_assignment_owner)
            alternate_rows = self.assigned_items()
            alternate_markers = [row.get("data", {}).get("titolo") for row in alternate_rows]
            assert alternate_markers == [other_item["marker"]], \
                "Client MY_ITEMS must change to the task assigned to the newly selected profile"
            assert alternate_todo_count == 1, \
                "Client To-do widget must change to the alternate profile without a page reload"

            self.open_item(assignee_page, other_item)
            alternate_before = self.snapshot(other_item)
            alternate_active = [task for task in alternate_before["tasks"] if task[1] == "Reserved"]
            assert len(alternate_active) == 1, \
                "Alternate profile must open its own reserved task"
            assert self.current_assignee_profile().get("jcrUUID") == self.alternate_assignment_owner, \
                "The alternate profile task must be acted on under that selected identity"
            alternate_actor_requests = []
            assignee_page.on(
                "request",
                lambda request: alternate_actor_requests.append(request.url)
                if "/items/actions" in request.url and request.method in ("PUT", "POST") else None)
            before_alternate_actor_check = self.snapshot(other_item)
            self.action(assignee_page, "Verifica profilo collaudo")
            assert len(alternate_actor_requests) == 1 \
                and self.snapshot(other_item) == before_alternate_actor_check, \
                "The alternate profile check must use its profile identity without changing the task"
            alternate_action_requests = []
            assignee_page.on(
                "request",
                lambda request: alternate_action_requests.append(request.url)
                if "/items/actions" in request.url and request.method in ("PUT", "POST") else None)
            self.action(assignee_page, "Riassegna collaudo")
            assert len(alternate_action_requests) == 1, \
                "The alternate profile's Client action must be submitted exactly once"
            self.chart(assignee_page, other_item, "_review")
            alternate_after = self.snapshot(other_item)
            alternate_active_after = [task for task in alternate_after["tasks"]
                                      if task[1] == "Reserved"]
            assert len(alternate_active_after) == 1 \
                and alternate_active_after[0][0] == alternate_active[0][0], \
                "The alternate profile action must preserve its own active task"
            assert [row.get("data", {}).get("titolo") for row in self.assigned_items()] \
                == [other_item["marker"]], \
                "The alternate profile must retain only its own active successor task"
            assert peer_before[1] == self.snapshot(peers[1]), \
                "A profile action changed an unrelated sentinel instance"
            self.select_assignee_profile(assignee_page, self.assignment_owner)
            assert self.current_assignee_profile().get("jcrUUID") == self.assignment_owner, \
                "The profile switch test must restore the account's initial selected profile"

            self.report["checks"].append({
                "clientTasksFollowSelectedProfile": {
                    "item": item["id"], "branch": item["branch"],
                    "taskBefore": active[0][0], "successorTask": successors[0][0],
                    "assignedTaskCount": len(markers), "actionRequestCount": len(action_requests),
                    "actionExecutedOnce": True,
                    "unassignedPeersUnchanged": [peer["id"] for peer in peers],
                    "realRestrictedProfile": True,
                    "alternateItem": other_item["id"],
                    "profileIdentityActionCount": len(primary_actor_requests) + len(alternate_actor_requests),
                    "alternateActionRequestCount": len(alternate_action_requests),
                    "alternateActionExecutedOnce": True,
                    "profileTasksSeparated": True,
                    "sentinelTaskStayedAssignedToPrimaryProfile": peers[1]["id"],
                    "realAccountWithMultipleEnabledProfiles": True,
                },
                "reassignedInProgressTask": {
                    "item": item["id"],
                    "taskId": assigned[0][0],
                    "statusBeforeAndAfterTransfer": "InProgress",
                    "processStateBeforeAndAfterTransfer": 1,
                    "formerProfilePreviouslySawTask": True,
                    "formerNoLongerSeesWithoutReload": True,
                    "newProfileSeesWithoutReload": True,
                    "supportedRefreshIntervalMs": 15000,
                    "unrelatedRowsAndBadgesPreserved": True,
                    "completedExactlyOnce": True,
                    "unrelatedTasksPreserved": True,
                }})
            self.journal()
        finally:
            assignee_page.close()
            former_page.close()

    def restart_with_open_instances(self, page, sentinel):
        """Restart KIE with the same post-signal tasks, including one InProgress task."""
        self.install_oracle()
        # The sentinel also needs a known application owner for the SDK-only oracle.
        self.open_item(page, sentinel)
        self.action(page, "Riassegna collaudo")
        before = [self.snapshot(item) for item in self.items]
        self.restart_baselines = []
        for item, state in zip(self.items, before):
            assert state["state"] == 1 and state["container"] == item["container"], \
                "Restart requires original active instances"
            assert state["process"] == self.key and state["instance"] == item["instance"], \
                "Restart requires original process identities"
            active_tasks = [task for task in state["tasks"]
                            if task[1] in ("Ready", "Reserved", "InProgress", "Suspended")]
            assert len(active_tasks) == 1, "Restart requires one active task per item"
            active_nodes = [node for node, _instance in state["nodes"]]
            expected_node = item.get("expectedNode")
            assert expected_node and active_nodes == [expected_node], \
                "Restart requires exactly one active expected node"
            task_id, status, _kie_owner = active_tasks[0]
            if item.get("resumeTaskId") is not None:
                assert task_id == item["resumeTaskId"] and status == "InProgress", \
                    "The resumed task must be InProgress before the first KIE restart"
            assigned_owner = getattr(self, "assignment_owner", self.key[-24:])
            default_owner = (assigned_owner if item["branch"] in ("v1", "v2")
                             else self.key[-24:])
            expected_owner = getattr(self, "assignment_owners", {}).get(
                item["id"], default_owner)
            self.restart_baselines.append({**item, "task": task_id, "status": status,
                                           "owner": expected_owner, "checkOwner": True,
                                           "node": expected_node})
        self.install_oracle()
        # CHECK reads SDK persistence, not the Client detail/reconciliation path.
        self.report["restart"] = {"requested": True, "before": before, "completed": False}
        self.journal()
        self.action(page, "Verifica persistenza collaudo")
        evidence = KieRestart(self.args.wildfly_home, self.args.kie_controller).restart(
            self.kie, list(dict.fromkeys(item["container"] for item in self.items)))
        after = [self.snapshot(item) for item in self.items]
        assert before == after, "KIE restart changed original instances, nodes, tasks or owners"
        # Do not reopen V1/V2 first: a read/reconciliation must not repair a failed persistence check.
        self.action(page, "Verifica persistenza collaudo")
        self.report["restart"].update(evidence, after=after, completed=True,
                                      persistedPolicyAndOwnerChecked=True)
        self.journal()
        return after

    def restart_after_manual_commands(self, page, expected_after_first_restart):
        """Restart KIE again without changing any task between the two restarts."""
        before = [self.snapshot(item) for item in self.items]
        assert before == expected_after_first_restart, \
            "Task identity or sentinel state changed between consecutive KIE restarts"
        self.restart_baselines = []
        for item, state in zip(self.items, before):
            assert state["state"] == 1 and state["container"] == item["container"], \
                "Second restart requires original active instances"
            assert state["process"] == self.key and state["instance"] == item["instance"], \
                "Second restart requires original process identities"
            active_tasks = [task for task in state["tasks"]
                            if task[1] in ("Ready", "Reserved", "InProgress", "Suspended")]
            assert len(active_tasks) == 1, "Second restart requires one active task per item"
            active_nodes = [node for node, _instance in state["nodes"]]
            expected_node = item.get("expectedNode")
            assert expected_node and len(active_nodes) == 1, \
                "Second restart requires exactly one active expected node"
            task_id, status, _kie_owner = active_tasks[0]
            if item.get("resumeTaskId") is not None:
                assert task_id == item["resumeTaskId"] and status == "InProgress", \
                    "The resumed task must remain InProgress before the second KIE restart"
            # KIE's technical REST owner is not the SDK's persisted profile ID.
            # The SDK-only CHECK below verifies the app owner after restart.
            assigned_owner = getattr(self, "assignment_owner", self.key[-24:])
            default_owner = (assigned_owner if item["branch"] in ("v1", "v2")
                             else self.key[-24:])
            expected_owner = getattr(self, "assignment_owners", {}).get(
                item["id"], default_owner)
            baseline = {**item, "task": task_id, "status": status,
                        "owner": expected_owner, "checkOwner": True, "node": expected_node}
            self.restart_baselines.append(baseline)

        self.report["secondRestart"] = {"requested": True, "before": before, "completed": False}
        self.journal()
        evidence = KieRestart(self.args.wildfly_home, self.args.kie_controller).restart(
            self.kie, list(dict.fromkeys(item["container"] for item in self.items)))
        after = [self.snapshot(item) for item in self.items]
        assert before == after, \
            "Second KIE restart changed task ownership, node identity, active tasks or process state"
        # The existing rule checks SDK ownership, task ID/status, node and policy again.
        self.action(page, "Verifica persistenza collaudo")
        self.report["secondRestart"].update({
            **evidence, "before": before, "after": after, "completed": True,
            "persistedTaskOwnerNodeAndPolicyChecked": True,
            "sameTasksAsFirstRestart": True,
            "signaledVersions": [item["branch"] for item in self.items if item["branch"] in ("v1", "v2")],
            "resumedTasks": [
                {"item": baseline["id"], "taskId": baseline["task"],
                 "status": baseline["status"], "owner": baseline["owner"],
                 "kieOwner": next(task[2] for task in before[index]["tasks"]
                                  if task[0] == baseline["task"]),
                 "node": baseline["node"],
                 "policy": self.version_policies[baseline["container"]]}
                for index, baseline in enumerate(self.restart_baselines)
                if baseline["status"] == "InProgress"
            ],
        })
        self.journal()

    def manual_commands(self, page, target, others):
        if not getattr(self, "manual_oracle_installed", False):
            self.install_oracle()
        assigned_owner = getattr(self, "assignment_owner", self.key[-24:])
        default_owner = (assigned_owner if target["branch"] in ("v1", "v2")
                         else self.key[-24:])
        expected_owner = getattr(self, "assignment_owners", {}).get(target["id"], default_owner)
        before = [self.snapshot(item) for item in others]
        self.action(page, "Riassegna collaudo")
        self.chart(page, target, "_review")
        assigned = [task for task in self.snapshot(target)["tasks"] if task[1] == "Reserved"]
        assert len(assigned) == 1, "assignTask must leave one active review task"
        assert before == [self.snapshot(item) for item in others], "Assignment changed another instance"
        self.signal_with_lost_response_reload(page, target)
        self.chart(page, target, "_yes")
        # The interrupting signal replaces the review task. Assign its successor
        # too, so the second restart can prove the new owner on a task still active.
        self.action(page, "Riassegna collaudo")
        self.chart(page, target, "_yes")
        successor = [task for task in self.snapshot(target)["tasks"] if task[1] == "Reserved"]
        assert len(successor) == 1 and successor[0][0] != assigned[0][0], \
            "sendSignal must leave one newly assigned successor task"
        if self.args.restart_kie and target["branch"] == "v1":
            task_id, _status, kie_owner = successor[0]
            self.kie.call(
                "PUT", f"/containers/{target['container']}/tasks/{task_id}/states/started", {})
            started = [task for task in self.snapshot(target)["tasks"] if task[0] == task_id]
            assert len(started) == 1 and started[0][1] == "InProgress", \
                "Successor task did not enter InProgress before KIE restart"
            assert started[0][2] == kie_owner, "Starting the successor task changed its KIE owner"
            successor = started
            target["resumeTaskId"] = task_id
            target["resumeKieOwner"] = kie_owner
            self.report["checks"].append({
                "taskStartedBeforeRestart": {"item": target["id"], "taskId": task_id,
                                             "status": "InProgress", "kieOwner": kie_owner}})
        assert before == [self.snapshot(item) for item in others], \
            "Manual commands changed another instance"
        self.report["checks"].append({"manualCommands": [
                                          "assignTask", "sendSignal", "sendSignal(retry)",
                                          "assignTask(successor)",
                                          *(["startTask"] if target.get("resumeTaskId") else [])],
                                      "item": target["id"], "isolatedFrom": [i["id"] for i in others],
                                      "afterKieRestart": bool(self.report.get("restart", {}).get("completed")),
                                      "assignedOwnerInSdk": expected_owner,
                                      "kieOwnerBeforeSignal": assigned[0][2],
                                       "postSignalTaskId": successor[0][0],
                                       "postSignalTaskStatus": successor[0][1],
                                      "postSignalNode": target["expectedNode"],
                                       "activeSuccessorOwnerChecked": True,
                                       "policyCheckedBeforeReadReconciliation": True})
        self.journal()

    @staticmethod
    def assert_completed_snapshot(state, task_id):
        matching = [task for task in state["tasks"] if task[0] == task_id]
        assert state["state"] == 2, "The process is not completed"
        assert len(matching) == 1 and matching[0][1] == "Completed", \
            "The completed task is missing or duplicated"
        assert not state["nodes"], "Completed process still has an active node"
        return matching[0]

    @staticmethod
    def assert_completed_client_state(page):
        state = page.get_by_test_id("workflow-state")
        expect(state).to_be_visible(timeout=30000)
        expect(state).to_have_text("Completato", timeout=30000)
        # Completed actions must no longer be offered from the stale Client snapshot.
        actions_button = page.get_by_role("button", name="Azioni", exact=True)
        if actions_button.count():
            actions_button.click()
            expect(page.locator(".cdk-overlay-container").get_by_role(
                "option", name="Concludi collaudo", exact=True)).to_have_count(0)
            page.keyboard.press("Escape")
        expect(page.get_by_role("button", name="Concludi collaudo", exact=True)).to_have_count(0)

    @staticmethod
    def assert_single_successor_snapshot(state, previous_task_id, expected_node,
                                         expected_task_id=None):
        active = [task for task in state["tasks"]
                  if task[1] in ("Ready", "Reserved", "InProgress", "Suspended")]
        assert state["state"] == 1, "The workflow is not active after the action"
        assert len(active) == 1 and active[0][0] != previous_task_id, \
            "The action must leave exactly one successor task"
        if expected_task_id is not None:
            assert active[0][0] == expected_task_id, \
                "Retry changed the active successor task"
        assert len(state["nodes"]) == 1 and state["nodes"][0][0] == expected_node, \
            "The action must leave only the expected active workflow node"
        return active[0]

    @staticmethod
    def assert_peer_snapshots_unchanged(before, after, stage):
        assert before == after, f"{stage} changed another active workflow"

    def signal_with_lost_response_reload(self, page, item):
        """Drop a successful action response and reopen its persisted fields and successor."""
        before = self.snapshot(item)
        current = [task for task in before["tasks"]
                   if task[1] in ("Ready", "Reserved", "InProgress", "Suspended")]
        expected_review = "_v2_review" if item["branch"] == "v2" else "_review"
        expected_successor = "_v2_yes" if item["branch"] == "v2" else "_yes"
        assert before["state"] == 1 and len(current) == 1, \
            "Exactly one active review task must exist before the signal"
        assert len(before["nodes"]) == 1 and before["nodes"][0][0] == expected_review, \
            "The signal must start from the expected review node"
        task_id = current[0][0]
        recovery_note = f"saved-after-lost-response-{item['branch']}"
        note = page.get_by_label("Nota collaudo", exact=True)
        note.fill(recovery_note)
        dropped = {}

        def drop_response_after_server_transition(route):
            response = route.fetch()
            dropped["status"] = response.status
            dropped["state"] = self.snapshot(item)
            route.abort("failed")

        page.route("**/items/actions**", drop_response_after_server_transition)
        try:
            page.get_by_role("button", name="Azioni", exact=True).click()
            with page.expect_event(
                    "requestfailed",
                    predicate=lambda request: "/items/actions" in request.url
                    and request.method in ("PUT", "POST"), timeout=90000):
                page.locator(".cdk-overlay-container").get_by_text(
                    "Segnale manuale collaudo", exact=True).click()
            assert dropped.get("status") is not None and 200 <= dropped["status"] < 300, \
                "The first non-terminal action did not succeed on the server"
            first_successor = self.assert_single_successor_snapshot(
                dropped["state"], task_id, expected_successor)
            after_lost_response = self.snapshot(item)
            self.assert_single_successor_snapshot(
                after_lost_response, task_id, expected_successor, first_successor[0])
            assert after_lost_response == dropped["state"], \
                "Workflow state changed after the successful action response was dropped"
            item["expectedNote"] = recovery_note

        finally:
            page.unroute("**/items/actions**", drop_response_after_server_transition)

        history_successor = None
        if not getattr(self.args, "restart_kie", False):
            # Keep browser-history coverage in the normal workflow run. The
            # consecutive-restart scenario isolates its own persistence checks.
            item_url = page.url
            page.go_back(wait_until="commit")
            assert page.url != item_url, "Browser Back did not navigate away from the item"
            expect(page.get_by_role("tab", name=self.label, exact=True)).to_be_visible(timeout=60000)
            page.go_forward(wait_until="commit")
            expect(page.get_by_label("Titolo collaudo", exact=True)).to_have_value(item["marker"])
            after_history_restore = self.snapshot(item)
            history_successor = self.assert_single_successor_snapshot(
                after_history_restore, task_id, expected_successor, first_successor[0])
            assert after_history_restore == after_lost_response, \
                "Browser history restoration changed the persisted successor task or active node"
            self.chart(page, item, "_yes")

        # Keep the separate full-reload coverage as well.
        page.reload()
        self.open_item(page, item)
        after_reload = self.snapshot(item)
        successor = self.assert_single_successor_snapshot(
            after_reload, task_id, expected_successor, first_successor[0])
        assert after_reload == after_lost_response, \
            "Reload changed the persisted successor task or active workflow node"
        self.chart(page, item, "_yes")

        check = {
            "midProcessLostResponseReload": {
                "item": item["id"], "instance": item["instance"],
                "previousTaskId": task_id, "successorTaskId": successor[0],
                "firstRequestAccepted": True, "firstResponseDropped": True,
                "reloadedAndReopened": True, "activeTaskCountAfterReload": 1,
                "submittedField": "notaCollaudo", "submittedFieldValue": recovery_note,
                "submittedFieldPersistedAfterReload": True,
                "activeNodeAfterReload": expected_successor,
                "clientChartMatchesKieAfterReload": True}}
        if history_successor is not None:
            check["midProcessLostResponseHistory"] = {
                "item": item["id"], "instance": item["instance"],
                "previousTaskId": task_id, "successorTaskId": history_successor[0],
                "firstRequestAccepted": True, "firstResponseDropped": True,
                "navigatedBackAndForward": True, "activeTaskCountAfterRestore": 1,
                "activeNodeAfterRestore": expected_successor,
                "clientChartMatchesKieAfterRestore": True}
        self.report["checks"].append(check)
        self.journal()
        return successor

    def reject_with_lost_response_retry(self, page, item, peers=()):
        return self.nonterminal_action_with_lost_response_retry(
            page, item, "Rifiuta collaudo", "_no", "rejection", peers)

    def nonterminal_action_with_lost_response_retry(
            self, page, item, action_name, successor_node, branch_name, peers=()):
        """Drop a successful non-terminal action response, then retry in the same Client page."""
        before = self.snapshot(item)
        peers_before = {peer["id"]: self.snapshot(peer) for peer in peers}
        for peer_id, state in peers_before.items():
            active = [task for task in state["tasks"]
                      if task[1] in ("Ready", "Reserved", "InProgress", "Suspended")]
            assert state["state"] == 1 and len(active) == 1 and state["nodes"], \
                f"Control workflow {peer_id} must remain active during the retry"
        current = [task for task in before["tasks"]
                   if task[1] in ("Ready", "Reserved", "InProgress", "Suspended")]
        prefix = "_v2" if item["branch"] == "v2" else ""
        expected_review = self.versioned_node(item, "_review")
        expected_successor = self.versioned_node(item, successor_node)
        assert before["state"] == 1 and len(current) == 1, \
            "Exactly one active review task must exist before the action"
        assert len(before["nodes"]) == 1 and before["nodes"][0][0] == expected_review, \
            "The action must start from the expected review node"
        task_id = current[0][0]
        dropped = {}

        def drop_response_after_server_transition(route):
            response = route.fetch()
            dropped["status"] = response.status
            dropped["state"] = self.snapshot(item)
            dropped["peers"] = {peer["id"]: self.snapshot(peer) for peer in peers}
            self.assert_peer_snapshots_unchanged(
                peers_before, dropped["peers"], "The initial action")
            route.abort("failed")

        page.route("**/items/actions**", drop_response_after_server_transition)
        try:
            page.get_by_role("button", name="Azioni", exact=True).click()
            with page.expect_event(
                    "requestfailed",
                    predicate=lambda request: "/items/actions" in request.url
                    and request.method in ("PUT", "POST"), timeout=90000):
                page.locator(".cdk-overlay-container").get_by_text(
                    action_name, exact=True).click()
            assert dropped.get("status") is not None and 200 <= dropped["status"] < 300, \
                "The first non-terminal action did not succeed on the server"
            first_successor = self.assert_single_successor_snapshot(
                dropped["state"], task_id, expected_successor)
            after_lost_response = self.snapshot(item)
            self.assert_single_successor_snapshot(
                after_lost_response, task_id, expected_successor, first_successor[0])
            assert after_lost_response == dropped["state"], \
                "Workflow state changed after the successful action response was dropped"
            peers_after_first = {peer["id"]: self.snapshot(peer) for peer in peers}
            self.assert_peer_snapshots_unchanged(
                peers_before, peers_after_first, "The first action request")

            # The Client page still offers the action because its response was lost.
            peers_before_retry = {peer["id"]: self.snapshot(peer) for peer in peers}
            self.assert_peer_snapshots_unchanged(
                peers_before, peers_before_retry, "Before the retry request")
            page.get_by_role("button", name="Azioni", exact=True).click()
            with page.expect_response(lambda response: "/items/actions" in response.url
                                      and response.request.method in ("PUT", "POST"),
                                      timeout=90000) as retried:
                page.locator(".cdk-overlay-container").get_by_text(
                    action_name, exact=True).click()
            retry_status = retried.value.status
            page.wait_for_load_state("networkidle")
            after_retry = self.snapshot(item)
            successor = self.assert_single_successor_snapshot(
                after_retry, task_id, expected_successor, first_successor[0])
            assert after_retry == after_lost_response, \
                "Retry created another task or advanced the workflow node"
            peers_after_retry = {peer["id"]: self.snapshot(peer) for peer in peers}
            self.assert_peer_snapshots_unchanged(
                peers_before_retry, peers_after_retry, "The retry request")
        finally:
            page.unroute("**/items/actions**", drop_response_after_server_transition)

        self.report["checks"].append({
            "nonterminalActionLostResponseRetry": {
                "item": item["id"], "instance": item["instance"],
                "action": action_name, "branch": branch_name,
                "previousTaskId": task_id, "successorTaskId": successor[0],
                "firstRequestAccepted": True, "firstResponseDropped": True,
                "retryResponseStatus": retry_status, "activeTaskCountAfterRetry": 1,
                "activeNodeAfterRetry": expected_successor, "retryDidNotAdvanceTwice": True,
                "unrelatedActiveWorkflowsUnchanged": list(peers_before),
                "peerSnapshotsBefore": peers_before,
                "peerSnapshotsAfterFirstRequest": dropped["peers"],
                "peerSnapshotsAfterRetry": peers_after_retry}})
        self.journal()
        return successor

    def complete_with_lost_response_retry(self, page, item):
        """Drop the success response, verify Client recovery, then replay the same request."""
        before = self.snapshot(item)
        if item.get("resumeTaskId") is not None:
            task_id = item["resumeTaskId"]
            current = [task for task in before["tasks"] if task[0] == task_id]
            assert before["state"] == 1 and len(current) == 1 and current[0][1] == "InProgress", \
                "Resumed task must still be InProgress before completion"
        else:
            current = [task for task in before["tasks"]
                       if task[1] in ("Ready", "Reserved", "InProgress", "Suspended")]
            assert before["state"] == 1 and len(current) == 1, \
                "Exactly one active task must exist before completion"
            task_id = current[0][0]

        dropped = {}

        def drop_response_after_server_completion(route):
            request = route.request
            response = route.fetch()
            dropped["status"] = response.status
            dropped["url"] = request.url
            dropped["method"] = request.method
            dropped["headers"] = {
                key: value for key, value in request.all_headers().items()
                if key not in ("host", "content-length", "connection")
            }
            dropped["body"] = request.post_data
            dropped["state"] = self.snapshot(item)
            route.abort("failed")

        page.route("**/items/actions**", drop_response_after_server_completion)
        try:
            page.get_by_role("button", name="Azioni", exact=True).click()
            with page.expect_event(
                    "requestfailed",
                    predicate=lambda request: "/items/actions" in request.url
                    and request.method in ("PUT", "POST"), timeout=90000):
                page.locator(".cdk-overlay-container").get_by_text(
                    "Concludi collaudo", exact=True).click()
            assert dropped.get("status") is not None and 200 <= dropped["status"] < 300, \
                "The first completion request did not succeed on the server"
            self.assert_completed_snapshot(dropped["state"], task_id)
            after_lost_response = self.snapshot(item)
            self.assert_completed_snapshot(after_lost_response, task_id)
            self.assert_completed_client_state(page)

            # Replay the exact submitted action after KIE is complete. The Client has
            # already refreshed and removed the stale action, so this is the server retry.
            retried = page.request.fetch(
                dropped["url"], method=dropped["method"], headers=dropped["headers"],
                data=dropped["body"])
            retry_status = retried.status
            after_retry = self.snapshot(item)
            self.assert_completed_snapshot(after_retry, task_id)
            assert after_retry == after_lost_response, \
                "Retry changed the completed process, tasks, owners or active nodes"
            self.assert_completed_client_state(page)

            # Verify a fresh page load still renders the server's completed state and actions.
            page.reload()
            expect(page.get_by_label("Titolo collaudo", exact=True)).to_have_value(item["marker"])
            self.assert_completed_client_state(page)
        finally:
            page.unroute("**/items/actions**", drop_response_after_server_completion)

        self.report["checks"].append({
            "lostResponseRetry": {
                "item": item["id"], "instance": item["instance"], "taskId": task_id,
                "firstRequestAccepted": True, "firstResponseDropped": True,
                "retryResponseStatus": retry_status, "processStillCompleted": True,
                "taskStateUnchanged": True, "activeNodesAfterRetry": 0,
                "clientRefreshedBeforeRetry": True}})
        self.journal()

    def complete_resumed_process(self, page, item):
        """Complete the resumed InProgress task with one Client action."""
        task_id = item.get("resumeTaskId")
        assert task_id is not None, "No resumed task is recorded for this item"
        before = self.snapshot(item)
        current = [task for task in before["tasks"] if task[0] == task_id]
        assert before["state"] == 1 and len(current) == 1 and current[0][1] == "InProgress", \
            "Resumed task must still be InProgress before completion"
        self.action(page, "Concludi collaudo")
        after = self.snapshot(item)
        remaining = [task for task in after["tasks"] if task[0] == task_id]
        assert (after["state"] == 2 and not after["nodes"] and len(remaining) <= 1 and
                (not remaining or remaining[0][1] == "Completed")), \
            "The resumed process was not completed exactly once"
        self.report["checks"].append({
            "resumedProcessCompleted": {"item": item["id"], "taskId": task_id,
                                        "completionActions": 1, "processState": after["state"]}})
        self.journal()

    def open_item(self, page, item):
        page.goto(self.args.client_url)
        self.select_catalog(page)
        page.get_by_role("link", name=item["marker"], exact=True).click()
        expect(page.get_by_label("Titolo collaudo", exact=True)).to_have_value(item["marker"])
        if "expectedNote" in item:
            expect(page.get_by_label("Nota collaudo", exact=True)).to_have_value(item["expectedNote"])

    def coexist(self, admin, page):
        page.goto(self.args.client_url)
        page.locator("sinergia-widget-login input").first.fill(os.environ["SINERGIA_E2E_FULL_USER"])
        page.locator('sinergia-widget-login input[type=password]').fill(os.environ["SINERGIA_E2E_FULL_PASSWORD"])
        page.locator("sinergia-widget-login button[mat-flat-button]").click()
        expect(page.locator("sinergia-widget-login")).to_have_count(0, timeout=60000)
        old = self.create_item(page, "v1")
        self.chart(page, old, "_review")
        page.goto(self.args.client_url)
        sentinel = self.create_item(page, "sentinel")
        self.publish(admin, second_version(self.key), login=False)
        assert self.versions[0]["container"] != self.container, "V2 reused V1 container"
        self.replace_default()
        # Refresh configuration via a real navigation/login session, not token injection.
        page.reload()
        # Both V1 items remain at review while a new V2 item starts at its distinct review.
        page.goto(self.args.client_url)
        new = self.create_item(page, "v2")
        assert new["instance"] != old["instance"], "New item reused the old instance"
        self.chart(page, new, "_review")
        if self.args.profile_switch and not self.args.restart_kie:
            self.resume_task_as_assignee(page, new, [old, sentinel])
        self.open_item(page, old)
        self.manual_commands(page, old, [new, sentinel])
        self.open_item(page, new)
        if self.args.restart_kie or not self.args.profile_switch:
            self.manual_commands(page, new, [old, sentinel])
        if self.args.restart_kie:
            after_first_restart = self.restart_with_open_instances(page, sentinel)
            self.restart_after_manual_commands(page, after_first_restart)
            for item in (old, new):
                self.open_item(page, item)
                self.chart(page, item, "_yes")
            self.open_item(page, sentinel)
            self.chart(page, sentinel, "_review")
            # Do not let the following action run on the sentinel.
            self.open_item(page, new)
        self.action(page, "Concludi collaudo")
        self.chart(page, new, "_endYes", True)
        self.action(page, "Elimina")
        new["deleted"] = True
        self.open_item(page, old)
        self.chart(page, old, "_yes")
        self.open_item(page, sentinel)
        self.chart(page, sentinel, "_review")
        self.reject_with_lost_response_retry(page, sentinel, [old])
        self.chart(page, sentinel, "_no")
        self.open_item(page, old)
        if old.get("resumeTaskId") is not None:
            self.complete_resumed_process(page, old)
        else:
            self.complete_with_lost_response_retry(page, old)
        self.chart(page, old, "_endYes", True)
        self.action(page, "Elimina")
        old["deleted"] = True
        self.open_item(page, sentinel)
        self.chart(page, sentinel, "_no")
        self.action(page, "Concludi collaudo")
        self.chart(page, sentinel, "_endNo", True)
        self.action(page, "Elimina")
        sentinel["deleted"] = True

        rejection = self.create_item(page, "v2", marker_suffix="v2-rejection")
        self.chart(page, rejection, "_review")
        self.reject_with_lost_response_retry(page, rejection)
        self.chart(page, rejection, "_no")
        self.action(page, "Concludi collaudo")
        self.chart(page, rejection, "_endNo", True)
        self.action(page, "Elimina")
        rejection["deleted"] = True
        self.journal()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--admin-url", default="http://127.0.0.1:5000/admin")
    parser.add_argument("--client-url", default="http://127.0.0.1:5000")
    parser.add_argument("--engine-url", default="http://127.0.0.1:8085")
    parser.add_argument("--kie-url", default="http://127.0.0.1:18180/kie-server/services/rest/server")
    parser.add_argument("--restart-kie", action="store_true",
                        help="Restart only local KIE with V1/V2 open; never restore databases")
    parser.add_argument("--profile-switch", action="store_true",
                        help="Run the multi-profile Client task visibility and action checks without restarting KIE")
    parser.add_argument("--wildfly-home", type=Path, default=Path(__file__).resolve().parents[3] /
                        "sinergia-infra/linux/cache/wildfly-26.1.3.Final")
    parser.add_argument("--kie-controller", default="127.0.0.1:20090")
    args = parser.parse_args()
    for key in ("SINERGIA_E2E_FULL_USER", "SINERGIA_E2E_FULL_PASSWORD",
                "KIE_SERVER_USER", "KIE_SERVER_PASSWORD"):
        if not os.environ.get(key):
            parser.error("Missing environment variable: " + key)
    if args.profile_switch:
        for key in ("SINERGIA_E2E_RESTRICTED_USER", "SINERGIA_E2E_RESTRICTED_PASSWORD"):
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
                if args.profile_switch:
                    scenario.resolve_test_assignee()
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
