#!/usr/bin/env python3
"""Prova Fase 0: KJAR minimo da un BPMN, deploy su KIE Server, esecuzione reale.

Il KJAR non contiene classi precompilate né kbase.cache: KIE Server compila il
BPMN al deploy. Credenziali KIE solo da env (KIE_SERVER_USER/PASSWORD), mai
stampate. Container di prova con prefisso `prova-editor-`, rimossi a fine prova
salvo --keep.
"""
import argparse
import base64
import hashlib
import io
import json
from pathlib import Path
import os
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
import zipfile

HERE = Path(__file__).resolve().parent
GROUP = "it.csa.sinergia.prova"
BPMN = "{http://www.omg.org/spec/BPMN/20100524/MODEL}"
DROOLS = "{http://www.jboss.org/drools}"
FIXED = (1980, 1, 1, 0, 0, 0)


def process_info(bpmn_text):
    root = ET.fromstring(bpmn_text.encode("utf-8"))
    processes = root.findall(f"{BPMN}process")
    if len(processes) != 1:
        raise ValueError("Atteso un solo processo")
    proc = processes[0]
    return proc.get("id"), proc.get(f"{DROOLS}packageName")


def build_kjar(bpmn_text, svg_text, artifact, version):
    pid, package = process_info(bpmn_text)
    pom = f"""<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>{GROUP}</groupId>
  <artifactId>{artifact}</artifactId>
  <version>{version}</version>
  <packaging>kjar</packaging>
</project>
"""
    folder = package.replace(".", "/") + "/"
    entries = {
        "META-INF/kmodule.xml": '<?xml version="1.0" encoding="UTF-8"?>\n'
                                '<kmodule xmlns="http://www.drools.org/xsd/kmodule"/>\n',
        f"META-INF/maven/{GROUP}/{artifact}/pom.xml": pom,
        f"META-INF/maven/{GROUP}/{artifact}/pom.properties":
            f"groupId={GROUP}\nartifactId={artifact}\nversion={version}\n",
        folder + pid.split(".")[-1] + ".bpmn2": bpmn_text,
    }
    if svg_text:
        entries[folder + pid + "-svg.svg"] = svg_text
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w", zipfile.ZIP_DEFLATED) as jar:
        for name in sorted(entries):
            info = zipfile.ZipInfo(name, FIXED)
            info.compress_type = zipfile.ZIP_DEFLATED
            jar.writestr(info, entries[name])
    return buffer.getvalue(), pom, pid


def install(repo, artifact, version, jar, pom):
    target = repo / GROUP.replace(".", "/") / artifact / version
    target.mkdir(parents=True, exist_ok=True)
    for suffix, data in (("jar", jar), ("pom", pom.encode())):
        final = target / f"{artifact}-{version}.{suffix}"
        if final.exists() and final.read_bytes() != data:
            raise RuntimeError(f"Artefatto diverso già presente: {final}")
        temp = final.with_suffix(final.suffix + ".tmp")
        temp.write_bytes(data)
        temp.replace(final)
    return target


class Kie:
    def __init__(self, base):
        self.base = base.rstrip("/")
        token = f"{os.environ['KIE_SERVER_USER']}:{os.environ['KIE_SERVER_PASSWORD']}"
        self.auth = "Basic " + base64.b64encode(token.encode()).decode()

    def call(self, method, path, body=None, timeout=180, accept="application/json"):
        data = None if body is None else json.dumps(body).encode()
        request = urllib.request.Request(self.base + path, data=data, method=method, headers={
            "Authorization": self.auth, "Accept": accept,
            "Content-Type": "application/json"})
        try:
            with urllib.request.urlopen(request, timeout=timeout) as response:
                raw = response.read().decode()
                try:
                    return response.status, json.loads(raw)
                except ValueError:
                    return response.status, raw
        except urllib.error.HTTPError as error:
            raw = error.read().decode(errors="replace")
            try:
                return error.code, json.loads(raw)
            except ValueError:
                return error.code, raw[:800]

    def containers(self):
        _, body = self.call("GET", "/containers")
        if body.get("type") != "SUCCESS":
            raise RuntimeError("Catalogo container non disponibile")
        return {c["container-id"]: c for c in body["result"]["kie-containers"].get("kie-container", [])}


def wait_state(kie, piid, wanted, seconds=20):
    deadline = time.monotonic() + seconds
    while True:
        _, inst = kie.call("GET", f"/queries/processes/instances/{piid}")
        if inst.get("process-instance-state") == wanted or time.monotonic() > deadline:
            return inst.get("process-instance-state")
        time.sleep(1)


def complete_task(kie, cid, piid, output):
    _, tasks = kie.call("GET", f"/queries/tasks/instances/process/{piid}?page=0&pageSize=10")
    summaries = tasks.get("task-summary", [])
    if len(summaries) != 1:
        raise RuntimeError(f"Task attesi 1, trovati {len(summaries)}")
    tid = summaries[0]["task-id"]
    status, _ = kie.call("PUT", f"/containers/{cid}/tasks/{tid}/states/started")
    if status >= 300:
        raise RuntimeError(f"Avvio task fallito: HTTP {status}")
    status, _ = kie.call("PUT", f"/containers/{cid}/tasks/{tid}/states/completed", output)
    if status >= 300:
        raise RuntimeError(f"Completamento task fallito: HTTP {status}")
    return summaries[0]["task-name"]


