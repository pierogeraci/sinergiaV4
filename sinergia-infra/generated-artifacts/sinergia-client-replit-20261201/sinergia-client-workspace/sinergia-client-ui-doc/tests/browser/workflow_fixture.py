"""Isolated BPMN fixture: review -> exclusive branch -> human wait -> end."""
from xml.sax.saxutils import escape


NODES = {
    "_start": ("StartNode", "Inizio"),
    "_review": ("HumanTaskNode", "Revisione"),
    "_choice": ("Split", "Esito"),
    "_yes": ("HumanTaskNode", "Conferma approvazione"),
    "_no": ("HumanTaskNode", "Conferma rifiuto"),
    "_endYes": ("EndNode", "Approvato"),
    "_endNo": ("EndNode", "Rifiutato"),
}


def bpmn(key):
    """The action supplies esito as a process variable, not as a task output.

    Mapping an absent task output back to esito would overwrite that value with
    null when the rule calls signal(item) without task-output parameters.
    """
    tasks = []
    for node in ("_review", "_yes", "_no"):
        tasks.append(f"""
    <bpmn2:userTask id="{node}" name="{NODES[node][1]}">
      <bpmn2:ioSpecification>
        <bpmn2:dataInput id="{node}_task" name="TaskName" itemSubjectRef="_string"/>
        <bpmn2:dataInput id="{node}_group" name="GroupId" itemSubjectRef="_string"/>
        <bpmn2:inputSet><bpmn2:dataInputRefs>{node}_task</bpmn2:dataInputRefs><bpmn2:dataInputRefs>{node}_group</bpmn2:dataInputRefs></bpmn2:inputSet>
        <bpmn2:outputSet/>
      </bpmn2:ioSpecification>
      <bpmn2:dataInputAssociation><bpmn2:targetRef>{node}_task</bpmn2:targetRef>
        <bpmn2:assignment><bpmn2:from xsi:type="bpmn2:tFormalExpression">{NODES[node][1]}</bpmn2:from><bpmn2:to xsi:type="bpmn2:tFormalExpression">{node}_task</bpmn2:to></bpmn2:assignment>
      </bpmn2:dataInputAssociation>
      <bpmn2:dataInputAssociation><bpmn2:targetRef>{node}_group</bpmn2:targetRef>
        <bpmn2:assignment><bpmn2:from xsi:type="bpmn2:tFormalExpression">kie-server</bpmn2:from><bpmn2:to xsi:type="bpmn2:tFormalExpression">{node}_group</bpmn2:to></bpmn2:assignment>
      </bpmn2:dataInputAssociation>
    </bpmn2:userTask>""")
    positions = [(60, 180), (170, 157), (380, 180), (500, 50), (500, 290), (750, 73), (750, 313)]
    shapes = []
    for (node, (kind, _)), (x, y) in zip(NODES.items(), positions):
        w, h = (154, 102) if kind == "HumanTaskNode" else (56, 56)
        shapes.append(f'<bpmndi:BPMNShape id="shape{node}" bpmnElement="{node}"><dc:Bounds x="{x}" y="{y}" width="{w}" height="{h}"/></bpmndi:BPMNShape>')
    flows = [("_f1", "_start", "_review", [(116, 208), (170, 208)]),
             ("_f2", "_review", "_choice", [(324, 208), (380, 208)]),
             ("_ok", "_choice", "_yes", [(408, 180), (408, 101), (500, 101)]),
             ("_default", "_choice", "_no", [(408, 236), (408, 341), (500, 341)]),
             ("_f5", "_yes", "_endYes", [(654, 101), (750, 101)]),
             ("_f6", "_no", "_endNo", [(654, 341), (750, 341)])]
    edges, sequences = [], []
    for fid, source, target, points in flows:
        condition = ('<bpmn2:conditionExpression xsi:type="bpmn2:tFormalExpression" language="http://www.java.com/java">return "YES".equals(esito);</bpmn2:conditionExpression>'
                     if fid == "_ok" else "")
        sequences.append(f'<bpmn2:sequenceFlow id="{fid}" sourceRef="{source}" targetRef="{target}">{condition}</bpmn2:sequenceFlow>')
        waypoints = "".join(f'<di:waypoint x="{x}" y="{y}"/>' for x, y in points)
        edges.append(f'<bpmndi:BPMNEdge id="edge{fid}" bpmnElement="{fid}">{waypoints}</bpmndi:BPMNEdge>')
    return f"""<?xml version="1.0" encoding="UTF-8"?>
<bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
 xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI" xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
 xmlns:di="http://www.omg.org/spec/DD/20100524/DI" xmlns:drools="http://www.jboss.org/drools"
 xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" id="_defs" targetNamespace="http://www.omg.org/bpmn20">
 <bpmn2:itemDefinition id="_string" structureRef="String"/>
 <bpmn2:process id="{escape(key)}" name="Collaudo diagramma" isExecutable="true" processType="Public"
  drools:packageName="it.csa.sinergia.e2e" drools:version="1.0" drools:adHoc="false">
  <bpmn2:property id="esito" name="esito" itemSubjectRef="_string"/>
  <bpmn2:startEvent id="_start" name="Inizio"/>
  {''.join(tasks)}
  <bpmn2:exclusiveGateway id="_choice" name="Esito" gatewayDirection="Diverging" default="_default" drools:dg="_default"/>
  <bpmn2:endEvent id="_endYes" name="Approvato"/>
  <bpmn2:endEvent id="_endNo" name="Rifiutato"/>
  {''.join(sequences)}
 </bpmn2:process>
 <bpmndi:BPMNDiagram><bpmndi:BPMNPlane bpmnElement="{escape(key)}">{''.join(shapes + edges)}</bpmndi:BPMNPlane></bpmndi:BPMNDiagram>
</bpmn2:definitions>"""


def signal_rule(name):
    return f"""
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import java.util.List;
import java.util.Map;
public class {name} {{
 public Object run(Map parameters) {{
  SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");
  Item item = (Item) ((List) parameters.get("itemList")).get(0);
  sdk.signal(item);
  return null;
 }}
}}"""
