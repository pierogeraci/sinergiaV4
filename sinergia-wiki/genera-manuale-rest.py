#!/usr/bin/env python3
"""Référence offline dalla specifica editoriale, senza sovrascriverla."""
import json
import re
import sys
from pathlib import Path

root = Path(__file__).resolve().parent
if len(sys.argv) > 1:
    raise SystemExit("Il catalogo usa soltanto la specifica editoriale locale; "
                     "rigenerarla con docs/manuale-api/genera.py, non con export runtime.")
spec = json.loads((root / "sinergia-api.openapi.json").read_text())

def clean(value):
    return re.sub(r"\s+", " ", re.sub("<[^>]+>", "", str(value))).replace("|", "\\|").strip()

def schema_text(schema):
    if "$ref" in schema:
        return schema["$ref"].split("/")[-1]
    if schema.get("type") == "array":
        return "array di " + schema_text(schema.get("items", {}))
    return schema.get("type", "oggetto dinamico") + ("/" + schema["format"] if "format" in schema else "")

intro = (root / "api-esterna-guida.md").read_text()
lines = [intro, "\n## Catalogo completo delle operazioni\n",
         "Riferimento generato dalla specifica del servizio. I percorsi sotto sono relativi a `/sinergia-api`.\n",
         "Gli errori HTTP downstream mantengono lo status con un codice stabile, senza esporre il corpo interno. "
         "Timeout e limiti sono descritti in [Limiti ed errori](api-esterna-limiti.md). "
         "`Object` o schema generico non implica accettazione di qualsiasi payload.\n"]
operations = []
for path, methods in spec["paths"].items():
    for method, operation in methods.items():
        if method in {"get", "post", "put", "delete", "patch", "head", "options"}:
            operations.append((operation.get("tags", ["Altro"])[0], path, method, operation))
group = None
for tag, path, method, op in sorted(operations, key=lambda row: (row[0], row[1], row[2])):
    if tag != group:
        group = tag
        lines.append(f"\n### {tag}\n")
    lines += [f"\n#### `{method.upper()} {path}`\n", clean(op.get("description", op.get("summary", ""))) + "\n",
              f"**Identificativo OpenAPI:** `{op['operationId']}`. "
              f"**Autenticazione:** {'pubblico (credenziali nel corpo)' if op.get('security') == [] else 'Bearer JWT oppure X-API-Key provisionata' if len(op.get('security', [])) == 2 else 'solo Bearer JWT'}.\n"]
    params = op.get("parameters", [])
    if params:
        lines += ["| Parametro | Posizione | Obbligatorio | Tipo | Descrizione |",
                  "|---|---|---|---|---|"]
        for p in params:
            lines.append(f"| `{p['name']}` | {p['in']} | {'sì' if p.get('required') else 'no'} | "
                         f"{schema_text(p.get('schema', {}))} | {clean(p.get('description', ''))} |")
    else:
        lines.append("Nessun parametro specifico dichiarato.")
    body = op.get("requestBody")
    if body:
        lines.append("\n**Corpo:** " + ("obbligatorio" if body.get("required") else "facoltativo") + ".")
        for media, content in body.get("content", {}).items():
            lines.append(f"- `{media}`: {schema_text(content.get('schema', {}))}.")
            for name, prop in content.get("schema", {}).get("properties", {}).items():
                lines.append(f"  - `{name}`: {schema_text(prop)}.")
    lines.append("\n**Risposte dichiarate:**")
    for code, response in op.get("responses", {}).items():
        content = "; ".join(f"{media}: {schema_text(c.get('schema', {}))}"
                            for media, c in response.get("content", {}).items())
        lines.append(f"- **{code}** — {clean(response.get('description', ''))}" + (f" ({content})" if content else ""))
lines.append("\n## Modelli dichiarati\n")
for name, schema in spec.get("components", {}).get("schemas", {}).items():
    lines += [f"\n### {name}\n", "| Campo | Tipo | Obbligatorio |", "|---|---|---|"]
    for field, prop in schema.get("properties", {}).items():
        lines.append(f"| `{field}` | {schema_text(prop)} | {'sì' if field in schema.get('required', []) else 'non dichiarato'} |")
lines.append(f"\nTotale: **{len(operations)} operazioni** su **{len(spec['paths'])} percorsi**.\n")
(root / "manuale-servizi-rest.md").write_text("\n".join(lines))
print(f"Generato riferimento offline: {len(operations)} operazioni; OpenAPI invariata.")
