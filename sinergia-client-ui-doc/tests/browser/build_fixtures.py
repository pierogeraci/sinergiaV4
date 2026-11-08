"""Create the dedicated lookup-regression entity configurations through the Engine admin API.

Run from the workspace root against a running Engine (default http://localhost:8085):
python sinergia-client-ui/tests/browser/build_fixtures.py
Credentials come only from SINERGIA_E2E_FULL_USER / SINERGIA_E2E_FULL_PASSWORD.
Only entities named e2e* are created; existing business entities are never changed.
The script is idempotent: an already existing e2e entity is reported and left as is.
"""
import json
import os
import sys
import urllib.error
import urllib.request

ENGINE = os.environ.get("SINERGIA_E2E_ENGINE_URL", "http://localhost:8085")
ADMIN_ROLE = "6ac757ef980959629e3597de"       # application role of the FULL (administrator) profile
RESTRICTED_ROLE = "6ac755f8980959629e35943c"  # application role of the RESTRICTED profile
SAFE_PREFIX = "e2e"


def login():
    body = json.dumps({"username": os.environ["SINERGIA_E2E_FULL_USER"],
                       "password": os.environ["SINERGIA_E2E_FULL_PASSWORD"]}).encode()
    request = urllib.request.Request(ENGINE + "/public/local-auth/login", body,
                                     {"Content-Type": "application/json"})
    return json.load(urllib.request.urlopen(request, timeout=60))["accessToken"]


TOKEN = None


def call(method, path, body=None):
    request = urllib.request.Request(
        ENGINE + path, None if body is None else json.dumps(body).encode(),
        {"Content-Type": "application/json", "Authorization": "Bearer " + TOKEN}, method=method)
    try:
        data = urllib.request.urlopen(request, timeout=120).read().decode()
    except urllib.error.HTTPError as error:
        raise RuntimeError(f"{method} {path} -> {error.code} {error.read().decode()[:300]}") from None
    return json.loads(data) if data else None


def component(entity_id, prop):
    return {"id": prop["id"], "entityId": entity_id, "content": False, "properties": True,
            "structuredProperties": False, "name": prop["propertyName"]}


