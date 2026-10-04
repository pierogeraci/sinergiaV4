#!/usr/bin/env python3
"""Export application databases only. Call after stopping Replit application writers."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]


def sha(file):
    h = hashlib.sha256()
    with file.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest()


def run(command, *, data=None, output=None):
    result = subprocess.run(command, input=data, stdout=output or subprocess.PIPE,
                            stderr=subprocess.PIPE)
    if result.returncode:
        raise RuntimeError("Export fallito: " + Path(command[0]).name +
                           " (dettagli riservati omessi)")
    return result.stdout


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--output", type=Path, required=True)
    p.add_argument("--writers-stopped", action="store_true", required=True)
    args = p.parse_args()
    os.umask(0o077)
    if args.output.exists():
        p.error("Scegliere una directory nuova")
    # Guard against capturing another runtime's PG cluster or Mongo instance.
    database = run(["psql", "-X", "-w", "-qAt", "-c", "SELECT current_database();"]).decode().strip()
    port = run(["psql", "-X", "-w", "-qAt", "-c", "SHOW port;"]).decode().strip()
    if database != "sinergia_acceptance" or port != "55433":
        p.error("Il database collegato non e il runtime nuovo Replit")
    active = run(["psql", "-X", "-w", "-qAt", "-c",
                  "SELECT count(*) FROM pg_stat_activity WHERE datname=current_database() "
                  "AND pid<>pg_backend_pid();"]).decode().strip()
    if active != "0":
        p.error("Connessioni applicative PostgreSQL ancora presenti")
    package = args.output / "sinergia-replit-rocky"
    (package / "data").mkdir(parents=True, mode=0o700)
    (package / "bin").mkdir()
    (package / "docs").mkdir()
    started = datetime.datetime.now(datetime.timezone.utc).isoformat()
    with (package / "data/postgres.dump").open("wb") as stream:
        run(["pg_dump", "-w", "-Fc", "--no-owner", "--no-acl",
             "--serializable-deferrable"], output=stream)
    run(["pg_restore", "--list", str(package / "data/postgres.dump")])
    run(["node", str(HERE / "mongo-transfer.cjs")], data=json.dumps({
        "action": "export", "uri": os.environ["SPRING_DATA_MONGODB_URI"],
        "modules": str(ROOT / "sinergia-infra"),
        "directory": str(package / "data/mongo"),
        "databases": ["master", "SinergiaEngine"],
    }).encode())
    for name in ("migrate-replit-rocky.py", "mongo-transfer.cjs"):
        shutil.copy2(HERE / name, package / "bin" / name)
    for ext in ("md", "html"):
        shutil.copy2(ROOT / f"sinergia-wiki/ripristino-db-replit-rocky.{ext}",
                     package / "docs" / f"ripristino-db-replit-rocky.{ext}")
    manifest = {
        "format": "sinergia-replit-rocky-db-v1",
        "postgresDatabase": database, "postgresMajor": 16, "tenant": "master",
        "mongoDatabases": ["master", "SinergiaEngine"],
        "startedUtc": started,
        "finishedUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "consistency": "Replit application workflows stopped; PG connections checked absent",
        "excluded": ["Mongo technical accounts/admin/local/config", "PostgreSQL global roles",
                     "KIE H2/filesystem/timers/runtime state",
                     "Business Central repositories/runtime state",
                     "JWT keys and server configuration", "Service JARs and frontend builds"],
        "adaptationsAtRestore": [
            "Preserve destination engine and SMTP technical settings; disable SMTP",
            "Preserve destination KIE endpoint and credentials by tenant/type",
            "Keep destination Business Central configuration",
            "Replace legacy Client URL using required --client-url",
            "Restore to destination configured SQL database name and retain IDs/sequences",
        ],
        "warning": "Contains credentials and personal data. ZIP NOT encrypted. Not a full server backup.",
    }
    (package / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n")
    files = sorted(file for file in package.rglob("*") if file.is_file())
    (package / "SHA256SUMS").write_text("".join(
        f"{sha(file)}  {file.relative_to(package).as_posix()}\n" for file in files))
    archive = args.output / "sinergia-replit-rocky-db.zip"
    with zipfile.ZipFile(archive, "x", compression=zipfile.ZIP_STORED) as bundle:
        for file in sorted(package.rglob("*")):
            if file.is_file():
                bundle.write(file, file.relative_to(args.output).as_posix())
    with zipfile.ZipFile(archive) as bundle:
        if bundle.testzip():
            raise RuntimeError("ZIP non integro")
    archive.chmod(0o600)
    (args.output / (archive.name + ".sha256")).write_text(sha(archive) + "  " + archive.name + "\n")
    print("Backup completato:", archive)
    print("SHA256:", sha(archive))


if __name__ == "__main__":
    try:
        main()
    except Exception:
        raise SystemExit("Export non completato; dettagli riservati omessi.")