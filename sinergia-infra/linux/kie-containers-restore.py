#!/usr/bin/env python3
"""Ricrea su KIE i container che hanno istanze nel database ma che KIE non carica piu.

Non pubblica nulla di nuovo: usa lo STESSO containerId e lo stesso release-id
(gruppo:artefatto:versione) gia presenti nel repository Maven dell'istanza, cosi le
istanze salvate in sinergia_jbpm si riagganciano. Di default NON modifica nulla.

Uso (sul server, come root):
  python3 kie-containers-restore.py --instance test                  # solo controllo
  python3 kie-containers-restore.py --instance test --apply          # crea i mancanti
  python3 kie-containers-restore.py --instance test --all-logged     # considera anche i container senza istanze attive
  python3 kie-containers-restore.py --instance test --container ID   # aggiunge un container esplicito
"""
import argparse
import base64
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import time
import urllib.error
import urllib.request


def load_instance(name):
    conf = Path("/etc/sinergia") / name
    return conf, json.loads((conf / "instance.json").read_text())


def kie_settings(conf, instance):
    env = (conf / "kie.env").read_text()
    pwd = re.search(r"-Dorg\.kie\.server\.pwd=(\S+?)[\s\"]", env).group(1)
    user = re.search(r"-Dorg\.kie\.server\.user=(\S+?)[\s\"]", env).group(1)
    loc = re.search(r"-Dorg\.kie\.server\.location=(\S+?)[\s\"]", env).group(1)
    return loc.rstrip("/"), "Basic " + base64.b64encode(f"{user}:{pwd}".encode()).decode()


def kie(base, auth, method, path, body=None):
    data = json.dumps(body).encode() if body is not None else None
    request = urllib.request.Request(base + path, data=data, method=method, headers={
        "Authorization": auth, "Accept": "application/json", "Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(request, timeout=120) as response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else {}
    except urllib.error.HTTPError as e:
        return e.code, {"error": e.read().decode(errors="replace")[:300]}


def db_containers(instance, all_logged):
    status = "" if all_logged else "where status = 1 "
    sql = f"select externalid, count(*) from processinstancelog {status}group by 1 order by 1;"
    cmd = ["runuser", "-u", instance["user"], "--", "psql", "-h", "/opt/sinergia-%s/data/socket" % instance["name"],
           "-p", str(instance["ports"]["postgres"]), "-U", "postgres", "-w", "-d", "sinergia_jbpm",
           "-At", "-F", "|", "-c", sql]
    result = subprocess.run(cmd, capture_output=True, text=True)
    if result.returncode:
        sys.exit("Lettura di sinergia_jbpm fallita: " + result.stderr.strip()[:300])
    found = {}
    for line in result.stdout.splitlines():
        if "|" in line:
            container, count = line.rsplit("|", 1)
            if container:
                found[container] = int(count)
    return found


def locate_release(maven, container_id):
    """containerId = artefatto_versione; il gruppo si ricava dal repository Maven."""
    if "_" not in container_id:
        return None
    artifact, version = container_id.rsplit("_", 1)
    for jar in maven.rglob(f"{artifact}-{version}.jar"):
        folder = jar.parent
        if folder.name == version and folder.parent.name == artifact:
            group = ".".join(folder.parent.parent.relative_to(maven).parts)
            if group:
                return group, artifact, version
    return None


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--instance", required=True)
    parser.add_argument("--apply", action="store_true", help="crea davvero i container mancanti")
    parser.add_argument("--all-logged", action="store_true", help="include anche container senza istanze attive")
    parser.add_argument("--container", action="append", default=[], help="containerId aggiuntivo")
    args = parser.parse_args()
    if os.geteuid() != 0:
        sys.exit("Eseguire come root (sudo)")

    conf, instance = load_instance(args.instance)
    instance.setdefault("name", args.instance)
    maven = Path(f"/opt/sinergia-{args.instance}/maven")
    base, auth = kie_settings(conf, instance)

    wanted = db_containers(instance, args.all_logged)
    for extra in args.container:
        wanted.setdefault(extra, 0)
    if not wanted:
        print("Nessun container da verificare.")
        return

    code, payload = kie(base, auth, "GET", "/containers")
    if code != 200:
        sys.exit(f"KIE non risponde correttamente (HTTP {code})")
    present = {c["container-id"]: c.get("status") for c in
               payload["result"]["kie-containers"].get("kie-container", [])}

    problems = 0
    for container_id, count in sorted(wanted.items()):
        label = f"{container_id} (istanze: {count})"
        if present.get(container_id) == "STARTED":
            print("OK        ", label)
            continue
        if container_id in present:
            print("DA VERIFICARE", label, "- presente con stato", present[container_id])
            problems += 1
            continue
        release = locate_release(maven, container_id)
        if not release:
            print("NON TROVATO", label, "- jar assente in", maven)
            problems += 1
            continue
        group, artifact, version = release
        if not args.apply:
            print("MANCANTE  ", label, f"-> sarebbe creato con {group}:{artifact}:{version}")
            problems += 1
            continue
        code, result = kie(base, auth, "PUT", "/containers/" + container_id, {
            "container-id": container_id,
            "release-id": {"group-id": group, "artifact-id": artifact, "version": version}})
        status = None
        for _ in range(30):
            time.sleep(2)
            c2, info = kie(base, auth, "GET", "/containers/" + container_id)
            status = (info.get("result") or {}).get("kie-container", {}).get("status") if c2 == 200 else None
            if status in ("STARTED", "FAILED"):
                break
        print("CREATO    " if status == "STARTED" else "FALLITO   ", label, f"(HTTP {code}, stato {status})")
        if status != "STARTED":
            problems += 1
    if problems and not args.apply:
        print("\nNessuna modifica eseguita. Per creare i mancanti: aggiungere --apply")
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    main()
