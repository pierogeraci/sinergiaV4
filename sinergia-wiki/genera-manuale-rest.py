#!/usr/bin/env python3
"""Generate the REST reference from the running API's OpenAPI document, without credentials."""
import json
import re
import sys
import urllib.request
from pathlib import Path

root = Path(__file__).resolve().parent
url = sys.argv[1] if len(sys.argv) > 1 else "http://127.0.0.1:8090/sinergia-api/v3/api-docs"
with urllib.request.urlopen(url, timeout=30) as response:
    spec = json.load(response)
spec["servers"] = [{"url": "/sinergia-api", "description": "Stessa origine del servizio API"}]
(root / "sinergia-api.openapi.json").write_text(json.dumps(spec, ensure_ascii=False, indent=2) + "\n")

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
              f"**Autenticazione:** {'pubblico (credenziali nel corpo)' if op.get('security') == [] else 'Bearer JWT; X-API-Key solo sulle rotte item/HL7 esplicitamente concesse'}.\n"]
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
print(f"Generati manuale e OpenAPI: {len(operations)} operazioni.")
