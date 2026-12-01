#!/usr/bin/env python3
"""Prepare only the authorized encrypted-data bundle; never run Sinergia."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import stat
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
OUTPUT = ROOT / "generated-artifacts/sinergia-public-transfer"


def digest(file):
    result = hashlib.sha256()
    with Path(file).open("rb") as stream:
        for block in iter(lambda: stream.read(1 << 20), b""):
            result.update(block)
    return result.hexdigest()


def validate(policy):
    if type(policy.get("enabled")) is not bool:
        raise ValueError("Stato pubblicazione non valido")
    if not re.fullmatch(r"[a-zA-Z0-9_-]+\.zip", policy.get("filename", "")):
        raise ValueError("Nome archivio non valido")
    if not re.fullmatch(r"[0-9a-f]{64}", policy.get("sha256", "")):
        raise ValueError("SHA256 non valido")
    if type(policy.get("bytes")) is not int or policy["bytes"] <= 0:
        raise ValueError("Dimensione non valida")
    if type(policy.get("ttlSeconds")) is not int or not 0 < policy["ttlSeconds"] <= 86400:
        raise ValueError("La durata non può superare 24 ore")
    if not re.fullmatch(r"/transfer/[a-zA-Z0-9_-]+", policy.get("routePrefix", "")):
        raise ValueError("Percorso pubblico non valido")
    source = urllib.parse.urlsplit(policy.get("sourceUrl", ""))
    if source.scheme != "https" or not source.hostname or source.username or source.password:
        raise ValueError("Sorgente HTTPS obbligatoria, senza credenziali")
    local = Path(policy.get("localArchive", ""))
    if local.is_absolute() or ".." in local.parts or local.parts[:1] != ("generated-artifacts",):
        raise ValueError("Archivio locale fuori dall'area di output")


def get_remote(url, expected_bytes, target=None):
    """Bounded streaming; caller owns any partially written destination."""
    request = urllib.request.Request(url, headers={"Accept-Encoding": "identity"})
    try:
        with urllib.request.urlopen(request, timeout=120) as response:
            if response.status != 200 or urllib.parse.urlsplit(response.geturl()).scheme != "https":
                raise ValueError("Risposta di download non valida")
            total = 0
            text = bytearray()
            while block := response.read(min(1 << 20, expected_bytes + 1 - total)):
                total += len(block)
                if total > expected_bytes:
                    raise ValueError("Download oltre la dimensione autorizzata")
                if target is not None:
                    target.write(block)
                else:
                    text.extend(block)
            if total != expected_bytes:
                raise ValueError("Download incompleto")
            return bytes(text) if target is None else None
    except urllib.error.HTTPError as error:
        raise ValueError(f"Sorgente temporanea non disponibile: HTTP {error.code}") from None


def prepare(policy, output=OUTPUT, root=ROOT, clock=time.time):
    validate(policy)
    output = Path(output)
    if output.exists() or output.is_symlink():
        raise ValueError("Output già presente: non viene sostituito né rinnovato automaticamente")
    output.parent.mkdir(parents=True, exist_ok=True)
    staging = Path(tempfile.mkdtemp(prefix=".public-transfer-", dir=output.parent))
    try:
        records = {}
        if policy["enabled"]:
            archive = staging / policy["filename"]
            source = Path(root) / policy["localArchive"]
            expected_line = (policy["sha256"] + "  " + policy["filename"] + "\n").encode("ascii")
            if source.exists() or source.is_symlink():
                if source.is_symlink() or not stat.S_ISREG(source.stat().st_mode):
                    raise ValueError("Sorgente locale non regolare")
                if source.with_name(source.name + ".sha256").read_bytes() != expected_line:
                    raise ValueError("Checksum originale non corrispondente")
                try:
                    os.link(source, archive)
                except OSError:
                    shutil.copyfile(source, archive)
            else:
                if get_remote(policy["sourceUrl"] + ".sha256", len(expected_line)) != expected_line:
                    raise ValueError("Checksum remoto non corrispondente a quello autorizzato")
                with archive.open("xb") as stream:
                    get_remote(policy["sourceUrl"], policy["bytes"], stream)
                    stream.flush()
                    os.fsync(stream.fileno())
            archive_hash = digest(archive)
            if archive.stat().st_size != policy["bytes"] or archive_hash != policy["sha256"]:
                raise ValueError("Archivio non corrispondente: pubblicazione rifiutata")
            checksum = staging / (policy["filename"] + ".sha256")
            checksum.write_bytes(expected_line)
            for file in (archive, checksum):
                info = file.stat()
                records[file.name] = {
                    "bytes": info.st_size,
                    "sha256": archive_hash if file == archive else digest(file),
                    "mtimeNs": str(info.st_mtime_ns),
                }
        issued = int(clock())
        receipt = {
            "format": "sinergia-public-transfer-v1", "enabled": policy["enabled"],
            "issuedAt": issued, "expiresAt": issued + policy["ttlSeconds"],
            "files": records,
        }
        (staging / "receipt.json").write_text(json.dumps(receipt, indent=2) + "\n")
        staging.rename(output)
        return receipt
    finally:
        if staging.exists():
            shutil.rmtree(staging)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--policy", type=Path, default=HERE / "policy.json")
    parser.add_argument("--output", type=Path, default=OUTPUT)
    args = parser.parse_args()
    try:
        receipt = prepare(json.loads(args.policy.read_text()), args.output)
        print(json.dumps({
            "ready": True, "enabled": receipt["enabled"],
            "expiresAt": receipt["expiresAt"], "fileCount": len(receipt["files"]),
        }))
    except Exception as error:
        message = str(error) if isinstance(error, ValueError) else type(error).__name__
        print("Preparazione non completata: " + message)
        raise SystemExit(1)


if __name__ == "__main__":
    main()
