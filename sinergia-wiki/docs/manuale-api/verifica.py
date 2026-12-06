#!/usr/bin/env python3
"""Validazione documentale completa, offline e senza eseguire cURL."""
from pathlib import Path
from collections import Counter
import hashlib
import importlib.util
import json
import re
import shlex
import subprocess
import zipfile
import sys

import markdown
from bs4 import BeautifulSoup
import pymupdf
from openapi_spec_validator import validate_spec
from openapi_schema_validator import OAS30Validator

from genera import ROOT, WIKI, WORK, API, inventory

MANUAL = WIKI / "manuale-api-esterna-sinergia.md"
PDF = MANUAL.with_suffix(".pdf")
SPEC = WIKI / "sinergia-api.openapi.json"


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def load_module(path, name):
    loader = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(loader)
    loader.loader.exec_module(module)
    return module


def compact(text):
    return re.sub(r"\s+", "", text)


def run():
    failures, checks = [], {}
    spec = json.loads(SPEC.read_text())
    validate_spec(spec)  # Comprende risoluzione dei riferimenti OpenAPI.
    checks["openapi_validation"] = "openapi-spec-validator 0.7.2: PASS, OpenAPI 3.0.1"
    schemas = spec["components"]["schemas"]

    def resolved(schema):
        if "$ref" in schema:
            return resolved(schemas[schema["$ref"].split("/")[-1]])
        if "allOf" in schema:
            return {**schema, "allOf": [resolved(s) for s in schema["allOf"]]}
        return schema

    controllers = inventory(API / "controllers")
    operations = [(method, path, op) for path, methods in spec["paths"].items()
                  for method, op in methods.items()]
    pairs = {(r["method"], r["path"]) for r in controllers}
    if pairs != {(m, p) for m, p, _ in operations}:
        failures += ["Copertura controller/OpenAPI diversa"]
    if len({o["operationId"] for _, _, o in operations}) != len(operations):
        failures += ["operationId duplicati"]
    checks["coverage"] = {"controller_operations": len(controllers),
                          "openapi_operations": len(operations),
                          "paths": len(spec["paths"]),
                          "by_controller": dict(Counter(r["controller"] for r in controllers))}
    text = MANUAL.read_text()
    json_count = 0
    shell_count = 0
    for lang, block in re.findall(r"```([a-z]*)\n(.*?)\n```", text, re.S):
        if lang == "json":
            json.loads(block)
            json_count += 1
        elif lang in ("sh", "bash"):
            proc = subprocess.run(["bash", "-n"], input=block, text=True, capture_output=True)
            if proc.returncode:
                failures += ["Sintassi shell non valida: " + proc.stderr]
            shell_count += 1
    # JSON/cURL specifici allineati alla specifica, senza rete né effetti.
    for method, path, op in operations:
        oid = op["operationId"]
        if f"### {oid} —" not in text or op["x-curl-example"] not in text:
            failures += ["Scheda/cURL manuale mancanti: " + oid]
        public = method == "post" and path == "/v1/api/authenticate/login/"
        key = path.startswith("/v1/api/users/profiles/items/") or path == "/v1/api/hl7/postMessageHL7/"
        expected = [] if public else [{"BearerAuth": []}] + ([{"IntegrationKey": []}] if key else [])
        if op["security"] != expected:
            failures += ["Sicurezza non corretta: " + oid]
        row = next(r for r in controllers if (r["method"], r["path"]) == (method, path))
        declared = {p["name"]: p for p in op["parameters"]}
        for parameter in row["parameters"]:
            actual = declared.get(parameter["name"])
            if not actual or any(actual[f] != parameter[f] for f in ("in", "required", "schema")):
                failures += ["Parametro non coerente: " + oid + "/" + parameter["name"]]
        args = shlex.split(op["x-curl-example"].replace("\\\n", ""))
        if args[args.index("--request") + 1] != method.upper():
            failures += ["Metodo cURL discordante: " + oid]
        if "$BASE_URL" + path.replace("{entityType}", "documentoDemo") not in args:
            failures += ["URL cURL discordante: " + oid]
        curl_headers = {args[i+1].split(":", 1)[0].lower()
                        for i, arg in enumerate(args) if arg == "--header"}
        for p in row["parameters"]:
            if p["in"] == "header" and p["required"] and p["name"].lower() not in curl_headers:
                failures += ["Header cURL richiesto mancante: " + oid + "/" + p["name"]]
        for media, body in op.get("requestBody", {}).get("content", {}).items():
            if "example" in body:
                OAS30Validator(resolved(body["schema"])).validate(body["example"])
            if media == "application/json":
                payload = json.loads(args[args.index("--data-binary") + 1])
                if payload != body["example"]:
                    failures += ["JSON cURL discordante: " + oid]
            if media == "multipart/form-data" and row["multipart"]:
                payload = args[args.index("--form-string") + 1]
                OAS30Validator(body["schema"]["properties"]["dataItem"]).validate(payload.split("=", 1)[1])
                json.loads(payload.split("=", 1)[1])
        response = op["responses"]["200"]["content"].get("application/json")
        if response:
            OAS30Validator(resolved(response["schema"])).validate(response["example"])
    checks["examples"] = {"json_blocks_parsed": json_count,
                          "shell_blocks_syntax_checked": shell_count,
                          "operation_curls_checked": len(operations),
                          "request_response_examples_schema_checked": True,
                          "curl_executed": 0, "hl7_sent": 0,
                          "status": "Sintassi e forme valide; esempi illustrativi non eseguiti"}

    wiki = load_module(ROOT / "docs/wiki-riscrittura/verifica-wiki.py", "wiki_check")
    html = load_module(ROOT / "docs/wiki-riscrittura/genera-html.py", "html_check")
    count, mismatches = html.build(check=True)
    if mismatches:
        failures += ["HTML non sincronizzato: " + str(mismatches)]
    checks["markdown_html"] = {"pages_checked": count, "mismatches": mismatches}

    with pymupdf.open(PDF) as doc:
        page_texts = []
        used_fonts = set()
        bounds = []
        for page in doc:
            page_text = page.get_text()
            page_text = re.sub(r"Sinergia / CSA · API esterna 1\.9\.0 · Edizione 1\n\d+\n", "", page_text)
            page_texts.append(page_text)
            for block in page.get_text("dict")["blocks"]:
                for line in block.get("lines", []):
                    for span in line["spans"]:
                        used_fonts.add(span["font"])
                        x0, y0, x1, y1 = span["bbox"]
                        if x0 < 0 or y0 < 0 or x1 > page.rect.width + 0.5 or y1 > page.rect.height + 0.5:
                            bounds.append(page.number + 1)
        pdf_text = "\n".join(page_texts)
        if "source-sha256:" + digest(MANUAL) != doc.metadata["keywords"]:
            failures += ["PDF non sincronizzato col Markdown"]
        toc = doc.get_toc()
        _, _, headings, unclosed = wiki.markdown(text)
        for _, heading, anchor in headings:
            if heading.startswith("#"):
                continue
            clean = heading.replace("`", "").replace("**", "")
            if clean == "Manuale API esterna Sinergia / CSA":
                continue
            if compact(clean) not in compact(pdf_text):
                failures += ["Titolo mancante nel PDF: " + heading]
        for method, path, op in operations:
            if compact(method.upper() + " " + path) not in compact(pdf_text):
                failures += ["Percorso assente dal PDF: " + path]
            if not any(op["operationId"] + " —" in entry[1] for entry in toc):
                failures += ["Segnalibro operazione assente: " + op["operationId"]]
        # Verificare ogni riquadro, non solo un campione di endpoint.
        for _, block in re.findall(r"```([a-z]*)\n(.*?)\n```", text, re.S):
            if compact(block) not in compact(pdf_text):
                failures += ["Riquadro codice non integralmente estraibile nel PDF: " + block[:70]]
        if bounds:
            failures += ["Testo oltre bordo pagina PDF: " + str(sorted(set(bounds)))]
        if not all(font.startswith("DejaVu") for font in used_fonts):
            failures += ["Font testo PDF non previsti: " + str(used_fonts)]
        embedded = {}
        for page in doc:
            for font in page.get_fonts(full=True):
                if "DejaVu" in font[3]:
                    embedded[font[3]] = len(doc.extract_font(font[0])[3]) > 0
        if not embedded or not all(embedded.values()):
            failures += ["Font PDF non incorporati"]
        links = sum(len(p.get_links()) for p in doc)
        if not links:
            failures += ["PDF senza collegamenti"]
        if "Indice" not in doc[1].get_text() or not toc:
            failures += ["Indice o segnalibri PDF mancanti"]
        checks["pdf"] = {"pages": len(doc), "bookmarks": len(toc), "links": links,
                         "used_fonts": sorted(used_fonts), "embedded_fonts": embedded,
                         "out_of_page_spans": bounds, "source_sha256": digest(MANUAL),
                         "all_operation_paths_and_bookmarks": True,
                         "all_code_blocks_searchable": not any("Riquadro" in f for f in failures)}
        # Indice, schede con tabelle, multipart, JSON, HL7: campioni ripetibili.
        pages = {0, 1, len(doc) - 1}
        for oid in ["userLogin_1", "findPagedItemsByFilters", "uploadFileAndRunAction",
                    "downloadFile", "addItemCollaborators", "hl7"]:
            page_number = next(e[2] for e in toc if e[1].startswith(oid + " —"))
            pages.add(page_number - 1)
        target = WORK / "anteprime"
        target.mkdir(exist_ok=True)
        for i in sorted(pages):
            doc[i].get_pixmap(matrix=pymupdf.Matrix(1.25, 1.25)).save(target / f"pagina-{i+1:03d}.png")
        checks["pdf"]["visual_sample_pages"] = [p + 1 for p in sorted(pages)]
        # Foglio di contatto per ispezione diretta di tutti i campioni.
        from PIL import Image, ImageDraw
        thumbs = []
        for i in sorted(pages):
            image = Image.open(target / f"pagina-{i+1:03d}.png").convert("RGB")
            image.thumbnail((395, 565))
            thumbs.append((i + 1, image.copy()))
        contact = Image.new("RGB", (3 * 410, ((len(thumbs)+2)//3) * 600), "#dce5ec")
        draw = ImageDraw.Draw(contact)
        for n, (number, image) in enumerate(thumbs):
            x, y = n % 3 * 410, n // 3 * 600
            draw.text((x + 10, y + 5), f"Pagina {number}", fill="#20344a")
            contact.paste(image, (x + 7, y + 25))
        contact.save(target / "contatto.png")
        (WORK / "testo-pdf.txt").write_text(pdf_text)

    forbidden = re.compile(r"zoon|hndigee", re.I)
    for path in [MANUAL, MANUAL.with_suffix(".html"), SPEC]:
        if forbidden.search(path.read_text()):
            failures += ["Nomenclatura non canonica: " + path.name]
    if forbidden.search(pdf_text):
        failures += ["Nomenclatura non canonica nel PDF"]
    secrets = [
        r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----",
        r"\beyJ[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]+\.",
        r"\b(?:ghp_|glpat-)[A-Za-z0-9_-]{16,}",
        r"(?:postgres(?:ql)?|mongodb(?:\+srv)?)://[^/\s]+:[^@\s]+@",
    ]
    if any(re.search(p, text + SPEC.read_text() + pdf_text) for p in secrets):
        failures += ["Possibile materiale sensibile rilevato (valori non riportati)"]
    checks["publication_scan"] = {"canonical_names": True, "secret_patterns_checked": len(secrets),
                                  "note": "Rilevatori mirati e esempi creati sintetici; non letti env, registri o chiavi"}
    archive = ROOT / "docs/wiki-riscrittura/sinergia-wiki-pubblicabile.zip"
    with zipfile.ZipFile(archive) as z:
        for file in [MANUAL, MANUAL.with_suffix(".html"), PDF, SPEC]:
            if z.read(file.name) != file.read_bytes():
                failures += ["Archivio non sincronizzato: " + file.name]
        if any("OLD" in Path(n).parts for n in z.namelist()):
            failures += ["OLD incluso nel pacchetto"]
    wiki_result = json.loads((ROOT / "docs/wiki-riscrittura/esito-verifica.json").read_text())
    failures += wiki_result["failures"]
    checks["wiki"] = wiki_result
    # Fonti verificabili per edizione: solo digest, mai corpi di config sensibili.
    sources = sorted(set(
        list((API / "controllers").glob("*.java")) +
        list((API / "services").glob("*Impl.java")) +
        list((API / "security").glob("*.java")) +
        [API / p for p in ["config/SecurityConfig.java", "config/SwaggerConfig.java",
                          "config/ApiLimits.java", "filter/ApiLimitsFilter.java",
                          "exceptions/ExceptionHandling.java", "utils/RestTemplateB2B.java",
                          "utils/ExternalRestTemplate.java", "utils/ConstantsParameters.java",
                          "utils/ConstantsUrl.java"]] +
        list((ROOT / "sinergia-api/src/test/java").rglob("*.java")) +
        [ROOT / p for p in [
            "sinergia-api/pom.xml", "sinergia-api/src/main/resources/application.yml",
            "sinergia-utils/src/main/java/it/csa/sinergia/utils/model/UserAuthDTO.java",
            "sinergia-utils/src/main/java/it/csa/sinergia/utils/model/UserChangePasswordDTO.java",
            "sinergia-utils/src/main/java/it/csa/sinergia/utils/utils/ResultResponse.java",
            "sinergia-core/src/main/java/it/csa/sinergia/core/services/JcrEntityServiceImpl.java",
            "sinergia-core/src/main/java/it/csa/sinergia/core/services/AuthServiceImpl.java",
            "sinergia-core/src/main/java/it/csa/sinergia/core/services/UserServiceImpl.java",
            "sinergia-core/src/main/java/it/csa/sinergia/core/utils/ConstantsUrl.java",
            "sinergia-user-manager/src/main/java/it/csa/sinergia/user/manager/services/AuthServiceImpl.java",
            "sinergia-entity/src/main/java/it/csa/sinergia/entity/services/ItemServiceImpl.java",
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/infrastructure/rest/controller/wsimpl/ItemController.java",
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/infrastructure/rest/controller/wsimpl/FileController.java",
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/infrastructure/rest/controller/wsimpl/AssetController.java",
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/domain/service/ItemService.java",
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/domain/service/AssetService.java",
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/domain/service/NoteAndAttachmentService.java",
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/infrastructure/rest/data/request/search/SearchCriteriaDTO.java",
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/infrastructure/rest/data/response/wsimpl/SearchDTO.java",
            "sinergia-engine/src/main/java/it/csa/sinergia/engine/infrastructure/rest/data/response/search/SearchResults.java",
        ]] + list((ROOT / "sinergia-core/src/main/java/it/csa/sinergia/core/controllers").glob("*.java"))))
    (WORK / "fonti-correnti.json").write_text(json.dumps(
        {str(p.relative_to(ROOT)): digest(p) for p in sources}, indent=2) + "\n")
    checks["failures"] = failures
    (WORK / "esito-verifica.json").write_text(json.dumps(checks, ensure_ascii=False, indent=2) + "\n")
    matrix = json.loads((WORK / "matrice-copertura.json").read_text())
    rows = ["# Matrice controller → OpenAPI → manuale → esempi\n",
            "Copertura statica dei sorgenti correnti; non prova end-to-end. "
            "Tutti i cURL sono illustrativi e non eseguiti.\n",
            "| Controller | Metodo/percorso | operationId / scheda / cURL | Primo hop |",
            "|---|---|---|---|"]
    for row in matrix:
        rows.append(f"| {row['controller']} | `{row['method'].upper()} {row['path']}` "
                    f"| `{row['operationId']}`: presente in OpenAPI, manuale e x-curl-example "
                    f"| {row['downstream']['note']} |")
    (WORK / "matrice-copertura.md").write_text("\n".join(rows) + "\n")
    print(json.dumps({"operations": len(operations), "pages": checks["pdf"]["pages"],
                      "checks": "offline", "failures": failures}, ensure_ascii=False, indent=2))
    return bool(failures)


if __name__ == "__main__":
    sys.exit(run())