def build_entity(spec):
    name = spec["name"]
    assert name.startswith(SAFE_PREFIX)
    entity = call("POST", "/api/sinergiaentity/", {
        "entityName": name, "custom": True, "labelSingleIT": spec["label"], "labelSingleEN": spec["label"],
        "labelMultiIT": spec["label"], "labelMultiEN": spec["label"], "searchable": True, "creatable": spec["creatable"],
        "templateHtml": "entity", "jsScript": "", "sinergiaEntity": True, "sinergiaNote": False,
        "sinergiaAttachment": False, "sinergiaTag": False, "sinergiaDoc": False, "sinergiaFolder": False,
        "showInClientCatalog": True, "systemEntity": False, "deliveryStatus": 0})
    eid = entity["id"]
    props = {}
    for prop in spec["properties"]:
        body = {"propertyName": prop["name"], "labelIT": prop["label"], "labelEN": prop["label"],
                "placeholderIT": prop["label"], "placeholderEN": prop["label"], "type": prop.get("type", "STRING"),
                "widget": prop.get("widget", "textbox"), "entityId": eid, "multipleLookup": prop.get("multiple", False),
                "createAction": False, "multiple": prop.get("multiple", False), "filters": "", "option": "NONE",
                "validator": "", "listener": "", "searchable": True, "sortable": True, "tableColumn": True,
                "lookupTableColumn": prop.get("lookupColumn", False),
                "entityReferenceList": [{"id": ref, "includeDescendants": False} for ref in prop.get("refs", [])]}
        props[prop["name"]] = call("POST", f"/api/sinergiaentity/{eid}/property", body)
    actions = []
    for action in spec["actions"]:
        actions.append(call("POST", f"/api/sinergiaentity/{eid}/action", {
            "name": action["name"], "labelIT": action["label"], "labelEN": action["label"], "components": [],
            "type": action["type"], "preExecutionScript": "", "postExecutionScript": "", "hidingCondition": "",
            "disabledCondition": "", "confirmationMessage": "Confermi l'eliminazione?" if action["type"] == "Elimina" else "",
            "icon": action["icon"], "iconColor": "#194866"}))
    aces = []
    for index, access in enumerate(spec["access"]):
        readable = [component(eid, props[n]) for n in access["read"]]
        writable = [component(eid, props[n]) for n in access["write"]]
        perm = call("POST", f"/api/sinergiaentity/{eid}/permission", {
            "name": f"{name}_pr{index}", "label": f"{name}_pr{index}", "entityId": eid,
            "readableComponent": readable, "writableComponent": writable,
            # Multiple lookups need explicit add/remove rights, writing alone leaves the input disabled.
            "addableComponent": [c for c in writable if c["name"] in spec.get("multiple", [])],
            "removableComponent": [c for c in writable if c["name"] in spec.get("multiple", [])]})
        job_actions = [{**a, "entityId": eid} for a in actions] if access["actions"] else []
        job = call("POST", f"/api/sinergiajob/{eid}/", {
            "jobName": f"{name}_jb{index}", "label": f"{name}_jb{index}", "permissions": [perm], "actions": job_actions})
        job["entityId"] = eid
        for p in job["permissions"]:
            p["entityId"] = eid
        aces.append({"principalType": "APPLICATION_ROLE", "principalSourceType": "LIST",
                     "principalValueId": access["role"], "principalValueName": access["roleName"], "jobs": [job]})
    policy = call("POST", f"/api/sinergiapolicy/{eid}/policy",
                  {"name": f"{name}_pl", "label": f"{name}_pl", "entityId": eid, "aces": aces})
    pid = policy["id"]
    workflow = call("POST", f"/api/sinergiaworkflow/{eid}/workflow", {
        "name": f"{name}_wf", "label": "ApprovalProcess", "entityId": eid,
        "process": {"jbpmId": "sinergia.ApprovalProcess", "container": "sinergia-workflows_1.0.0", "nodes": [
            {"jbpmId": 1, "labelIT": "", "labelEN": "", "policyId": pid, "type": "StartNode", "uniqueId": "_start"},
            {"jbpmId": 3, "labelIT": "", "labelEN": "", "policyId": pid, "type": "EndNode", "uniqueId": "_end"},
            {"jbpmId": 2, "labelIT": "", "labelEN": "", "policyId": pid, "type": "HumanTaskNode", "uniqueId": "_approve"}]}})

    def cells():
        return [{"componentId": p["id"], "componentName": p["propertyName"], "row": i + 1,
                 "startingCol": 1, "endingCol": 6, "content": False, "property": True, "structProperty": False}
                for i, p in enumerate(props.values())]
    layout = call("POST", f"/api/sinergialayout/{eid}/layout", {"name": f"{name}_ly", "entityId": eid, "accordions": [
        {"name": "Dati", "labelIT": "Dati", "labelEN": "Dati", "row": 0,
         "mobile": cells(), "tablet": cells(), "laptop": cells()}]})
    full = call("GET", f"/api/sinergiaentity/{eid}")
    full["defaultWorkflowId"], full["defaultLayoutId"] = workflow["id"], layout["id"]
    call("PUT", f"/api/sinergiaentity/{eid}", full)
    call("PUT", f"/api/sinergiaentity/{eid}/deliverystatus/1")
    return eid


def grant_multiple_rights(name):
    """Existing multiple sources created without add/remove rights: grant them on the lookup property.

    Every permission update publishes a new entity version with a new id, so the entity is looked up
    again by name after each write.
    """
    for _ in range(10):
        entity_id = {e["entityName"]: e["id"] for e in call("GET", "/api/sinergiaentity/")}[name]
        full = call("GET", f"/api/sinergiaentity/{entity_id}")
        pending = [p for p in full["permissions"]
                   if any(c["name"] == "riferimento" for c in p["writableComponent"]) and not p.get("addableComponent")]
        if not pending:
            return
        perm = pending[0]
        lookup = [c for c in perm["writableComponent"] if c["name"] == "riferimento"]
        perm["addableComponent"], perm["removableComponent"] = lookup, lookup
        call("PUT", f"/api/sinergiaentity/{entity_id}/permission/{perm['id']}", perm)


