#!/usr/bin/env python3
"""Prova Fase 0: quali elementi BPMN e work-item handler esegue davvero KIE.

Un KJAR con un processo minimo (start → elemento → end) per ogni caso, senza
deployment descriptor: misura la configurazione di default del KIE Server.
Ogni istanza viene avviata, riletta e, se resta attiva, annullata.
"""
import argparse
import json
from pathlib import Path
import time

from kie_prova import GROUP, Kie, install

HERE = Path(__file__).resolve().parent
NS = ('xmlns:bpmn2="http://www.omg.org/spec/BPMN/20100524/MODEL" '
      'xmlns:drools="http://www.jboss.org/drools" '
      'xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"')
EXPR = 'xsi:type="bpmn2:tFormalExpression"'


def custom_task(name, inputs):
    """Task con drools:taskName: stessa forma che produce l'editor con un .wid."""
    data = "".join(f'<bpmn2:dataInput id="_x_{k}" name="{k}"/>' for k in inputs)
    refs = "".join(f"<bpmn2:dataInputRefs>_x_{k}</bpmn2:dataInputRefs>" for k in inputs)
    assoc = "".join(
        f'<bpmn2:dataInputAssociation><bpmn2:targetRef>_x_{k}</bpmn2:targetRef><bpmn2:assignment>'
        f'<bpmn2:from {EXPR}>{v}</bpmn2:from><bpmn2:to {EXPR}>_x_{k}</bpmn2:to>'
        f'</bpmn2:assignment></bpmn2:dataInputAssociation>' for k, v in inputs.items())
    return (f'<bpmn2:task id="_x" drools:taskName="{name}" name="{name}">'
            '<bpmn2:incoming>_a</bpmn2:incoming><bpmn2:outgoing>_b</bpmn2:outgoing>'
            f'<bpmn2:ioSpecification>{data}<bpmn2:inputSet>{refs}</bpmn2:inputSet>'
            f'<bpmn2:outputSet/></bpmn2:ioSpecification>{assoc}</bpmn2:task>')


def linear(pid, middle, header="", variables=""):
    return f"""<?xml version="1.0" encoding="UTF-8"?>
<bpmn2:definitions {NS} id="_d" targetNamespace="http://www.omg.org/bpmn20">
{header}
<bpmn2:process id="{pid}" drools:packageName="it.csa.sinergia.prova" drools:version="1.0" name="{pid}" isExecutable="true" processType="Public">
{variables}
<bpmn2:startEvent id="_s"><bpmn2:outgoing>_a</bpmn2:outgoing></bpmn2:startEvent>
{middle}
<bpmn2:endEvent id="_e"><bpmn2:incoming>_b</bpmn2:incoming></bpmn2:endEvent>
<bpmn2:sequenceFlow id="_a" sourceRef="_s" targetRef="_x"/>
<bpmn2:sequenceFlow id="_b" sourceRef="_x" targetRef="_e"/>
</bpmn2:process>
</bpmn2:definitions>
"""


MSG = ('<bpmn2:itemDefinition id="_mItem" structureRef="String"/>'
       '<bpmn2:message id="_m" itemRef="_mItem" name="Messaggio"/>')
