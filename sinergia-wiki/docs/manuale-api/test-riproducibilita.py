#!/usr/bin/env python3
"""Rigenera solo documenti, confronta gli hash e registra il risultato."""
from pathlib import Path
import hashlib
import json
import subprocess
import sys

WORK = Path(__file__).resolve().parent
ROOT = WORK.parents[1]
FILES = [
    ROOT / "sinergia-wiki/manuale-api-esterna-sinergia.md",
    ROOT / "sinergia-wiki/sinergia-api.openapi.json",
    ROOT / "sinergia-wiki/manuale-api-esterna-sinergia.pdf",
]


def hashes():
    return {p.name: hashlib.sha256(p.read_bytes()).hexdigest() for p in FILES}


before = hashes()
for script in ["genera.py", "genera-pdf.py"]:
    subprocess.run([sys.executable, str(WORK / script)], cwd=ROOT, check=True)
after = hashes()
result = {
    "markdown_openapi_identical": all(before[p.name] == after[p.name] for p in FILES[:2]),
    "pdf_identical": before[FILES[2].name] == after[FILES[2].name],
    "pdf_sha256": after[FILES[2].name],
    "hashes": after,
    "note": "Stessi input, font DejaVu e librerie; nessun servizio o esempio eseguito.",
}
(WORK / "esito-riproducibilita.json").write_text(
    json.dumps(result, ensure_ascii=False, indent=2) + "\n")
if before != after:
    raise SystemExit("La rigenerazione non ha prodotto gli stessi byte.")
print("Riproducibilità Markdown/OpenAPI/PDF: hash identici.")