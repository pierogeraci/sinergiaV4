#!/usr/bin/env python3
"""Static step-4 guard; excludes database fixtures and historical material."""
from pathlib import Path
import re
import zipfile
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
modules = ["sinergia-utils", "sinergia-api", "sinergia-client", "sinergia-configurator",
           "sinergia-core", "sinergia-engine", "sinergia-entity", "sinergia-user-manager",
           "log-manager", "communicator"]
ns = {"m": "http://maven.apache.org/POM/4.0.0"}
count = 0
for module in modules:
    folder = root / module
    pom = ET.parse(folder / "pom.xml").getroot()
    assert pom.find("m:groupId", ns).text.startswith("it.csa.sinergia"), module
    if module.startswith("zoon-"):
        assert pom.find("m:artifactId", ns).text == module.replace("zoon-", "sinergia-"), module
    for dep in pom.findall("m:dependencies/m:dependency", ns):
        artifact = dep.find("m:artifactId", ns).text
        assert artifact != "sinergia-utils", module
        if artifact == "sinergia-utils":
            assert dep.find("m:groupId", ns).text == "it.csa.sinergia.utils"
    for kind in ("main", "test"):
        source = folder / "src" / kind / "java"
        for p in source.rglob("*.java"):
            text = p.read_text()
            declaration = re.search(r"(?m)^\s*package\s+([\w.]+)\s*;", text)
            assert declaration, p
            package = declaration.group(1)
            assert package.startswith("it.csa.sinergia."), p
            assert p.relative_to(source).parent.as_posix() == package.replace(".", "/"), p
            assert "it.hndigee.zoon" not in text, p
            assert "Zoon" not in p.stem, p
            count += 1
    jars = list((folder / "target").glob("*.jar"))
    assert jars, f"Missing build: {module}"
    for jar in jars:
        with zipfile.ZipFile(jar) as archive:
            entries = archive.namelist()
            assert not any("it/hndigee/" in e for e in entries), jar
            assert any("it/csa/sinergia/" in e for e in entries), jar
print(f"PASS: {count} Java source paths, 10 Maven modules and built JAR namespaces.")