#!/usr/bin/env python3
"""Export application databases only. Call after stopping Replit application writers."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import gzip
import re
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


def import_snapshot(snapshot, package):
    """Repackage the immutable Replit backup without restarting armed workflows."""
    snapshot = snapshot.resolve()
    for line in (snapshot / "SHA256SUMS").read_text().splitlines():
        match = re.fullmatch(r"([a-f0-9]{64})  (.+)", line)
        if not match:
            raise RuntimeError("Checksum snapshot non valido")
        file = snapshot / match[2]
        if not file.resolve().is_relative_to(snapshot) or file.is_symlink() or sha(file) != match[1]:
            raise RuntimeError("Snapshot non valido o modificato")
    manifest = json.loads((snapshot / "manifest.json").read_text())
    if manifest["format"] != "sinergia-replit-database-snapshot-bson-v1":
        raise RuntimeError("Formato snapshot non supportato")
    source = next(e for e in manifest["postgres"] if e["database"] == "sinergia_acceptance")
    if source["file"] != "postgres/sinergia_acceptance.dump":
        raise RuntimeError("Percorso PostgreSQL inatteso")
    shutil.copy2(snapshot / source["file"], package / "data/postgres.dump")
    run(["pg_restore", "--list", str(package / "data/postgres.dump")])
    run(["pg_restore", "--file", "/dev/null", str(package / "data/postgres.dump")])
    inventory = json.loads((snapshot / "mongo-inventory.json").read_text())
    if {entry["database"] for entry in inventory} != {"master", "SinergiaEngine"}:
        raise RuntimeError("Inventario Mongo incompleto")
    for entry in inventory:
        directory = package / "data/mongo" / entry["database"]
        directory.mkdir(parents=True)
        for collection in entry["collections"]:
            name = collection["name"]
            if not re.fullmatch(r"[A-Za-z0-9_][A-Za-z0-9_.-]*", name):
                raise RuntimeError("Nome collection non supportato")
            for extension in (".bson", ".metadata.json"):
                file = snapshot / "mongo" / entry["database"] / (name + extension)
                (directory / (name + extension + ".gz")).write_bytes(
                    gzip.compress(file.read_bytes(), mtime=0))
    return manifest


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--output", type=Path, required=True)
    source = p.add_mutually_exclusive_group(required=True)
    source.add_argument("--writers-stopped", action="store_true")
    source.add_argument("--snapshot", type=Path,
                        help="Use the verified frozen Replit snapshot; do not stop live writers")
    args = p.parse_args()
    os.umask(0o077)
    if args.output.exists():
        p.error("Scegliere una directory nuova")
    database = "sinergia_acceptance"
    if not args.snapshot:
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
    captured = None
    if args.snapshot:
        captured = import_snapshot(args.snapshot, package)
    else:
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
    for name in ("migrate-replit-rocky.py", "mongo-transfer.cjs", "check-rocky-workflows.py"):
        shutil.copy2(HERE / name, package / "bin" / name)
    artifacts = package / "artifacts"
    artifacts.mkdir()
    kjar = ROOT / "sinergia-infra/kie/sinergia-kjar"
    shutil.copy2(kjar / "target/sinergia-workflows-1.0.0.jar", artifacts)
    shutil.copy2(kjar / "pom.xml", artifacts / "sinergia-workflows-1.0.0.pom")
    for ext in ("md", "html"):
        shutil.copy2(ROOT / f"sinergia-wiki/ripristino-db-replit-rocky.{ext}",
                     package / "docs" / f"ripristino-db-replit-rocky.{ext}")
    manifest = {
        "format": "sinergia-replit-rocky-db-v1",
        "postgresDatabase": database, "postgresMajor": 16, "tenant": "master",
        "mongoDatabases": ["master", "SinergiaEngine"],
        "startedUtc": started,
        "finishedUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "dataCapturedUtc": captured["finishedUtc"] if captured else started,
        "consistency": captured["consistency"] if captured else
            "Replit application workflows stopped; PG connections checked absent",
        "source": "verified frozen snapshot" if captured else "writers stopped export",
        "workflowArtifact": {"groupId": "it.csa.sinergia", "artifactId": "sinergia-workflows",
                             "version": "1.0.0", "process": "sinergia.ApprovalProcess"},
        "excluded": ["Mongo technical accounts/admin/local/config", "PostgreSQL global roles",
                     "KIE H2/filesystem/timers/runtime state",
                     "Business Central repositories/runtime state",
                     "JWT keys and server configuration", "Service JARs and frontend builds"],
        "adaptationsAtRestore": [
            "Preserve destination engine and SMTP technical settings; disable SMTP",
            "Preserve destination KIE technical record, endpoint, credentials, indexes/options by tenant/type",
            "Keep destination Business Central technical configuration and indexes/options",
            "Replace legacy Client URL using required --client-url",
            "Restore to destination configured SQL database name and retain IDs/sequences",
        ],
        "validation": "Archive checks and SQL decoding; see verifica.json when provided. Rocky not executed.",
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