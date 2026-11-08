"""A real timer followed by an instance-scoped external signal, with diagram."""
from xml.sax.saxutils import escape

NODES = {
    "_start": ("StartNode", "Inizio"),
    "_timer": ("TimerNode", "Attesa timer"),
    "_signal": ("EventNode", "Attesa segnale"),
    "_end": ("EndNode", "Concluso automaticamente"),
}


def bpmn(key):
    key = escape(key)
    shapes, sequences, edges = [], [], []
    for i, node in enumerate(NODES):
        x = 70 + i * 180
        shapes.append(f'<bpmndi:BPMNShape id="shape{node}" bpmnElement="{node}">'
                      f'<dc:Bounds x="{x}" y="100" width="56" height="56"/></bpmndi:BPMNShape>')
        if i:
            source = list(NODES)[i - 1]
            sequences.append(f'<bpmn2:sequenceFlow id="_f{i}" sourceRef="{source}" targetRef="{node}"/>')
            edges.append(f'<bpmndi:BPMNEdge id="edge{i}" bpmnElement="_f{i}">'
                         f'<di:waypoint x="{x - 124}" y="128"/><di:waypoint x="{x}" y="128"/>'
                         '</bpmndi:BPMNEdge>')
    variables = "".join(f'<bpmn2:property id="{v}" name="{v}" itemSubjectRef="_string"/>'
                        for v in ("sinergiaItemId", "sinergiaTenantId", "sinergiaCollection"))
    return f"""<?xml version="1.0" encoding="UTF-8"?>
<bpmn2:definitions xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL"
 xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI" xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
 xmlns:di="http://www.omg.org/spec/DD/20100524/DI" xmlns:drools="http://www.jboss.org/drools"
 xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" id="_defs" targetNamespace="http://www.omg.org/bpmn20">
 <bpmn2:itemDefinition id="_string" structureRef="String"/>
 <bpmn2:signal id="{key}Signal" name="{key}Signal"/>
 <bpmn2:process id="{key}" name="Collaudo eventi automatici" isExecutable="true" processType="Public"
 drools:packageName="it.csa.sinergia.e2e" drools:version="1.0" drools:adHoc="false">
 {variables}
 <bpmn2:startEvent id="_start" name="Inizio"/>
 <bpmn2:intermediateCatchEvent id="_timer" name="Attesa timer">
  <bpmn2:timerEventDefinition><bpmn2:timeDuration xsi:type="bpmn2:tFormalExpression">PT40S</bpmn2:timeDuration></bpmn2:timerEventDefinition>
 </bpmn2:intermediateCatchEvent>
 <bpmn2:intermediateCatchEvent id="_signal" name="Attesa segnale">
  <bpmn2:signalEventDefinition signalRef="{key}Signal"/>
 </bpmn2:intermediateCatchEvent>
 <bpmn2:endEvent id="_end" name="Concluso automaticamente"/>
 {''.join(sequences)}
 </bpmn2:process>
 <bpmndi:BPMNDiagram><bpmndi:BPMNPlane bpmnElement="{key}">{''.join(shapes + edges)}</bpmndi:BPMNPlane></bpmndi:BPMNDiagram>
</bpmn2:definitions>"""
