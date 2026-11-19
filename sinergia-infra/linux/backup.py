#!/usr/bin/env python3
"""Explicit maintenance backup of a NEW Sinergia instance, not historical dumps."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
from common import SERVICES, load, mongo_uri, require_root, run, unit_name, write


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--instance", default="test")
    p.add_argument("--output", type=Path, required=True)
    p.add_argument("--maintenance", action="store_true", required=True,
                   help="Explicitly allow temporary stop of application writers; DBs stay running")
    args = p.parse_args()
    require_root()
    root, conf, c = load(args.instance)
    if not (conf / "READY").exists():
        p.error("Only completed installations can be backed up")
    if args.output.exists():
        p.error("Output must be a new directory")
    os.umask(0o077)
    args.output.mkdir(parents=True)
    running = [s for s in SERVICES if s not in ("postgres", "mongo") and
               subprocess.run(["systemctl", "is-active", "--quiet", unit_name(c, s)]).returncode == 0]
    try:
        for service in running:
            run("systemctl", "stop", unit_name(c, service))
        run("pg_dump", "-h", str(root / "data/socket"), "-p", c["ports"]["postgres"],
            "-U", "postgres", "-d", c["database"], "-Fc", "--no-owner", "--no-acl",
            "-f", args.output / "postgres.dump")
        run("pg_restore", "--list", args.output / "postgres.dump", stdout=subprocess.DEVNULL)
        mongo_config = conf / "backup-mongo.yml"
        write(mongo_config, "uri: " + json.dumps(mongo_uri(c, True)) + "\n", 0o600)
        try:
            for db in (c["tenant"], "SinergiaEngine"):
                run("mongodump", f"--config={mongo_config}", f"--db={db}",
                    "--gzip", f"--out={args.output / 'mongo'}", stdout=subprocess.DEVNULL)
        finally:
            mongo_config.unlink(missing_ok=True)
        shutil.copytree(conf, args.output / "config")
        for rel in ("business-data", "kie/standalone/data", "business-central/standalone/data", "maven"):
            shutil.copytree(root / rel, args.output / "state" / rel)
        # Loghi per installazione: ripristinati da install.py --restore insieme al resto di state/.
        if (root / "branding").is_dir():
            shutil.copytree(root / "branding", args.output / "state/branding")
        # environment.json delle UI (chiavi LOGO_* comprese): solo copia di riferimento, non
        # ripristinata in automatico perche' install.py lo riscrive per la nuova istanza.
        for kind in ("admin", "client", "client-doc"):
            settings = root / f"release/ui/{kind}/assets/environment/environment.json"
            if settings.is_file():
                (args.output / "ui-config" / kind).mkdir(parents=True, exist_ok=True)
                shutil.copy2(settings, args.output / "ui-config" / kind / "environment.json")
        (args.output / "state/data").mkdir(parents=True, exist_ok=True)
        for state in (root / "data").iterdir():
            if state.is_file() and state.suffix in (".xml", ".json"):
                shutil.copy2(state, args.output / "state/data" / state.name)
        write(args.output / "backup.json", json.dumps({
            "format": 1, "scope": "new-sinergia", "instance": c["name"],
            "createdUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
            "consistency": "application-writers-stopped", "postgresMajor": 16, "mongoMajor": 8
        }, indent=2), 0o600)
        lines = []
        for f in sorted(args.output.rglob("*")):
            if f.is_file():
                h = hashlib.sha256()
                with f.open("rb") as stream:
                    for chunk in iter(lambda: stream.read(1024 * 1024), b""): h.update(chunk)
                lines.append(f"{h.hexdigest()}  {f.relative_to(args.output)}\n")
        write(args.output / "SHA256SUMS", "".join(lines), 0o600)
        print("Backup complete; contains credentials and application data. Keep private:", args.output)
    finally:
        failed = []
        for service in running:
            if subprocess.run(["systemctl", "start", unit_name(c, service)]).returncode:
                failed.append(service)
        if failed:
            raise RuntimeError("Could not restart: " + ", ".join(failed))


if __name__ == "__main__":
    main()