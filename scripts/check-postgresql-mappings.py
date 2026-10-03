#!/usr/bin/env python3
"""Read-only comparison of live new-install columns and Java mappings."""
from pathlib import Path
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

if len(sys.argv) != 5:
    sys.exit("Usage: check-postgresql-mappings.py HOST PORT DATABASE USER")
host, port, database, user = sys.argv[1:]
rows = subprocess.check_output([
    "psql", "-X", "-h", host, "-p", port, "-d", database, "-U", user,
    "-Atc", "SELECT table_schema||'.'||table_name||'.'||column_name FROM information_schema.columns"
], text=True).splitlines()
columns = set(rows)
root = Path(__file__).resolve().parents[1]
checked = 0
missing = []
for module in ("sinergia-client", "sinergia-user-manager", "sinergia-entity",
               "sinergia-configurator", "log-manager", "communicator"):
    base = root / module / "src/main"
    changelog = base / "resources/liquibase/changelog/db.changelog-master.xml"
    for node in ET.parse(changelog).iter():
        if node.tag.endswith("sqlFile"):
            assert (changelog.parent / node.attrib["path"]).resolve().is_file()
    for path in (base / "java").rglob("*.java"):
        text = path.read_text()
        table = re.search(r'@Table\s*\(\s*name\s*=\s*"([^"]+)"', text)
        if not table:
            continue
        schema = module.replace("zoon-", "sinergia-").replace("-", "_")
        if module == "sinergia-client":
            schema = "sinergia_user_manager"
        explicit = re.search(r'@Table\([^)]*schema\s*=\s*"([^"]+)"', text, re.S)
        if explicit:
            schema = explicit[1]
        for col in re.findall(r'@Column\s*\(\s*name\s*=\s*"([^"]+)"', text):
            checked += 1
            key = f"{schema}.{table[1]}.{col}"
            if key not in columns:
                missing.append(key)
assert not missing, f"Missing mapped columns: {missing}"
print(f"PASS: {checked} explicitly named JPA columns and canonical changelog references")