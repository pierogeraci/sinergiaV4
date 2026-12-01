#!/usr/bin/env python3
"""Download the approved bundle in bounded ranges; publish only after SHA256."""
import argparse
import hashlib
import os
from pathlib import Path
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request

FILENAME = "sinergia-client-workspace.zip"
EXPECTED_BYTES = 2279281800
EXPECTED_SHA256 = "810ec4ebf8212fe6ec6b87a1c7ace9ed7c96b5fd6c962e3e5b202d71da78bf16"
CHUNK = 16 << 20


def https_url(url):
    parts = urllib.parse.urlsplit(url)
    if parts.scheme != "https" or not parts.hostname or parts.username or parts.password or parts.fragment:
        raise ValueError("URL HTTPS obbligatorio, senza credenziali")


def download(archive_url, checksum_url, destination, *, expected_size=EXPECTED_BYTES,
             expected_sha=EXPECTED_SHA256, chunk_size=CHUNK,
             opener=urllib.request.urlopen, pause=time.sleep):
    https_url(archive_url)
    https_url(checksum_url)
    destination = Path(destination)
    if destination.exists() or destination.is_symlink():
        raise ValueError("Destinazione già esistente: nessun file sovrascritto")
    with opener(urllib.request.Request(checksum_url, headers={"Accept-Encoding": "identity"}), timeout=60) as response:
        https_url(response.geturl())
        if response.status != 200:
            raise ValueError("Checksum non disponibile")
        checksum = response.read(4097)
    if checksum != (expected_sha + "  " + FILENAME + "\n").encode("ascii"):
        raise ValueError("Checksum remoto diverso da quello approvato")
    destination.parent.mkdir(parents=True, exist_ok=True)
    fd, temporary = tempfile.mkstemp(prefix=destination.name + ".", suffix=".part", dir=destination.parent)
    partial = Path(temporary)
    try:
        with os.fdopen(fd, "wb") as output:
            offset = 0
            while offset < expected_size:
                end = min(expected_size - 1, offset + chunk_size - 1)
                for attempt in range(3):
                    output.seek(offset)
                    output.truncate()
                    request = urllib.request.Request(archive_url, headers={
                        "Range": f"bytes={offset}-{end}", "Accept-Encoding": "identity",
                    })
                    try:
                        with opener(request, timeout=120) as response:
                            https_url(response.geturl())
                            if (response.status != 206 or response.headers.get("Content-Range") !=
                                    f"bytes {offset}-{end}/{expected_size}"):
                                raise ValueError("Risposta Range inattesa")
                            read = 0
                            while block := response.read(min(1 << 20, end - offset + 2 - read)):
                                read += len(block)
                                if read > end - offset + 1:
                                    raise ValueError("Risposta oltre l'intervallo richiesto")
                                output.write(block)
                            if read != end - offset + 1:
                                raise OSError("Intervallo incompleto")
                        break
                    except (OSError, urllib.error.URLError) as error:
                        if isinstance(error, urllib.error.HTTPError) and 400 <= error.code < 500 and error.code != 429:
                            raise ValueError(f"Download non disponibile: HTTP {error.code}") from None
                        if attempt == 2:
                            raise ValueError("Download interrotto dopo tre tentativi") from None
                        pause(2 ** attempt)
                offset = end + 1
            output.flush()
            os.fsync(output.fileno())
        result = hashlib.sha256()
        with partial.open("rb") as source:
            for block in iter(lambda: source.read(1 << 20), b""):
                result.update(block)
        if partial.stat().st_size != expected_size or result.hexdigest() != expected_sha:
            raise ValueError("Integrità errata: file finale non pubblicato")
        # Same-directory hard link is atomic and refuses an existing destination.
        os.link(partial, destination)
        return destination
    finally:
        partial.unlink(missing_ok=True)


def ignore_outputs():
    for name in (".gitignore", ".replitignore"):
        file = Path(name)
        if file.is_symlink():
            raise ValueError("File di esclusione non regolare")
        text = file.read_text() if file.exists() else ""
        if "/generated-artifacts/" not in text.splitlines():
            with file.open("a") as stream:
                stream.write("\n/generated-artifacts/\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive_url")
    parser.add_argument("--checksum-url")
    parser.add_argument("--output", type=Path, default=Path("generated-artifacts") / FILENAME)
    args = parser.parse_args()
    try:
        https_url(args.archive_url)
        args.output.resolve().relative_to((Path.cwd() / "generated-artifacts").resolve())
        ignore_outputs()
        file = download(args.archive_url, args.checksum_url or args.archive_url + ".sha256", args.output)
        print(f"Download verificato e disponibile: {file}")
    except Exception as error:
        message = str(error) if isinstance(error, ValueError) else type(error).__name__
        print("Download non completato: " + message)
        raise SystemExit(1)


if __name__ == "__main__":
    main()
