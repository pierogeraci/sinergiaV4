#!/usr/bin/env python3
import json
from pathlib import Path
import subprocess
import sys
import zipfile
from release_content import sql_graph, validate_business_central

release, repo = map(Path, sys.argv[1:])
services = ["log-manager", "communicator", "sinergia-user-manager", "sinergia-configurator",
            "sinergia-entity", "sinergia-client", "sinergia-core", "sinergia-api", "sinergia-client-api",
            "sinergia-engine"]
for service in services:
    with zipfile.ZipFile(release / "jars" / (service + ".jar")) as jar:
        if b"Main-Class:" not in jar.read("META-INF/MANIFEST.MF"):
            raise RuntimeError(f"Not executable: {service}")
for ui in ("admin", "client"):
    if not (release / "ui" / ui / "index.html").is_file():
        raise RuntimeError(f"Missing UI {ui}")
sql_files = sql_graph(release / "sql")
if sql_files != sql_graph(repo):
    raise RuntimeError("Distributed SQL graph differs from current source")
for relative in sql_files:
    if (release / "sql" / relative).read_bytes() != (repo / relative).read_bytes():
        raise RuntimeError(f"Distributed SQL differs: {relative}")
validate_business_central(release / "runtime/business-central.war")
manifest = {
    "format": 1, "target": "Rocky Linux 10.1 x86_64", "installMode": "empty-databases",
    "sourceCommit": subprocess.check_output(["git", "-C", str(repo), "rev-parse", "HEAD"], text=True).strip(),
    "sourceHasChanges": bool(subprocess.check_output(["git", "-C", str(repo), "status", "--porcelain"])),
    "services": services, "ui": ["admin", "client"],
    "databaseMajors": {"postgresql": 16, "mongodb": "8.0"},
    "wildfly": "26.1.3.Final", "kie": "7.74.1.Final",
    "sqlIncludes": [str(path) for path in sql_files],
    "businessCentralAuth": "local-wildfly; original WAR preserved; deployment copy excludes only optional Keycloak management provider",
    "tests": "Java/UI compilation (Java tests skipped); offline installer and distributed-content tests. No clean Rocky VM, SELinux execution, authenticated login, reboot or backup/restore certified."
}
(release / "release.json").write_text(json.dumps(manifest, indent=2) + "\n")