#!/usr/bin/env python3
"""Confronto semantico fra un BPMN di partenza e quello riscritto dall'editor.

Ignora id generati per itemDefinition/ioSpecification, ordine degli elementi e
metadati grafici; confronta ciò che KIE esegue: processo, variabili, nodi,
flussi, condizioni, script, timer, segnali, assegnazioni e mapping dati.
"""
import json
import sys
import xml.etree.ElementTree as ET

B = "{http://www.omg.org/spec/BPMN/20100524/MODEL}"
D = "{http://www.jboss.org/drools}"
XSI = "{http://www.w3.org/2001/XMLSchema-instance}"
NODES = {"startEvent", "endEvent", "userTask", "scriptTask", "task", "serviceTask",
         "businessRuleTask", "exclusiveGateway", "parallelGateway", "inclusiveGateway",
         "eventBasedGateway", "subProcess", "callActivity", "boundaryEvent",
         "intermediateCatchEvent", "intermediateThrowEvent", "adHocSubProcess"}
TASK_META = {"TaskName", "Skippable", "Priority", "Comment", "Description", "CreatedBy",
             "GroupId", "Content", "NotStartedReassign", "NotCompletedReassign",
             "NotStartedNotify", "NotCompletedNotify"}


def text(el):
    return (el.text or "").strip() if el is not None else ""


def local(tag):
    return tag.split("}")[-1]


def events(node):
    out = []
    for child in node:
        name = local(child.tag)
        if name.endswith("EventDefinition"):
            detail = {k: v for k, v in child.attrib.items()}
            for sub in child:
                detail[local(sub.tag)] = text(sub)
            out.append([name, detail])
    return out


def io_model(node):
    """Mapping dati per nome di parametro (gli id interni sono generati)."""
    names = {}
    for item in node.iter():
        if local(item.tag) in ("dataInput", "dataOutput"):
            names[item.get("id")] = item.get("name")
    inputs, outputs, constants = {}, {}, {}
    for assoc in node.findall(f"{B}dataInputAssociation"):
        target = names.get(text(assoc.find(f"{B}targetRef")))
        source = text(assoc.find(f"{B}sourceRef"))
        if source:
            inputs[target] = source
        for assign in assoc.findall(f"{B}assignment"):
            value = text(assign.find(f"{B}from"))
            if value:
                constants[target] = value
    for assoc in node.findall(f"{B}dataOutputAssociation"):
        source = names.get(text(assoc.find(f"{B}sourceRef")))
        outputs[source] = text(assoc.find(f"{B}targetRef"))
    declared = sorted(n for n in names.values() if n and n not in TASK_META)
    return {"declared": declared, "inputs": inputs, "outputs": outputs, "constants": constants}


def model(path):
    root = ET.parse(path).getroot()
    proc = root.find(f"{B}process")
    result = {
        "process": {k: proc.get(k) for k in ("id", "name", "isExecutable", "processType")},
        "drools": {local(k): v for k, v in proc.attrib.items() if k.startswith(D)},
        "variables": sorted((p.get("id"), p.get("name")) for p in proc.findall(f"{B}property")),
        "signals": sorted((s.get("id"), s.get("name")) for s in root.findall(f"{B}signal")),
        "errors": sorted((e.get("id"), e.get("errorCode")) for e in root.findall(f"{B}error")),
        "nodes": {}, "flows": {},
    }
    item_types = {i.get("id"): i.get("structureRef") for i in root.findall(f"{B}itemDefinition")}
    result["variableTypes"] = sorted((p.get("id"), item_types.get(p.get("itemSubjectRef")))
                                     for p in proc.findall(f"{B}property"))

    def walk(container, parent):
        for el in container:
            name = local(el.tag)
            if name in NODES:
                node = {"type": name, "name": el.get("name"), "parent": parent,
                        "events": events(el)}
                for key in ("attachedToRef", "cancelActivity", "scriptFormat", "default",
                            "gatewayDirection", "calledElement"):
                    if el.get(key) is not None:
                        node[key] = el.get(key)
                for key, value in el.attrib.items():
                    if key.startswith(D):
                        node["drools:" + local(key)] = value
                script = el.find(f"{B}script")
                if script is not None:
                    node["script"] = text(script)
                owners = [text(o.find(f".//{B}formalExpression")) for o in el.findall(f"{B}potentialOwner")]
                if owners:
                    node["potentialOwners"] = owners
                if name in ("userTask", "task", "serviceTask", "callActivity", "businessRuleTask"):
                    node["io"] = io_model(el)
                result["nodes"][el.get("id")] = node
                if name in ("subProcess", "adHocSubProcess"):
                    walk(el, el.get("id"))
            elif name == "sequenceFlow":
                cond = el.find(f"{B}conditionExpression")
                result["flows"][el.get("id")] = {
                    "source": el.get("sourceRef"), "target": el.get("targetRef"),
                    "name": el.get("name"), "parent": parent,
                    "condition": [cond.get("language"), text(cond)] if cond is not None else None}
    walk(proc, None)
    return result


def diff(a, b, path=""):
    out = []
    if isinstance(a, dict) and isinstance(b, dict):
        for key in sorted(set(a) | set(b), key=str):
            if key not in a:
                out.append(f"+ {path}/{key} = {json.dumps(b[key], ensure_ascii=False)}")
            elif key not in b:
                out.append(f"- {path}/{key} = {json.dumps(a[key], ensure_ascii=False)}")
            else:
                out.extend(diff(a[key], b[key], f"{path}/{key}"))
    elif a != b:
        out.append(f"~ {path}: {json.dumps(a, ensure_ascii=False)} -> {json.dumps(b, ensure_ascii=False)}")
    return out


if __name__ == "__main__":
    differences = diff(model(sys.argv[1]), model(sys.argv[2]))
    print("\n".join(differences) if differences else "Nessuna differenza semantica")