IO = '<bpmn2:incoming>_a</bpmn2:incoming><bpmn2:outgoing>_b</bpmn2:outgoing>'
CASES = {
    "wl.Log": ("Task personalizzato Log", linear("wl.Log", custom_task("Log", {"Message": "prova"}))),
    "wl.Rest": ("Task personalizzato Rest", linear("wl.Rest", custom_task("Rest", {
        "Url": "http://127.0.0.1:18180/kie-server/services/rest/server", "Method": "GET"}))),
    "wl.Email": ("Task personalizzato Email", linear("wl.Email", custom_task("Email", {
        "To": "prova@example.invalid", "From": "kie@example.invalid", "Subject": "x", "Body": "x"}))),
    "wl.WebService": ("Task personalizzato WebService", linear("wl.WebService", custom_task("WebService", {
        "Url": "http://127.0.0.1:1/ws?wsdl", "Namespace": "urn:x", "Interface": "X", "Operation": "y"}))),
    "wl.ServiceTask": ("Service Task Java", linear(
        "wl.ServiceTask",
        f'<bpmn2:serviceTask id="_x" name="Servizio" implementation="Java" operationRef="_op">{IO}</bpmn2:serviceTask>',
        header='<bpmn2:itemDefinition id="_inItem" structureRef="java.lang.Object"/>'
               '<bpmn2:message id="_in" itemRef="_inItem" name="ingresso"/>'
               '<bpmn2:interface id="_if" name="java.util.ArrayList" implementationRef="java.util.ArrayList">'
               '<bpmn2:operation id="_op" name="isEmpty" implementationRef="isEmpty">'
               '<bpmn2:inMessageRef>_in</bpmn2:inMessageRef></bpmn2:operation></bpmn2:interface>')),
    "wl.SendTask": ("Send Task (messaggio)", linear(
        "wl.SendTask", f'<bpmn2:sendTask id="_x" name="Invia" messageRef="_m">{IO}</bpmn2:sendTask>',
        header=MSG)),
    "wl.MessageThrow": ("Evento intermedio di invio messaggio", linear(
        "wl.MessageThrow",
        '<bpmn2:intermediateThrowEvent id="_x" name="Invia"><bpmn2:incoming>_a</bpmn2:incoming>'
        '<bpmn2:outgoing>_b</bpmn2:outgoing><bpmn2:messageEventDefinition messageRef="_m"/>'
        '</bpmn2:intermediateThrowEvent>', header=MSG)),
    "wl.ReceiveTask": ("Receive Task", linear(
        "wl.ReceiveTask", f'<bpmn2:receiveTask id="_x" name="Ricevi" messageRef="_m">{IO}</bpmn2:receiveTask>',
        header=MSG)),
    "wl.SignalThrow": ("Evento intermedio di invio segnale", linear(
        "wl.SignalThrow",
        '<bpmn2:intermediateThrowEvent id="_x" name="Segnala"><bpmn2:incoming>_a</bpmn2:incoming>'
        '<bpmn2:outgoing>_b</bpmn2:outgoing><bpmn2:signalEventDefinition signalRef="Avviso"/>'
        '</bpmn2:intermediateThrowEvent>', header='<bpmn2:signal id="Avviso" name="Avviso"/>')),
    "wl.BusinessRule": ("Business Rule Task (DRL)", linear(
        "wl.BusinessRule",
        f'<bpmn2:businessRuleTask id="_x" name="Regole" drools:ruleFlowGroup="gruppo" '
        f'implementation="http://www.jboss.org/drools/rule">{IO}</bpmn2:businessRuleTask>')),
    "wl.CallActivity": ("Call Activity (sottoprocesso riusabile)", linear(
        "wl.CallActivity",
        f'<bpmn2:callActivity id="_x" name="Chiama" calledElement="wl.SignalThrow" '
        f'drools:independent="false" drools:waitForCompletion="true">{IO}</bpmn2:callActivity>')),
    "wl.Parallel": ("Gateway parallelo", f"""<?xml version="1.0" encoding="UTF-8"?>
<bpmn2:definitions {NS} id="_d" targetNamespace="http://www.omg.org/bpmn20">
<bpmn2:process id="wl.Parallel" drools:packageName="it.csa.sinergia.prova" name="wl.Parallel" isExecutable="true">
<bpmn2:startEvent id="_s"/>
<bpmn2:parallelGateway id="_g1" gatewayDirection="Diverging"/>
<bpmn2:scriptTask id="_t1" scriptFormat="http://www.java.com/java"><bpmn2:script>System.out.println("ramo 1");</bpmn2:script></bpmn2:scriptTask>
<bpmn2:scriptTask id="_t2" scriptFormat="http://www.java.com/java"><bpmn2:script>System.out.println("ramo 2");</bpmn2:script></bpmn2:scriptTask>
<bpmn2:parallelGateway id="_g2" gatewayDirection="Converging"/>
<bpmn2:endEvent id="_e"/>
<bpmn2:sequenceFlow id="_1" sourceRef="_s" targetRef="_g1"/>
<bpmn2:sequenceFlow id="_2" sourceRef="_g1" targetRef="_t1"/>
<bpmn2:sequenceFlow id="_3" sourceRef="_g1" targetRef="_t2"/>
<bpmn2:sequenceFlow id="_4" sourceRef="_t1" targetRef="_g2"/>
<bpmn2:sequenceFlow id="_5" sourceRef="_t2" targetRef="_g2"/>
<bpmn2:sequenceFlow id="_6" sourceRef="_g2" targetRef="_e"/>
</bpmn2:process>
</bpmn2:definitions>
"""),
    "wl.MultiInstance": ("Sottoprocesso multi-istanza", f"""<?xml version="1.0" encoding="UTF-8"?>
<bpmn2:definitions {NS} id="_d" targetNamespace="http://www.omg.org/bpmn20">
<bpmn2:itemDefinition id="_listaItem" structureRef="java.util.List"/>
<bpmn2:itemDefinition id="_elemItem" structureRef="String"/>
<bpmn2:process id="wl.MultiInstance" drools:packageName="it.csa.sinergia.prova" name="wl.MultiInstance" isExecutable="true">
<bpmn2:property id="lista" itemSubjectRef="_listaItem"/>
<bpmn2:startEvent id="_s"><bpmn2:outgoing>_a</bpmn2:outgoing></bpmn2:startEvent>
<bpmn2:subProcess id="_x" name="Per ogni elemento">
<bpmn2:incoming>_a</bpmn2:incoming><bpmn2:outgoing>_b</bpmn2:outgoing>
<bpmn2:ioSpecification><bpmn2:dataInput id="_x_in" itemSubjectRef="_listaItem" name="IN_COLLECTION"/>
<bpmn2:inputSet><bpmn2:dataInputRefs>_x_in</bpmn2:dataInputRefs></bpmn2:inputSet><bpmn2:outputSet/></bpmn2:ioSpecification>
<bpmn2:dataInputAssociation><bpmn2:sourceRef>lista</bpmn2:sourceRef><bpmn2:targetRef>_x_in</bpmn2:targetRef></bpmn2:dataInputAssociation>
<bpmn2:multiInstanceLoopCharacteristics>
<bpmn2:loopDataInputRef>_x_in</bpmn2:loopDataInputRef>
<bpmn2:inputDataItem id="elemento" itemSubjectRef="_elemItem" name="elemento"/>
</bpmn2:multiInstanceLoopCharacteristics>
<bpmn2:startEvent id="_ss"><bpmn2:outgoing>_c</bpmn2:outgoing></bpmn2:startEvent>
<bpmn2:scriptTask id="_st" scriptFormat="http://www.java.com/java"><bpmn2:incoming>_c</bpmn2:incoming><bpmn2:outgoing>_d</bpmn2:outgoing><bpmn2:script>System.out.println("elemento " + elemento);</bpmn2:script></bpmn2:scriptTask>
<bpmn2:endEvent id="_se"><bpmn2:incoming>_d</bpmn2:incoming></bpmn2:endEvent>
<bpmn2:sequenceFlow id="_c" sourceRef="_ss" targetRef="_st"/>
<bpmn2:sequenceFlow id="_d" sourceRef="_st" targetRef="_se"/>
</bpmn2:subProcess>
<bpmn2:endEvent id="_e"><bpmn2:incoming>_b</bpmn2:incoming></bpmn2:endEvent>
<bpmn2:sequenceFlow id="_a" sourceRef="_s" targetRef="_x"/>
<bpmn2:sequenceFlow id="_b" sourceRef="_x" targetRef="_e"/>
</bpmn2:process>
</bpmn2:definitions>
"""),
}
HANDLERS = {
    "Log": "new org.jbpm.process.instance.impl.demo.SystemOutWorkItemHandler()",
    "Rest": "new org.jbpm.process.workitem.rest.RESTWorkItemHandler(classLoader)",
    "Service Task": "new org.jbpm.process.workitem.bpmn2.ServiceTaskHandler(ksession, classLoader)",
}
DESCRIPTOR = (
    '<deployment-descriptor xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" '
    'xsi:schemaLocation="http://www.jboss.org/jbpm deployment-descriptor.xsd">'
    '<runtime-strategy>SINGLETON</runtime-strategy><work-item-handlers>'
    + "".join(f'<work-item-handler><resolver>mvel</resolver><identifier>{v}</identifier>'
              f'<parameters/><name>{k}</name></work-item-handler>' for k, v in HANDLERS.items())
    + '</work-item-handlers></deployment-descriptor>\n')
