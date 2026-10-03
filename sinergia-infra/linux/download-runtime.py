#!/usr/bin/env python3
"""Download verified vendor distributions; produce a reproducible release lock."""
import argparse
import hashlib
import json
from pathlib import Path
import urllib.request

OPENJDK24 = "https://download.java.net/java/GA/jdk24.0.2/fdc5d0102fe0414db21410ad5834341f/12/GPL/openjdk-24.0.2_linux-x64_bin.tar.gz"
JBOSS = "https://repository.jboss.org/nexus/repository/public"
FIXED = {
    "jdk24.tar.gz": OPENJDK24,
    "wildfly.tar.gz": f"{JBOSS}/org/wildfly/wildfly-dist/26.1.3.Final/wildfly-dist-26.1.3.Final.tar.gz",
    "kie-server.war": f"{JBOSS}/org/kie/server/kie-server/7.74.1.Final/kie-server-7.74.1.Final-ee8.war",
    "business-central.war": f"{JBOSS}/org/kie/business-central/7.74.1.Final/business-central-7.74.1.Final-wildfly23.war",
}


def fetch(url):
    with urllib.request.urlopen(url, timeout=120) as response:
        return response.read()


def sha(path, algorithm="sha256"):
    h = hashlib.new(algorithm)
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def resolve_java11():
    query = ("https://api.azul.com/metadata/v1/zulu/packages/"
             "?java_version=11&os=linux&arch=x86&hw_bitness=64&archive_type=tar.gz"
             "&java_package_type=jdk&release_status=ga&availability_types=CA&latest=true")
    candidates = json.loads(fetch(query))
    chosen = next(x for x in candidates if "-ca-jdk" in x["name"]
                  and x["name"].endswith("-linux_x64.tar.gz"))
    info = json.loads(fetch("https://api.azul.com/metadata/v1/zulu/packages/"
                           + chosen["package_uuid"] + "/"))
    return chosen["download_url"], info["sha256_hash"]


def download(directory, toolchains_only=False):
    directory.mkdir(parents=True, exist_ok=True)
    lockfile = directory / "runtime-lock.json"
    lock = json.loads(lockfile.read_text()) if lockfile.exists() else {}
    wanted = ["jdk11.tar.gz", "jdk24.tar.gz"] if toolchains_only else ["jdk11.tar.gz", *FIXED]
    for name in wanted:
        dest = directory / name
        if name in lock:
            record = lock[name]
            if dest.exists() and sha(dest) == record["sha256"]:
                print(f"Verified cache: {name}", flush=True)
                continue
            url, expected, algorithm = record["url"], record["sha256"], "sha256"
        elif name == "jdk11.tar.gz":
            url, expected = resolve_java11()
            algorithm = "sha256"
        else:
            url = FIXED[name]
            algorithm = "sha256" if name == "jdk24.tar.gz" else "sha1"
            expected = fetch(url + "." + algorithm).decode().strip().split()[0]
        print(f"Downloading {name}", flush=True)
        partial = directory / (name + ".partial")
        with urllib.request.urlopen(url, timeout=120) as response, partial.open("wb") as out:
            while chunk := response.read(1024 * 1024):
                out.write(chunk)
        if sha(partial, algorithm) != expected:
            partial.unlink()
            raise RuntimeError(f"Vendor checksum mismatch: {name}")
        partial.rename(dest)
        lock[name] = {"url": url, "sha256": sha(dest), "vendorChecksum": algorithm}
        lockfile.write_text(json.dumps(lock, indent=2) + "\n")
    return lock


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("directory", type=Path)
    parser.add_argument("--toolchains-only", action="store_true")
    args = parser.parse_args()
    download(args.directory, args.toolchains_only)