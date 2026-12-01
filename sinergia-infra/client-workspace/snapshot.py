#!/usr/bin/env python3
"""Capture an explicitly paused source workspace; distribute encrypted data only."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import shutil
import socket
import subprocess
import tarfile
import tempfile
import uuid
import importlib.util
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
HERE = Path(__file__).resolve().parent
DATABASES = ["postgres", "sinergia_acceptance", "sinergia_jbpm"]
PG = ["-h", "127.0.0.1", "-p", "55433", "-U", "postgres", "--no-password"]
WRITER_PORTS = [8080, 8082, 8083, 8084, 8085, 8086, 8087, 8088, 8090, 8091, 8099, 18180]


def digest(file):
    h = hashlib.sha256()
    with Path(file).open("rb") as f:
        for b in iter(lambda: f.read(1 << 20), b""):
            h.update(b)
    return h.hexdigest()


def run(args, **kwargs):
    kwargs.setdefault("cwd", ROOT)
    kwargs.setdefault("stdout", subprocess.DEVNULL)
    kwargs.setdefault("stderr", subprocess.DEVNULL)
    return subprocess.run([str(x) for x in args], check=True, **kwargs)


def preflight():
    if len(os.environ.get("SINERGIA_TRANSFER_KEY", "")) < 24:
        raise ValueError("Configurare SINERGIA_TRANSFER_KEY nei Secrets, minimo 24 caratteri")
    for port in WRITER_PORTS:
        with socket.socket() as s:
            s.settimeout(0.2)
            if s.connect_ex(("127.0.0.1", port)) == 0:
                raise ValueError("Servizi ancora attivi: pausa esplicita richiesta prima della copia")
    p = subprocess.run(["psql", "-X", *PG, "-d", "postgres", "-Atc",
                        "SELECT count(*) FROM pg_stat_activity WHERE pid<>pg_backend_pid() "
                        "AND backend_type='client backend' "
                        "AND datname IN ('postgres','sinergia_acceptance','sinergia_jbpm')"],
                       capture_output=True, text=True, check=True)
    if p.stdout.strip() != "0":
        raise ValueError("Connessioni applicative ancora presenti")


def capture(output, *, allow_incomplete_runtime=False):
    preflight()
    if output.exists():
        raise ValueError("Output già presente, nessuna sovrascrittura")
    output.mkdir(parents=True, mode=0o700)
    os.chmod(output, 0o700)
    with tempfile.TemporaryDirectory(prefix=".private-snapshot-", dir=output) as tmp:
        root = Path(tmp)
        snapshot = root / "snapshot"
        (snapshot / "postgres").mkdir(parents=True, mode=0o700)
        spec = importlib.util.spec_from_file_location("snapshot_audit", HERE / "template/tools/audit.py")
        audit = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(audit)
        fingerprints = {}
        # No pg_dumpall and no source database role passwords.
        for database in DATABASES:
            target = snapshot / "postgres" / (database + ".dump")
            run(["pg_dump", *PG, "-d", database, "-Fc", "-f", target])
            run(["pg_restore", "--list", target])
            fingerprints[database] = audit.inventory(database, 55433)
        comment = subprocess.run(["psql", "-X", *PG, "-d", "postgres", "-Atc",
                   "SELECT shobj_description(oid,'pg_database') FROM pg_database "
                   "WHERE datname='sinergia_jbpm'"], capture_output=True, text=True, check=True)
        prefix = "sinergia-kie-install:"
        raw = comment.stdout.strip()
        if not raw.startswith(prefix):
            raise ValueError("Persistenza KIE non riconosciuta")
        install_id = str(uuid.UUID(raw[len(prefix):]))
        # Resolve the same tested helper against the current workspace's driver,
        # without staging unencrypted data in a public/static directory.
        helper = root / "snapshot.cjs"
        text = (HERE / "template/tools/snapshot.cjs").read_text().replace(
            "require('../runtime/node_modules/mongodb')",
            "require(" + json.dumps(str(ROOT / "sinergia-infra/node_modules/mongodb")) + ")")
        helper.write_text(text)
        run(["node", helper, "export", snapshot / "mongo", "27029"])
        wf = ROOT / "sinergia-infra/linux/cache/wildfly-26.1.3.Final/standalone/data"
        if not (wf / "sinergia-kie-persistence.json").is_file():
            raise ValueError("Identità filesystem KIE mancante")
        shutil.copytree(wf, snapshot / "kie-data",
                        ignore=shutil.ignore_patterns("*.lock", "serverlock.*", "*.tmp"))
        for filename in ("sinergia-replit.xml", "kie-server.xml"):
            if (ROOT / filename).is_file():
                shutil.copyfile(ROOT / filename, snapshot / filename)
        if not (snapshot / "sinergia-replit.xml").is_file():
            raise ValueError("Catalogo container KIE mancante")
        # A running KIE server may retain an artifact in memory even if its
        # Maven files disappeared. Such a copy would fail at its first restart.
        missing_artifacts = []
        for release in ET.parse(snapshot / "sinergia-replit.xml").iter("releaseId"):
            group = release.findtext("groupId") or ""
            artifact = release.findtext("artifactId") or ""
            version = release.findtext("version") or ""
            if not all(v and "/" not in v and "\\" not in v and v not in (".", "..")
                       for v in (group, artifact, version)):
                raise ValueError("Coordinate KJAR non valide")
            base = Path.home() / ".m2/repository" / group.replace(".", "/") / artifact / version
            for extension in (".jar", ".pom"):
                if not (base / (artifact + "-" + version + extension)).is_file():
                    missing_artifacts.append({
                        "groupId": group, "artifactId": artifact, "version": version,
                        "extension": extension,
                    })
        if missing_artifacts and not allow_incomplete_runtime:
            raise ValueError("Artefatti KIE mancanti: copia dei soli dati consentita "
                             "con --allow-incomplete-runtime, non è una distribuzione completa")
        manifest = {
            "format": "sinergia-client-snapshot-v1",
            "createdUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
            "postgresDatabases": DATABASES, "mongoDatabases": ["master", "SinergiaEngine"],
            "kieInstallId": install_id, "writersPaused": True,
            "sourceRolePasswordsIncluded": False,
            "postgresFingerprints": fingerprints,
            "missingRuntimeArtifacts": missing_artifacts,
        }
        (snapshot / "snapshot.json").write_text(json.dumps(manifest, indent=2) + "\n")
        (snapshot / "SHA256SUMS").write_text("".join(
            digest(f) + "  " + str(f.relative_to(snapshot)) + "\n"
            for f in sorted(snapshot.rglob("*")) if f.is_file()))
        clear = root / "snapshot.tar.gz"
        with tarfile.open(clear, "x:gz", compresslevel=6) as archive:
            for f in sorted(snapshot.rglob("*")):
                if f.is_symlink():
                    raise ValueError("Link nello snapshot, copia rifiutata")
                if f.is_file():
                    archive.add(f, arcname=str(f.relative_to(snapshot)), recursive=False)
        encrypted = output / "snapshot.enc"
        run(["node", HERE / "transfer.cjs", "encrypt", clear, encrypted])
        # Authentication roundtrip before removing the private plaintext.
        roundtrip = root / "roundtrip.tar.gz"
        run(["node", HERE / "transfer.cjs", "decrypt", encrypted, roundtrip])
        if digest(clear) != digest(roundtrip):
            raise ValueError("Verifica cifratura non riuscita")
        (output / "snapshot.enc.sha256").write_text(digest(encrypted) + "  snapshot.enc\n")
        (output / "runtime-artifacts.json").write_text(json.dumps({
            "format": "sinergia-runtime-artifacts-v1",
            "snapshotSha256": digest(encrypted),
            "complete": not bool(missing_artifacts),
            "missing": missing_artifacts,
        }, indent=2) + "\n")
    return encrypted


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--allow-incomplete-runtime", action="store_true",
                        help="Salva i dati ma segnala runtime incompleto; non autorizza la distribuzione")
    args = parser.parse_args()
    os.umask(0o077)
    try:
        print(capture(args.output, allow_incomplete_runtime=args.allow_incomplete_runtime))
    except (ValueError, OSError, subprocess.CalledProcessError):
        print("Copia non completata: controllare pausa servizi, prerequisiti e chiave di trasferimento.")
        raise SystemExit(1)
