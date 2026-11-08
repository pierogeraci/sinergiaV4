#!/usr/bin/env python3
"""Rename build artifacts without changing service routes or data contracts."""
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
modules = ["zoon-api", "zoon-client", "zoon-configurator", "zoon-core",
           "zoon-engine", "zoon-entity", "zoon-user-manager"]
for module in modules:
    p = root / module / "pom.xml"
    text = p.read_text()
    for tag in ("artifactId", "name", "description", "finalName"):
        text = re.sub(rf"(<{tag}>)([^<]*)(</{tag}>)",
                      lambda m: m[1] + m[2].replace(module, module.replace("zoon-", "sinergia-")) + m[3],
                      text)
    p.write_text(text)

# Only literal artifact filenames. Existing service directories, context paths,
# legacy snapshots and external addresses are not distribution artifacts.
for base in ("scripts", "zoon-infra"):
    for p in (root / base).rglob("*"):
        if not p.is_file() or p.suffix not in (".sh", ".ps1", ".bat", ".cmd"):
            continue
        if any(x in ("backups", "snapshots", "node_modules", "target") for x in p.parts):
            continue
        before = p.read_text()
        after = re.sub(
            r"zoon-(api|client|configurator|core|engine|entity|user-manager)(-[^\s/\"']*\.jar)",
            r"sinergia-\1\2", before)
        if after != before:
            p.write_text(after)