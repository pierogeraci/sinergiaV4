#!/usr/bin/env python3
"""Private, checksummed snapshot of the explicit Replit application databases."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[2]
STATE = ROOT / "sinergia-infra/db-backup"
PG = ["-h", "127.0.0.1", "-p", "55433", "-U", "postgres", "--no-password"]


def run(args, **kwargs):
    kwargs.setdefault("cwd", ROOT)
    kwargs.setdefault("stderr", subprocess.PIPE)
    return subprocess.run(args, check=True, **kwargs)


def backup(label):
    if not label.replace("-", "").isalnum():
        raise ValueError("Etichetta non valida")
    os.umask(0o077)
    stamp = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    directory = STATE / "snapshots" / (stamp + "-" + label)
    directory.mkdir(parents=True, mode=0o700)
    (directory / "postgres").mkdir(mode=0o700)
    entries = []
    for database in ["postgres", "sinergia_acceptance"]:
        file = "postgres/" + database + ".dump"
        run(["pg_dump", *PG, "-d", database, "-Fc", "-f", str(directory / file)])
        run(["pg_restore", "--list", str(directory / file)], stdout=subprocess.DEVNULL)
        entries.append({"database": database, "file": file})
    with (directory / "postgres/globals.sql").open("wb") as stream:
        run(["pg_dumpall", *PG, "--globals-only"], stdout=stream)
    run(["node", "sinergia-infra/db-backup/replit-mongo-snapshot.cjs",
         "backup", str(directory)], stdout=subprocess.DEVNULL)
    manifest = {"format": "sinergia-replit-database-snapshot-bson-v1",
                "createdUtc": stamp, "postgres": entries,
                "mongoDatabases": ["master", "SinergiaEngine"],
                "externalKieStateIncluded": False}
    (directory / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n")
    files = sorted(p for p in directory.rglob("*") if p.is_file())
    (directory / "SHA256SUMS").write_text("".join(
        hashlib.sha256(p.read_bytes()).hexdigest() + "  " +
        str(p.relative_to(directory)) + "\n" for p in files))
    run(["sha256sum", "--check", "SHA256SUMS"], cwd=directory,
        stdout=subprocess.DEVNULL)
    run(["node", "sinergia-infra/db-backup/replit-mongo-snapshot.cjs",
         "verify", str(directory)], stdout=subprocess.DEVNULL)
    return directory


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("label")
    args = parser.parse_args()
    try:
        print(backup(args.label).relative_to(ROOT))
    except Exception as error:
        print("Backup incompleto: " + type(error).__name__)
        raise SystemExit(1)
