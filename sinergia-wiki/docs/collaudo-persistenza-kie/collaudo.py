#!/usr/bin/env python3
"""Collaudo della persistenza KIE attraverso un riavvio dell'infrastruttura.

  prepara   deploy di un KJAR di collaudo; avvia un'istanza con un task aperto e
            una con un timer che scade dopo il riavvio; salva lo stato.
  verifica  dopo il riavvio: istanza e task presenti con gli stessi id, task
            completabile, timer scattato, nuova istanza con id maggiore.
  pulisci   rimuove container e artefatti Maven di collaudo.

Credenziali solo da env (KIE_SERVER_USER/PASSWORD), mai stampate.
Documentazione: sinergia-wiki/persistenza-kie.md
"""
import argparse
import datetime
import io
import json
import os
from pathlib import Path
import shutil
import sys
import time
import zipfile

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "prova-editor-bpmn"))
from kie_prova import Kie, install, FIXED, GROUP  # noqa: E402

ARTIFACT, VERSION = "collaudo-persistenza-kie", "1.0.0"
CID = f"{ARTIFACT}_{VERSION}"
STATE = Path("/tmp/collaudo-persistenza-kie.json")
KIE_URL = "http://127.0.0.1:18180/kie-server/services/rest/server"
TASK_PID, TIMER_PID = "sinergia.CollaudoTask", "sinergia.CollaudoTimer"


def build_kjar():
    pom = f"""<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>{GROUP}</groupId>
  <artifactId>{ARTIFACT}</artifactId>
  <version>{VERSION}</version>
  <packaging>kjar</packaging>
</project>
"""
    folder = "it/csa/sinergia/prova/"
    entries = {
        "META-INF/kmodule.xml": '<?xml version="1.0" encoding="UTF-8"?>\n'
                                '<kmodule xmlns="http://www.drools.org/xsd/kmodule"/>\n',
        f"META-INF/maven/{GROUP}/{ARTIFACT}/pom.xml": pom,
        f"META-INF/maven/{GROUP}/{ARTIFACT}/pom.properties":
            f"groupId={GROUP}\nartifactId={ARTIFACT}\nversion={VERSION}\n",
    }
    for name in ("CollaudoTask", "CollaudoTimer"):
        entries[folder + name + ".bpmn2"] = (HERE / "fixtures" / (name + ".bpmn2")).read_text()
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w", zipfile.ZIP_DEFLATED) as jar:
        for name in sorted(entries):
            jar.writestr(zipfile.ZipInfo(name, FIXED), entries[name])
    return buffer.getvalue(), pom


def instance(kie, piid):
    _, body = kie.call("GET", f"/queries/processes/instances/{piid}")
    return body.get("process-instance-state") if isinstance(body, dict) else None


def tasks(kie, piid):
    _, body = kie.call("GET", f"/queries/tasks/instances/process/{piid}?page=0&pageSize=10")
    return [(t["task-id"], t["task-status"]) for t in body.get("task-summary", [])]


def start(kie, pid, variables):
    status, body = kie.call("POST", f"/containers/{CID}/processes/{pid}/instances", variables)
    if status >= 300 or not isinstance(body, int):
        raise RuntimeError(f"Avvio {pid} fallito: HTTP {status} {str(body)[:300]}")
    return body


def prepara(kie, seconds):
    jar, pom = build_kjar()
    install(Path.home() / ".m2/repository", ARTIFACT, VERSION, jar, pom)
    if CID not in kie.containers():
        kie.call("PUT", f"/containers/{CID}", {
            "container-id": CID,
            "release-id": {"group-id": GROUP, "artifact-id": ARTIFACT, "version": VERSION}})
    if kie.containers().get(CID, {}).get("status") != "STARTED":
        raise RuntimeError("Container di collaudo non STARTED")
    task_pi = start(kie, TASK_PID, {"responsabile": os.environ["KIE_SERVER_USER"]})
    timer_pi = start(kie, TIMER_PID, {"attesa": f"PT{seconds}S"})
    due = datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(seconds=seconds)
    state = {"taskInstance": task_pi, "tasks": tasks(kie, task_pi),
             "timerInstance": timer_pi, "timerDueUtc": due.isoformat(timespec="seconds"),
             "states": {"task": instance(kie, task_pi), "timer": instance(kie, timer_pi)}}
    STATE.write_text(json.dumps(state, indent=2))
    print(json.dumps(state, indent=2))


def verifica(kie):
    before = json.loads(STATE.read_text())
    report = {"prima": before, "containerDopo": kie.containers().get(CID, {}).get("status")}
    report["istanzaTaskDopo"] = instance(kie, before["taskInstance"])
    report["taskDopo"] = tasks(kie, before["taskInstance"])
    due = datetime.datetime.fromisoformat(before["timerDueUtc"])
    report["timerPrimaDellaScadenza"] = instance(kie, before["timerInstance"])
    while datetime.datetime.now(datetime.timezone.utc) < due + datetime.timedelta(seconds=20):
        time.sleep(5)
    report["timerDopoLaScadenza"] = instance(kie, before["timerInstance"])
    tid = report["taskDopo"][0][0] if report["taskDopo"] else None
    if tid is not None:
        for target in ("started", "completed"):
            status, _ = kie.call("PUT", f"/containers/{CID}/tasks/{tid}/states/{target}", {})
            report["task_" + target + "_http"] = status
    report["istanzaTaskDopoCompletamento"] = instance(kie, before["taskInstance"])
    new_pi = start(kie, TASK_PID, {"responsabile": os.environ["KIE_SERVER_USER"]})
    report["nuovaIstanza"] = new_pi
    report["nuoviTask"] = tasks(kie, new_pi)
    kie.call("DELETE", f"/containers/{CID}/processes/instances/{new_pi}")
    report["esito"] = {
        "istanzaConservata": report["istanzaTaskDopo"] == 1,
        "taskConservato": report["taskDopo"] and report["taskDopo"][0][0] == before["tasks"][0][0],
        "taskCompletato": report["istanzaTaskDopoCompletamento"] == 2,
        "timerScattatoDopoRiavvio": report["timerDopoLaScadenza"] == 2,
        "numerazioneProsegue": new_pi > max(before["taskInstance"], before["timerInstance"])
                               and report["nuoviTask"][0][0] > before["tasks"][0][0],
    }
    print(json.dumps(report, indent=2))


def pulisci(kie):
    if CID in kie.containers():
        kie.call("DELETE", f"/containers/{CID}")
    shutil.rmtree(Path.home() / ".m2/repository" / GROUP.replace(".", "/") / ARTIFACT,
                  ignore_errors=True)
    STATE.unlink(missing_ok=True)
    print("Container presente dopo la pulizia:", CID in kie.containers())


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("fase", choices=["prepara", "verifica", "pulisci"])
    parser.add_argument("--secondi", type=int, default=240,
                        help="durata del timer: deve superare il tempo di riavvio")
    args = parser.parse_args()
    kie = Kie(KIE_URL)
    {"prepara": lambda: prepara(kie, args.secondi), "verifica": lambda: verifica(kie),
     "pulisci": lambda: pulisci(kie)}[args.fase]()


if __name__ == "__main__":
    main()