def scenario_prova_completa(kie, cid, pid):
    """Percorso OK (sottoprocesso + timer) e percorso alternativo (segnale + terminate)."""
    results = {}
    user = os.environ["KIE_SERVER_USER"]
    for label, decision in (("percorsoOk", "OK"), ("percorsoSegnaleErrore", "NO")):
        status, piid = kie.call("POST", f"/containers/{cid}/processes/{pid}/instances",
                                {"responsabile": user, "itemId": "prova-" + label})
        if status >= 300 or not isinstance(piid, int):
            raise RuntimeError(f"Avvio istanza fallito: HTTP {status} {str(piid)[:300]}")
        task = complete_task(kie, cid, piid, {"decisione": decision})
        if decision == "NO":
            time.sleep(1)
            status, _ = kie.call("POST", f"/containers/{cid}/processes/instances/{piid}/signal/Riapri", "x")
            if status >= 300:
                raise RuntimeError(f"Segnale fallito: HTTP {status}")
        state = wait_state(kie, piid, 2)
        _, variables = kie.call("GET", f"/queries/processes/instances/{piid}/variables/instances")
        esito = [v["value"] for v in variables.get("variable-instance", []) if v["name"] == "esito"]
        results[label] = {"processInstanceId": piid, "task": task, "finalState": state,
                          "esitoStorico": esito}
    return results


def scenario_semplice(kie, cid, pid):
    status, piid = kie.call("POST", f"/containers/{cid}/processes/{pid}/instances", {})
    if status >= 300 or not isinstance(piid, int):
        raise RuntimeError(f"Avvio istanza fallito: HTTP {status} {str(piid)[:300]}")
    statuses = "".join(f"&status={s}" for s in ("Created", "Ready", "Reserved", "InProgress"))
    _, tasks = kie.call("GET", f"/queries/tasks/instances/process/{piid}?page=0&pageSize=10{statuses}")
    names = [t["task-name"] for t in tasks.get("task-summary", [])]
    kie.call("DELETE", f"/containers/{cid}/processes/instances/{piid}")
    return {"processInstanceId": piid, "tasks": names, "abortedAfterCheck": True}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("bpmn", type=Path)
    parser.add_argument("--svg", type=Path)
    parser.add_argument("--label", required=True, help="suffisso artifact/container")
    parser.add_argument("--version", default="1.0.0")
    parser.add_argument("--repo", type=Path, default=Path.home() / ".m2/repository")
    parser.add_argument("--kie", default="http://127.0.0.1:18180/kie-server/services/rest/server")
    parser.add_argument("--keep", action="store_true")
    args = parser.parse_args()
    bpmn = args.bpmn.read_text(encoding="utf-8")
    svg = args.svg.read_text(encoding="utf-8") if args.svg else None
    artifact = "prova-editor-" + args.label
    jar, pom, pid = build_kjar(bpmn, svg, artifact, args.version)
    jar_again, _, _ = build_kjar(bpmn, svg, artifact, args.version)
    report = {"label": args.label, "processId": pid, "kjarBytes": len(jar),
              "kjarSha256": hashlib.sha256(jar).hexdigest(),
              "kjarDeterministic": jar == jar_again}
    install(args.repo, artifact, args.version, jar, pom)
    kie = Kie(args.kie)
    cid = f"{artifact}_{args.version}"
    if cid in kie.containers():
        kie.call("DELETE", f"/containers/{cid}")
    started = time.monotonic()
    status, body = kie.call("PUT", f"/containers/{cid}", {
        "container-id": cid,
        "release-id": {"group-id": GROUP, "artifact-id": artifact, "version": args.version}})
    report["deploySeconds"] = round(time.monotonic() - started, 1)
    report["deployHttp"] = status
    report["deployType"] = body.get("type") if isinstance(body, dict) else None
    report["deployMessage"] = (body.get("msg") if isinstance(body, dict) else str(body))[:1500]
    container = kie.containers().get(cid)
    report["containerStatus"] = container and container["status"]
    try:
        if report["containerStatus"] == "STARTED":
            _, definitions = kie.call("GET", f"/queries/containers/{cid}/processes/definitions?pageSize=50")
            report["processes"] = [d["process-id"] for d in definitions.get("processes", [])]
            _, nodes = kie.call("GET", f"/containers/{cid}/processes/definitions/{pid}")
            report["nodes"] = sorted(f"{n.get('type')}:{n.get('name')}:{n.get('unique-id')}"
                                     for n in nodes.get("nodes", []))
            status, image = kie.call("GET", f"/containers/{cid}/images/processes/{pid}",
                                     accept="application/svg+xml")
            report["imageHttp"] = status
            report["imageIsSvg"] = isinstance(image, str) and "<svg" in image[:2000]
            if pid == "sinergia.ProvaCompleta":
                report["execution"] = scenario_prova_completa(kie, cid, pid)
            else:
                report["execution"] = scenario_semplice(kie, cid, pid)
    finally:
        if not args.keep:
            kie.call("DELETE", f"/containers/{cid}")
            report["disposed"] = cid not in kie.containers()
    out = HERE / "out" / "kie"
    out.mkdir(parents=True, exist_ok=True)
    (out / f"{args.label}.json").write_text(json.dumps(report, indent=2, ensure_ascii=False))
    print(json.dumps(report, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
