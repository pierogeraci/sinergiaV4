#!/usr/bin/env python3
"""Restore exact, operator-recovered KJARs from workspace cache into Maven.

This never changes an existing nonempty artifact with different content.
"""
import os
from pathlib import Path
import sys
import tempfile
import xml.etree.ElementTree as ET
import zipfile


def restore(source: Path, repository: Path) -> int:
    if not source.exists():
        return 0
    planned = []
    ns = {"m": "http://maven.apache.org/POM/4.0.0"}
    for pom in sorted(source.rglob("*.pom")):
        root = ET.fromstring(pom.read_bytes())
        group, artifact, version = [
            root.findtext("m:" + field, namespaces=ns)
            for field in ("groupId", "artifactId", "version")
        ]
        if not all((group, artifact, version)):
            raise ValueError("Recovered Maven coordinates are incomplete")
        relative = Path(*group.split(".")) / artifact / version / f"{artifact}-{version}.pom"
        if pom.relative_to(source) != relative:
            raise ValueError("Recovered Maven coordinates do not match the cache path")
        jar = pom.with_suffix(".jar")
        with zipfile.ZipFile(jar) as archive:
            if archive.testzip() is not None or "META-INF/kmodule.xml" not in archive.namelist():
                raise ValueError("Invalid recovered KJAR")
        for item in (pom, jar):
            target = repository / item.relative_to(source)
            content = item.read_bytes()
            if target.exists() and target.stat().st_size and target.read_bytes() != content:
                raise ValueError(f"Existing Maven artifact differs: {item.name}")
            planned.append((target, content))
    restored = 0
    for target, content in planned:
        if target.exists() and target.read_bytes() == content:
            continue
        target.parent.mkdir(parents=True, exist_ok=True)
        handle, temporary = tempfile.mkstemp(prefix=".recovered-", dir=target.parent)
        try:
            with os.fdopen(handle, "wb") as stream:
                stream.write(content)
            os.replace(temporary, target)
        finally:
            if os.path.exists(temporary):
                os.unlink(temporary)
        restored += 1
    return restored


if __name__ == "__main__":
    try:
        count = restore(Path(sys.argv[1]), Path(sys.argv[2]))
        if count:
            print(f"Ripristinati {count} artefatti Maven dalla cache del workspace")
    except Exception as error:
        print(f"Ripristino KJAR interrotto: {error}", file=sys.stderr)
        sys.exit(1)