def dedicated_refs(ids):
    # Dedicated columns come from the target configuration, which the Client uses only when the
    # property references a single entity; with several entities it falls back to a generic one.
    return [ids["e2eTargetDedicated"]]


def restrict_references(name, refs):
    """Align the reference list of an existing source; each update publishes a new entity version."""
    entity_id = {e["entityName"]: e["id"] for e in call("GET", "/api/sinergiaentity/")}[name]
    prop = [p for p in call("GET", f"/api/sinergiaentity/{entity_id}")["properties"]
            if p["propertyName"] == "riferimento"][0]
    wanted = [{"id": ref, "includeDescendants": False} for ref in refs]
    if [r["id"] for r in prop.get("entityReferenceList") or []] != refs:
        prop["entityReferenceList"] = wanted
        call("PUT", f"/api/sinergiaentity/{entity_id}/property/{prop['id']}", prop)


def main():
    global TOKEN
    TOKEN = login()
    existing = {e["entityName"]: e["id"] for e in call("GET", "/api/sinergiaentity/")}
    ids = {}

    def full(read, write=None):
        return {"role": ADMIN_ROLE, "roleName": "administrator", "read": read, "write": write or [],
                "actions": bool(write)}

    def limited(read, write=None):
        return {"role": RESTRICTED_ROLE, "roleName": "backOffice", "read": read, "write": write or [],
                "actions": bool(write)}
    save = {"name": "acSave", "label": "Salva", "type": "Salva", "icon": "check_circle"}
    delete = {"name": "acDelete", "label": "Elimina", "type": "Elimina", "icon": "delete"}
    target_props = [{"name": "titolo", "label": "Titolo"}, {"name": "codice", "label": "Codice"},
                    {"name": "riservato", "label": "Riservato"}]

    def target(name, label, dedicated):
        props = [dict(p, lookupColumn=dedicated and p["name"] != "titolo") for p in target_props]
        return {"name": name, "label": label, "creatable": True, "properties": props, "actions": [save, delete],
                "access": [full(["titolo", "codice", "riservato"], ["titolo", "codice", "riservato"]),
                           limited(["titolo", "codice"])]}
    specs = [target("e2eTargetNone", "E2E destinazione senza colonne", False),
             target("e2eTargetDedicated", "E2E destinazione con colonne", True),
             {"name": "e2eTargetHidden", "label": "E2E destinazione riservata", "creatable": True,
              "properties": [{"name": "titolo", "label": "Titolo"}, {"name": "riservato", "label": "Riservato"}],
              "actions": [save, delete], "access": [full(["titolo", "riservato"], ["titolo", "riservato"])]}]
    for spec in specs:
        if spec["name"] in existing:
            ids[spec["name"]] = existing[spec["name"]]
        else:
            ids[spec["name"]] = build_entity(spec)
        print("target", spec["name"], ids[spec["name"]])
    for suffix, multiple, dedicated in (("SingleNone", False, False), ("MultipleNone", True, False),
                                        ("SingleDedicated", False, True), ("MultipleDedicated", True, True)):
        name = "e2eRef" + suffix
        if name in existing:
            if dedicated:
                restrict_references(name, dedicated_refs(ids))
            if "Multiple" in name:
                grant_multiple_rights(name)
            print("source", name, existing[name], "(already present)")
            continue
        refs = dedicated_refs(ids) if dedicated else [ids["e2eTargetNone"], ids["e2eTargetHidden"]]
        both = ["titolo", "riferimento"]
        print("source", name, build_entity({
            "name": name, "label": f"E2E sorgente {suffix}", "creatable": True,
            "properties": [{"name": "titolo", "label": "Titolo"},
                           {"name": "riferimento", "label": "Riferimento", "type": "WEAKREFERENCE",
                            "widget": "autocomplete", "multiple": multiple, "refs": refs}],
            "actions": [save, delete], "multiple": ["riferimento"] if multiple else [],
            "access": [full(both, both), limited(both, both)]}))
    return 0


if __name__ == "__main__":
    sys.exit(main())
