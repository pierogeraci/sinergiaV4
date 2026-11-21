#!/usr/bin/env python3
"""Explicit service control: one failure never stops the other services."""
import argparse
import base64
import json
from pathlib import Path
import socket
import subprocess
import sys
import urllib.request

from common import SERVICES, installed, load, pg, port, require_root, run, unit_name


# Servizi spenti per scelta: esclusi da "all" (si possono ancora indicare esplicitamente).
DISABLED_SERVICES = ("sinergia-client", "client-ui")


def installer(service):
    """Script che aggiunge un servizio opzionale a un'istanza creata prima della sua introduzione."""
    return "install-client-api.py" if service == "sinergia-client-api" else "install-client-doc.py"


def doctor(root, c):
    bad = False
    for service, base in SERVICES.items():
        if service in DISABLED_SERVICES:
            print(f"{service}: disattivato per scelta, non controllato")
            continue
        if not installed(c, service):
            print(f"{service}: non installato (eseguire bin/{installer(service)})")
            continue
        active = subprocess.run(["systemctl", "is-active", "--quiet", unit_name(c, service)]).returncode == 0
        try:
            with socket.create_connection(("127.0.0.1", port(c, service)), timeout=2):
                listening = True
        except OSError:
            listening = False
        print(f"{service}: active={active} listening={listening} port={port(c, service)}")
        bad |= not (active and listening)
    try:
        pg(root, c, "-d", c["database"], "-c", "SELECT 1", capture=True)
        for ui in ("admin-ui", "client-doc-ui"):
            if not installed(c, ui):
                continue
            with urllib.request.urlopen(f"http://127.0.0.1:{port(c, ui)}/", timeout=10) as res:
                assert res.status == 200 and b"<html" in res.read(4096).lower()
        auth = base64.b64encode(("sinergia:" + c["kie_password"]).encode()).decode()
        req = urllib.request.Request(
            f"http://127.0.0.1:{c['ports']['kie']}/kie-server/services/rest/server/containers/sinergia-workflows_1.0.0",
            headers={"Authorization": "Basic " + auth, "Accept": "application/json"})
        with urllib.request.urlopen(req, timeout=30) as res:
            data = json.load(res)
        assert data["type"] == "SUCCESS"
        assert data["result"]["kie-container"]["status"] == "STARTED"
        with urllib.request.urlopen(f"http://127.0.0.1:{c['ports']['business-central']}/business-central/", timeout=30) as res:
            assert res.status == 200
        print("PostgreSQL query, UI pages, Business Central and KIE container: OK")
    except Exception as error:
        print("Application readiness check failed:", type(error).__name__)
        bad = True
    for service in ("kie", "business-central"):
        failed = list((root / service / "standalone/deployments").glob("*.failed"))
        if failed:
            print(service + ": failed deployment marker present")
            bad = True
    print("This check does not certify application workflows or end-to-end user journeys.")
    return 1 if bad else 0


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--instance", default="test")
    p.add_argument("action", choices=("start", "stop", "restart", "status", "logs", "doctor"))
    p.add_argument("service", nargs="?", choices=[*SERVICES, "all"], default="all")
    args = p.parse_args()
    require_root()
    root, conf, c = load(args.instance)
    selected = [s for s in SERVICES if installed(c, s) and s not in DISABLED_SERVICES] if args.service == "all" else [args.service]
    if not installed(c, selected[0]):
        p.error(f"{selected[0]} non e installato su questa istanza: eseguire bin/{installer(selected[0])}")
    if args.action == "doctor":
        return doctor(root, c)
    if args.action in ("start", "restart") and not (conf / "READY").exists():
        p.error("Installation incomplete. Inspect the failed installer step before starting applications.")
    if args.action == "logs":
        run("journalctl", "--no-pager", "-n", "150",
            *[x for service in selected for x in ("-u", unit_name(c, service))])
        return 0
    failures = []
    # A failure is reported, but does not prevent processing the other services.
    for service in selected:
        command = ["systemctl", args.action, unit_name(c, service)]
        if args.action == "status":
            command += ["--no-pager", "--full"]
        if subprocess.run(command).returncode:
            failures.append(service)
    if failures:
        print("Services requiring attention: " + ", ".join(failures))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())