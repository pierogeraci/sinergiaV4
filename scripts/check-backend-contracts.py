#!/usr/bin/env python3
"""Source-level guard for the shared step-5 wire contracts (no database access)."""
from pathlib import Path
import re
from importlib.util import spec_from_file_location, module_from_spec

root = Path(__file__).resolve().parents[1]
spec = spec_from_file_location("contracts", root / "scripts/rename-backend-contracts.py")
contracts = module_from_spec(spec)
spec.loader.exec_module(contracts)
count = 0
sources = (p for module in contracts.BACKENDS + ["sinergia-admin-ui", "sinergia-client-ui"]
           for p in (root / module.replace("zoon-", "sinergia-") / "src").rglob("*"))
for p in sources:
    if not p.is_file() or p.suffix not in (".java", ".ts", ".html", ".json", ".yaml", ".yml"):
        continue
    if "test" in p.parts or ".spec." in p.name:
        continue
    content = p.read_text()
    for old in contracts.FIELDS:
        assert old not in content, f"Old wire field {old}: {p}"
    for old in contracts.COLLECTIONS:
        assert not re.search(r"""["']""" + old + r"""["']""", content), f"Old collection/database: {p}"
    assert not re.search(r"""["']Zoon\w*(Created|Updated|Deleted)["']""", content), f"Old event type: {p}"
    assert "api/zoon" not in content, f"Old API route: {p}"
    count += 1

engine = root / "sinergia-engine/src/main/java/it/csa/sinergia/engine/infrastructure/rest/controller"
admin = root / "sinergia-admin-ui/src/app"
pattern = r"api/sinergia[a-z]+"
server_routes = set()
ui_routes = set()
for p in engine.rglob("*.java"):
    server_routes.update(re.findall(pattern, p.read_text()))
for p in admin.rglob("*.ts"):
    ui_routes.update(re.findall(pattern, p.read_text()))
assert ui_routes, "Missing Admin API references"
assert ui_routes <= server_routes, f"Admin routes without controller: {ui_routes - server_routes}"
print(f"PASS: {count} source/config files; {len(ui_routes)} renamed Admin route prefixes match backend controllers.")