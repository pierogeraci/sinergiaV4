#!/usr/bin/env python3
"""Restore an explicitly pinned snapshot once, before application services start."""
import argparse
import datetime
import hashlib
import json
import os
import pathlib
import re
import socket
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
STATE = ROOT / "sinergia-infra/db-backup"
REQUEST = STATE / "restore-next-start.json"
FAILED = STATE / "restore-next-start.failed"
CONNECTION = ["-h", "127.0.0.1", "-p", "55433", "-U", "postgres", "--no-password"]


def run(arguments, **kwargs):
    kwargs.setdefault("cwd", ROOT)
    kwargs.setdefault("stderr", subprocess.DEVNULL)
    return subprocess.run(arguments, check=True, **kwargs)


def preflight():
    request = json.loads(REQUEST.read_text())
    if request.get("replaceExistingData") is not True:
        raise ValueError("Sostituzione dei dati non autorizzata")
    if request.get("allowEmptyClusterInitialization") is not True:
        data = ROOT / "sinergia-infra/local/replit-runtime"
        if not (data / "postgresql/PG_VERSION").is_file() or not (data / "mongodb/WiredTiger").is_file():
            raise ValueError("Inizializzazione dei cluster mancanti non autorizzata")
    snapshot = (ROOT / request["snapshot"]).resolve()
    snapshots = (STATE / "snapshots").resolve()
    if snapshot.parent != snapshots or not snapshot.is_dir():
        raise ValueError("Percorso backup non autorizzato")
    sums = snapshot / "SHA256SUMS"
    if hashlib.sha256(sums.read_bytes()).hexdigest() != request["sha256sums"]:
        raise ValueError("Il backup autorizzato e stato modificato")
    run(["sha256sum", "--check", str(sums)], cwd=snapshot,
        stdout=subprocess.DEVNULL)
    manifest = json.loads((snapshot / "manifest.json").read_text())
    if manifest["format"] != "sinergia-replit-database-snapshot-bson-v1":
        raise ValueError("Formato backup non supportato")
    entries = manifest["postgres"]
    if {entry["database"] for entry in entries} != {"postgres", "sinergia_acceptance"}:
        raise ValueError("Inventario PostgreSQL inatteso")
    for entry in entries:
        if entry["file"] != f"postgres/{entry['database']}.dump":
            raise ValueError("Percorso dump PostgreSQL inatteso")
        run(["pg_restore", "--list", str(snapshot / entry["file"])],
            stdout=subprocess.DEVNULL)
    run(["node", "sinergia-infra/db-backup/replit-mongo-snapshot.cjs",
         "verify", str(snapshot)])
    return request, snapshot, entries


def restore(request, snapshot, entries):
    # A manual restart of infrastructure while old application instances survive
    # must NOT trigger an overwrite. Cold-started backends wait in the runtime guard.
    for port in [8080, 8099, 8087, 8084, 8083, 8088, 8090, 8082, 8085, 18180]:
        try:
            connection = socket.create_connection(("127.0.0.1", port), timeout=0.3)
        except OSError:
            continue
        connection.close()
        raise RuntimeError(f"Servizio ancora attivo sulla porta {port}: ripristino rifiutato")

    run(["pg_isready", *CONNECTION[:-1], "-d", "template1"],
        stdout=subprocess.DEVNULL)
    # Only an uninitialized, local replica set may be initialized here. Never
    # reconfigure an existing set or substitute a different database server.
    run(["node", "-e", """
const {MongoClient}=require('./sinergia-infra/node_modules/mongodb');
(async()=>{
 const c=await MongoClient.connect('mongodb://127.0.0.1:27029/?directConnection=true');
 try {
  const admin=c.db('admin');
  try { await admin.command({replSetGetStatus:1}); }
  catch(e) {
   if(e.code!==94) throw e;
   await admin.command({replSetInitiate:{_id:'rsSinergiaAcceptance',
    members:[{_id:0,host:'127.0.0.1:27029'}]}});
  }
  for(let i=0;i<90;i++) {
   const hello=await admin.command({hello:1});
   if(hello.setName!=='rsSinergiaAcceptance') throw Error('Replica set inatteso');
   if(hello.isWritablePrimary) return;
   await new Promise(r=>setTimeout(r,1000));
  }
  throw Error('Mongo primary non disponibile');
 } finally {await c.close();}
})().catch(e=>{console.error(e.message);process.exitCode=1});
"""])
    existing = subprocess.check_output(
        ["psql", "-X", *CONNECTION, "-d", "template1", "-Atc",
         "SELECT quote_ident(rolname) FROM pg_roles"],
        text=True, cwd=ROOT).splitlines()
    # Reapply saved role attributes, but do not fail on CREATE ROLE for an
    # already-existing bootstrap role. Other SQL errors remain fatal.
    globals_sql = (snapshot / "postgres/globals.sql").read_text()
    globals_sql = "\n".join(
        line for line in globals_sql.splitlines()
        if not any(line == f"CREATE ROLE {role};" for role in existing))
    run(["psql", "-X", *CONNECTION, "-d", "template1",
         "-v", "ON_ERROR_STOP=1"], input=globals_sql, text=True,
        stdout=subprocess.DEVNULL)
    for entry in entries:
        run(["pg_restore", *CONNECTION, "--exit-on-error", "--clean",
             "--if-exists", "--create", "-d", "template1",
             str(snapshot / entry["file"])])
    run(["node", "sinergia-infra/db-backup/replit-mongo-snapshot.cjs",
         "restore", str(snapshot), "--confirm-overwrite"])
    request["completedUtc"] = datetime.datetime.now(datetime.timezone.utc).isoformat()
    request["status"] = "completed"
    temporary = STATE / ".restore-last-result.tmp"
    temporary.write_text(json.dumps(request, indent=2) + "\n")
    temporary.chmod(0o600)
    os.replace(temporary, STATE / "restore-last-result.json")
    # Consume the authorization ONLY after both restores have completed.
    REQUEST.unlink()
    FAILED.unlink(missing_ok=True)
    print("Ripristino PostgreSQL e MongoDB completato; autorizzazione consumata.", flush=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check-only", action="store_true")
    arguments = parser.parse_args()
    if not REQUEST.exists():
        return
    try:
        request, snapshot, entries = preflight()
        if arguments.check_only:
            print("Backup autorizzato verificato; nessun ripristino eseguito.")
            return
        FAILED.unlink(missing_ok=True)
        restore(request, snapshot, entries)
    except Exception as error:
        # No SQL payloads or database credentials are printed.
        if not arguments.check_only:
            FAILED.write_text("Ripristino fallito; autorizzazione conservata.\n")
        print(f"Ripristino bloccato: {type(error).__name__}", file=sys.stderr)
        if isinstance(error, (ValueError, RuntimeError)):
            print(str(error), file=sys.stderr)
        raise SystemExit(1)


if __name__ == "__main__":
    main()