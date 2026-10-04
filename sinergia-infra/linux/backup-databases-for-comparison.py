#!/usr/bin/env python3
"""Export the native Rocky instance's PostgreSQL and MongoDB to a private ZIP.

Read-only on databases; no service stops. This is NOT the installer restore
format and NOT a cross-database-consistent recovery backup.
"""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
from urllib.parse import quote
import zipfile


def digest(path):
    result = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            result.update(chunk)
    return result.hexdigest()


def run(command, *, output=None):
    # Driver errors and connection strings may contain confidential values.
    env = {key: value for key, value in os.environ.items()
           if not key.startswith("PG") and key != "MONGODB_URI"}
    result = subprocess.run(
        command, stdout=output if output is not None else subprocess.PIPE,
        stderr=subprocess.PIPE, env=env, check=False)
    if result.returncode:
        raise RuntimeError("Comando fallito: " + Path(command[0]).name
                           + ". Dettagli riservati non mostrati.")
    return result.stdout


def export(instance, destination):
    if os.geteuid() != 0:
        raise RuntimeError("Eseguire con sudo.")
    if not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", instance):
        raise RuntimeError("Nome istanza non valido.")
    for binary in ("runuser", "psql", "pg_dump", "pg_dumpall", "pg_restore", "mongodump"):
        if not shutil.which(binary):
            raise RuntimeError("Strumento mancante: " + binary)
    os.umask(0o077)
    root = Path("/opt") / ("sinergia-" + instance)
    config_path = Path("/etc/sinergia") / instance / "instance.json"
    config = json.loads(config_path.read_text())
    if config["name"] != instance:
        raise RuntimeError("La configurazione non corrisponde all'istanza richiesta.")
    # Refuse overwrite, including an existing symlink.
    destination = destination.absolute()
    if os.path.lexists(destination):
        raise RuntimeError("Lo ZIP di destinazione esiste gia: scegliere un nome nuovo.")
    if not destination.parent.is_dir():
        raise RuntimeError("La directory di destinazione non esiste.")
    connection = [
        "-h", str(root / "data/socket"), "-p", str(config["ports"]["postgres"]),
        "-U", "postgres", "-w",
    ]
    prefix = ["runuser", "-u", config["user"], "--"]
    started = datetime.datetime.now(datetime.timezone.utc).isoformat()
    with tempfile.TemporaryDirectory(prefix="sinergia-db-audit-",
                                     dir=destination.parent) as temp:
        work = Path(temp)
        payload = work / "backup"
        pg_dir = payload / "postgres"
        pg_dir.mkdir(parents=True)
        sql = (
            "BEGIN READ ONLY; "
            "SELECT COALESCE(json_agg(t ORDER BY t.name), '[]'::json) FROM "
            "(SELECT datname AS name, datallowconn AS connectable "
            "FROM pg_database WHERE NOT datistemplate) t; ROLLBACK;"
        )
        databases = json.loads(run(prefix + ["psql", *connection, "-X", "-qAt",
                                            "-v", "ON_ERROR_STOP=1", "-d", "postgres",
                                            "-c", sql]))
        if not databases or any(not entry["connectable"] for entry in databases):
            raise RuntimeError("Database assente o non collegabile: backup non completo.")
        with (pg_dir / "globals.sql").open("wb") as stream:
            run(prefix + ["pg_dumpall", *connection, "--globals-only"], output=stream)
        inventory = []
        for number, entry in enumerate(databases, 1):
            filename = f"database-{number:03d}.dump"
            # Environment assignment keeps arbitrary database names out of
            # libpq's connection-string parser. No passwords are passed here.
            with (pg_dir / filename).open("wb") as stream:
                run(prefix + ["env", "PGDATABASE=" + entry["name"],
                              "pg_dump", *connection, "-Fc"], output=stream)
            run(["pg_restore", "--list", str(pg_dir / filename)])
            inventory.append({"database": entry["name"], "file": filename})
        uri = (
            f"mongodb://installer:{quote(config['mongo_admin_password'], safe='')}"
            f"@127.0.0.1:{config['ports']['mongo']}/"
            "?authSource=admin&replicaSet=sinergia&directConnection=true"
        )
        mongo_config = work / "mongo-private.yml"
        try:
            mongo_config.write_text("uri: " + json.dumps(uri) + "\n")
            mongo_config.chmod(0o600)
            run(["mongodump", f"--config={mongo_config}", "--gzip",
                 f"--out={payload / 'mongo'}"])
        finally:
            mongo_config.unlink(missing_ok=True)
        mongo_dir = payload / "mongo"
        if not mongo_dir.is_dir() or not any(mongo_dir.rglob("*.bson.gz")):
            raise RuntimeError("Dump MongoDB vuoto: backup non completo.")
        mongo_databases = sorted(path.name for path in mongo_dir.iterdir() if path.is_dir())
        if not {config["tenant"], "SinergiaEngine"}.issubset(mongo_databases):
            raise RuntimeError("Dump MongoDB privo del tenant o di SinergiaEngine.")
        manifest = {
            "format": "database-comparison-only",
            "instance": instance, "tenant": config["tenant"],
            "startedUtc": started,
            "finishedUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
            "postgres": inventory, "mongoDatabases": mongo_databases,
            "consistency": "live; no coordinated snapshot; writes may occur",
            "postgresVersion": run(["pg_dump", "--version"]).decode().strip(),
            "mongoToolsVersion": run(["mongodump", "--version"]).decode().strip(),
            "exclusions": [
                "PostgreSQL template databases",
                "MongoDB local database (not exported by mongodump)",
                "External files, runtime configuration and KIE/Business Central state",
            ],
            "warning": "Contains personal data and credentials; ZIP is NOT encrypted.",
        }
        (payload / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n")
        files = sorted(path for path in payload.rglob("*") if path.is_file())
        (payload / "SHA256SUMS").write_text("".join(
            f"{digest(path)}  {path.relative_to(payload).as_posix()}\n" for path in files))
        archive = work / "complete.zip"
        with zipfile.ZipFile(archive, "w", compression=zipfile.ZIP_STORED,
                             allowZip64=True) as bundle:
            for path in sorted(payload.rglob("*")):
                if path.is_file():
                    bundle.write(path, path.relative_to(payload).as_posix())
        with zipfile.ZipFile(archive) as bundle:
            if bundle.testzip() is not None:
                raise RuntimeError("Verifica integrita ZIP fallita.")
        # Exclusive creation, so a concurrently created target cannot be replaced.
        try:
            with destination.open("xb") as target, archive.open("rb") as source:
                shutil.copyfileobj(source, target)
            if os.environ.get("SUDO_UID") and os.environ.get("SUDO_GID"):
                os.chown(destination, int(os.environ["SUDO_UID"]), int(os.environ["SUDO_GID"]))
            destination.chmod(0o600)
        except FileExistsError:
            raise RuntimeError("La destinazione esiste gia; non e stata sovrascritta.") from None
        except Exception:
            destination.unlink(missing_ok=True)
            raise
    return destination


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance", default="test")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    try:
        archive = export(args.instance, args.output)
        print("Backup DB per confronto completato:", archive)
        print("SHA256:", digest(archive))
        print("ZIP NON cifrato. Dati live: non certificato per ripristino completo.")
    except RuntimeError as error:
        parser.exit(1, "ERRORE: " + str(error) + "\n")
    except Exception:
        parser.exit(1, "ERRORE: backup non completato; dettagli riservati omessi.\n")


if __name__ == "__main__":
    main()