START_VARS = {"wl.MultiInstance": {"lista": {"java.util.ArrayList": ["a", "b", "c"]}}}


def build(cases, artifact, version, descriptor=False):
    import io
    import zipfile
    from kie_prova import FIXED
    pom = (f'<?xml version="1.0" encoding="UTF-8"?>\n<project xmlns="http://maven.apache.org/POM/4.0.0">'
           f'<modelVersion>4.0.0</modelVersion><groupId>{GROUP}</groupId><artifactId>{artifact}</artifactId>'
           f'<version>{version}</version><packaging>kjar</packaging></project>\n')
    entries = {"META-INF/kmodule.xml": '<kmodule xmlns="http://www.drools.org/xsd/kmodule"/>\n',
               f"META-INF/maven/{GROUP}/{artifact}/pom.xml": pom,
               f"META-INF/maven/{GROUP}/{artifact}/pom.properties":
                   f"groupId={GROUP}\nartifactId={artifact}\nversion={version}\n"}
    if descriptor:
        entries["META-INF/kie-deployment-descriptor.xml"] = DESCRIPTOR
    for pid, (_, xml) in cases.items():
        entries[f"it/csa/sinergia/prova/{pid.split('.')[-1]}.bpmn2"] = xml
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w", zipfile.ZIP_DEFLATED) as jar:
        for name in sorted(entries):
            jar.writestr(zipfile.ZipInfo(name, FIXED), entries[name])
    return buffer.getvalue(), pom


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--version", default="1.0.0")
    parser.add_argument("--repo", type=Path, default=Path.home() / ".m2/repository")
    parser.add_argument("--kie", default="http://127.0.0.1:18180/kie-server/services/rest/server")
    parser.add_argument("--descriptor", action="store_true",
                        help="registra Log, Rest e Service Task nel KJAR e prova solo quei casi")
    args = parser.parse_args()
    cases = CASES
    artifact = "prova-editor-whitelist"
    if args.descriptor:
        artifact += "-handler"
        cases = {k: CASES[k] for k in ("wl.Log", "wl.Rest", "wl.ServiceTask")}
    jar, pom = build(cases, artifact, args.version, args.descriptor)
    install(args.repo, artifact, args.version, jar, pom)
    kie = Kie(args.kie)
    cid = f"{artifact}_{args.version}"
    status, body = kie.call("PUT", f"/containers/{cid}", {
        "container-id": cid,
        "release-id": {"group-id": GROUP, "artifact-id": artifact, "version": args.version}})
    report = {"deploy": body.get("type") if isinstance(body, dict) else status,
              "deployMessage": (body.get("msg") if isinstance(body, dict) else str(body))[:1500],
              "cases": {}}
    try:
        if report["deploy"] == "SUCCESS":
            for pid, (label, _) in cases.items():
                status, piid = kie.call("POST", f"/containers/{cid}/processes/{pid}/instances",
                                        START_VARS.get(pid, {}))
                entry = {"element": label, "startHttp": status}
                if isinstance(piid, int):
                    time.sleep(1)
                    _, inst = kie.call("GET", f"/queries/processes/instances/{piid}")
                    entry["state"] = {1: "ATTIVA", 2: "COMPLETATA", 3: "ANNULLATA"}.get(
                        inst.get("process-instance-state"), inst.get("process-instance-state"))
                    if entry["state"] == "ATTIVA":
                        _, nodes = kie.call("GET", f"/containers/{cid}/processes/instances/{piid}/nodes/instances?activeOnly=true")
                        entry["waitingOn"] = [n.get("node-name") for n in nodes.get("node-instance", [])]
                        kie.call("DELETE", f"/containers/{cid}/processes/instances/{piid}")
                else:
                    entry["error"] = str(piid)[:400]
                report["cases"][pid] = entry
    finally:
        kie.call("DELETE", f"/containers/{cid}")
        report["disposed"] = cid not in kie.containers()
    out = HERE / "out" / "kie"
    out.mkdir(parents=True, exist_ok=True)
    (out / (artifact.replace("prova-editor-", "") + ".json")).write_text(json.dumps(report, indent=2, ensure_ascii=False))
    print(json.dumps(report, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
