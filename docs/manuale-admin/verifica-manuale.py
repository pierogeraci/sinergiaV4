#!/usr/bin/env python3
"""Copertura nominale, PDF e sorgenti; non dichiara collaudi applicativi."""
from pathlib import Path
import argparse
import hashlib
import importlib.util
import json
import re
import unicodedata
from bs4 import BeautifulSoup
import markdown
import pymupdf

ROOT = Path(__file__).resolve().parents[2]
WORK = Path(__file__).resolve().parent
WIKI = ROOT / "sinergia-wiki"
SOURCE = WIKI / "manuale-admin-sinergia.md"
PDF = SOURCE.with_suffix(".pdf")
ENGINE = Path("sinergia-engine/src/main/java/it/csa/sinergia/engine")
ADMIN = Path("sinergia-admin-ui/src/app/modules")
CHAPTERS = [
    "1 Architettura della soluzione", "2 Gestione utenti",
    "3 Gestione ruolo applicativo", "4 Gestione organigramma",
    "5 Manuale SinergiaSDK", "6 Gestione regole",
    "7 Gestione eventi e notifiche", "8 Gestione entità",
    "8.1 Gestione proprietà", "8.2 Gestione contenuti",
    "8.3 Gestione permessi", "8.4 Gestione azioni", "8.5 Gestione Job",
    "8.6 Gestione policy", "8.7 Gestione layout", "8.8 Gestione workflow",
    "9 Manuale workflow Sinergia con esempi",
]
FORMS = {
    "widget-user-form": ("organization-chart", "2"),
    "widget-application-role-form": ("organization-chart", "3"),
    "widget-group-form": ("organization-chart", "4"),
    "widget-role-form": ("organization-chart", "4"),
    "widget-profile-form": ("organization-chart", "4"),
    "widget-rules-form": ("client", "6"),
    "widget-entity-form": ("entity-manage", "8"),
    "widget-property-form": ("entity-manage", "8.1"),
    "widget-structured-property-form": ("entity-manage", "8.1"),
    "widget-contents-form": ("entity-manage", "8.2"),
    "widget-permissions-form": ("entity-manage", "8.3"),
    "widget-actions-form": ("entity-manage", "8.4"),
    "widget-job-form": ("entity-manage", "8.5"),
    "widget-policies-form": ("entity-manage", "8.6"),
    "widget-layout-form": ("entity-manage", "8.7"),
    "widget-workflow-form": ("entity-manage", "8.8"),
}
MODELS = {
    "UserModel": "2", "SinergiaApplicationRole": "3", "GroupModel": "4",
    "RoleModel": "4", "SinergiaProfileModel": "4", "Rule": "6",
    "SinergiaEntity": "8", "SinergiaProperty": "8.1", "Reference": "8.1",
    "SinergiaStructuredProperty": "8.1", "SinergiaContent": "8.2",
    "Component": "8.3", "SinergiaAction": "8.4", "SinergiaJob": "8.5",
    "SinergiaPolicy": "8.6", "SinergiaAce": "8.6", "SinergiaLayout": "8.7",
    "SinergiaAccordion": "8.7", "SinergiaAccordionComponent": "8.7",
    "SinergiaWorkflow": "8.8", "SinergiaProcess": "8.8", "SinergiaNode": "8.8",
}
# Audit e identificativi non sono campi da editare. Sono spiegati
# nell'introduzione del catalogo tecnico e nelle singole schede.
AUDIT = {"creationUser", "creationDate", "modificationUser", "modificationDate"}
ALIASES = {
    "label": "label", "placeholder": "placeholder",
    "parent": "parentId", "parentKey": "parentId",
    "roleKey": "roleKey", "userKey": "userId",
    "keycloakId": "keycloakId",
    "readableComponents": "readableComponent",
}


def norm(text):
    return re.sub(r"\s+", " ", unicodedata.normalize("NFKC", text)).strip()


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def sections(text):
    found = {}
    matches = list(re.finditer(r"^#{2,3} ([\d.]+) (.+)$", text, re.M))
    for index, match in enumerate(matches):
        end = matches[index + 1].start() if index + 1 < len(matches) else len(text)
        found[match[1]] = text[match.start():end]
    return found


def inventory(text):
    chapters = sections(text)
    rows, sources, missing = [], {}, []

    def read(path):
        absolute = ROOT / path
        value = absolute.read_text(encoding="utf-8")
        sources[str(path)] = {"sha256": sha(absolute), "lines": len(value.splitlines())}
        return value

    def row(chapter, kind, token, path, line):
        body = chapters[chapter]
        alias = ALIASES.get(token, token)
        covered = bool(re.search(re.escape(alias), body, re.I))
        if token in AUDIT:
            covered = "audit" in body.lower() or "modifica" in body.lower()
        if token == "id":
            covered = "id" in body.lower()
        if not covered:
            missing.append(f"{chapter} · {kind} · {token}")
        rows.append((chapter, kind, token, str(path), line, covered))

    for name, (module, chapter) in FORMS.items():
        base = ADMIN / module / "components" / name
        p = base / f"{name}.component.html"
        t = read(p)
        for token in sorted(set(re.findall(r'formControlName="([^"]+)"', t))):
            line = next(i for i, value in enumerate(t.splitlines(), 1)
                        if f'formControlName="{token}"' in value)
            row(chapter, "controllo HTML", token, p, line)
        p = base / f"{name}.component.ts"
        t = read(p)
        for group in re.finditer(r"this\.(?:_fb|fb)\.group\(\{(.*?)\}\)", t, re.S):
            for match in re.finditer(r"^\s*(\w+):", group[1], re.M):
                row(chapter, "form/controllo tecnico", match[1], p,
                    t[:group.start()+match.start()].count("\n")+1)
    for name, chapter in MODELS.items():
        p = ENGINE / "domain/model" / f"{name}.java"
        t = read(p)
        for m in re.finditer(r"private\s+(?:[\w<>?,. ]+)\s+(\w+)\s*;", t):
            row(chapter, "campo modello", m[1], p, t[:m.start()].count("\n")+1)
    # DTO dei componenti (non gli altri endpoint o le classi storiche).
    for name, chapter in MODELS.items():
        p = ENGINE / "infrastructure/rest/data/request/admin" / f"{name}DTO.java"
        if not (ROOT / p).is_file():
            continue
        t = read(p)
        for m in re.finditer(r"private\s+(?:[\w<>?,. ]+)\s+(\w+)\s*;", t):
            row(chapter, "campo DTO", m[1], p, t[:m.start()].count("\n")+1)
    p = ENGINE / "application/outputport/SinergiaSDK.java"
    t = read(p)
    signatures = re.findall(r"^\s+((?:Item|boolean|void|Object|UserModel|SinergiaProfileModel|"
                            r"String|GroupModel|RoleModel|SinergiaApplicationRole|List<Item>)"
                            r"\s+\w+\([^;]+?\)(?:\s+throws[^;]+)?);", t, re.M)
    for signature in signatures:
        short = signature.split(" throws ")[0]
        covered = norm(short) in norm(chapters["5"])
        token = signature.split("(", 1)[0].strip()
        if not covered:
            missing.append("5 · firma SDK · " + short)
        rows.append(("5", "firma SDK", signature, str(p),
                     t[:t.index(signature)].count("\n")+1, covered))
    for name, chapter in [("SinergiaPrincipalType", "8.6"),
                           ("SinergiaPolicySourceType", "8.6")]:
        p = ENGINE / "domain/model" / f"{name}.java"
        t = read(p)
        for m in re.finditer(r"^\s+([A-Z_]+)\(", t, re.M):
            row(chapter, "enum", m[1], p, t[:m.start()].count("\n")+1)
    # Evidenze dei comportamenti; non finte righe di "copertura" per token.
    extra = [
        "domain/service/SinergiaSDKImpl.java", "domain/service/SinergiaSDKService.java",
        "domain/service/SinergiaPolicyService.java", "domain/service/ItemService.java",
        "domain/service/ItemSaveService.java", "domain/service/ItemTitleService.java",
        "domain/service/ItemValidationService.java", "domain/service/ActionService.java",
        "application/mapper/ReferenceMapper.java", "application/mapper/SinergiaPropertyMapper.java",
        "infrastructure/codengine/JaninoCodeEngine.java",
        "infrastructure/codengine/ReadOnlySinergiaSDKProxy.java",
        "infrastructure/codengine/utils/ConstCodeEngine.java",
    ]
    for path in extra:
        read(ENGINE / path)
    for p in sorted((ROOT / ENGINE / "infrastructure/changelog").glob(
            "AssociationConfiguration*Setup.java")):
        read(p.relative_to(ROOT))
    for module, filename in [
        ("organization-chart", "organization-chart-routing.module.ts"),
        ("entity-manage", "entity-manage-routing.module.ts")]:
        read(ADMIN / module / filename)
    for filename in ["architettura", "sicurezza-identita", "modello-entita",
                     "modello-runtime", "manuale-sinergiadk", "manuale-regole",
                     "eventi", "manuale-notifiche", "workflow", "manuale-workflow-sinergia"]:
        read(Path("sinergia-wiki") / f"{filename}.md")
    read(Path("docs/contratto-rinomina-sinergia.md"))
    return rows, sources, missing, signatures


def write_matrix(rows, sources):
    out = [
        "# Matrice di copertura del manuale Admin",
        "",
        "Documento di lavoro separato dal materiale pubblicabile. Generato dai",
        "form HTML/TS, modelli, DTO e interfaccia SDK correnti. La presenza del",
        "nome nel capitolo è un controllo nominale, non una prova di correttezza",
        "semantica, completezza narrativa o comportamento applicativo.",
        "I campi tecnici/audit sono spiegati come tali, non promossi a controlli UI.",
        "",
        "| Capitolo | Tipo | Campo / firma | Fonte corrente | Copertura nominale |",
        "|---|---|---|---|---|",
    ]
    for chapter, kind, token, path, line, covered in rows:
        out.append(f"| {chapter} | {kind} | `{token}` | "
                   f"[{Path(path).name}:{line}](../../{path}#L{line}) | "
                   f"{'presente' if covered else 'MANCANTE'} |")
    out += ["", "## Impronte delle fonti correnti", "",
            "Le impronte rendono riconoscibile lo snapshot analizzato; non",
            "provano che ogni parola sia stata revisionata. Non modificano OLD.", ""]
    for path, entry in sorted(sources.items()):
        out.append(f"- `{path}`: {entry['lines']} righe; SHA-256 `{entry['sha256']}`.")
    (WORK / "matrice-copertura.md").write_text("\n".join(out)+"\n", encoding="utf-8")
    (WORK / "fonti-correnti.json").write_text(json.dumps(sources, ensure_ascii=False,
                                                     indent=2)+"\n")


def pdf_check(text, render=False):
    failures = []
    doc = pymupdf.open(PDF)
    if doc.metadata.get("keywords") != "source-sha256:" + sha(SOURCE):
        failures.append("PDF non sincronizzato con l'impronta del Markdown")
    if doc.embfile_count():
        failures.append("Allegati incorporati inattesi")
    toc = doc.get_toc()
    expected = [h.lower() for h in CHAPTERS]
    if [entry[1].lower() for entry in toc] != expected:
        failures.append("Segnalibri o ordine capitoli non coincidenti")
    pages_text = "\n".join(page.get_text(clip=pymupdf.Rect(
        0, 0, page.rect.width, page.rect.height-45)) for page in doc)
    if re.search(r"zoon|hndigee", pages_text, re.I):
        failures.append("Nome vietato nel testo PDF")
    # Ogni paragrafo, cella, voce e linea codice è confrontato con il PDF.
    fragment = BeautifulSoup(markdown.markdown(text, extensions=[
        "tables", "fenced_code", "sane_lists"]), "html.parser")
    all_text = norm(pages_text)
    for node in fragment.select("p,li,td,th,h2,h3,h4"):
        if node.find("img") or node.find("a", href="manuale-admin-sinergia.pdf"):
            continue
        value = norm(node.get_text())
        if value and value not in all_text:
            failures.append("Testo non ritrovato nel PDF: " + value[:100])
    for pre in fragment.find_all("pre"):
        for line in pre.get_text().splitlines():
            if norm(line) and norm(line) not in all_text:
                failures.append("Linea codice non ritrovata: " + line[:100])
    fonts = {}
    outside = []
    for index, page in enumerate(doc):
        for xref, _, fonttype, base, _, _ in page.get_fonts(full=False):
            if fonttype in ("Type1",):
                # Helvetica predefinito non usato: la risorsa può esistere nel PDF.
                continue
            name, ext, kind, data = doc.extract_font(xref)
            fonts[base] = bool(data)
        for word in page.get_text("words"):
            if word[0] < 44 or word[2] > page.rect.width - 44 or word[1] < 38 \
                    or word[3] > page.rect.height - 15:
                outside.append({"page": index+1, "word": word[4],
                                "bbox": list(word[:4])})
    if not fonts or not all(fonts.values()):
        failures.append("Font di testo non incorporato")
    if outside:
        failures.append(f"{len(outside)} parole fuori area sicura")
    links = sum(len(page.get_links()) for page in doc)
    if links < len(CHAPTERS):
        failures.append("Collegamenti dell'indice insufficienti")
    selected = sorted(set([0, 1, doc.page_count-1] +
                          [entry[2]-1 for entry in toc] +
                          [index for index, page in enumerate(doc)
                           if page.get_drawings() and
                           ("Schema concettuale" in page.get_text() or
                            "Componenti e flussi" in page.get_text())]))
    if render:
        dest = WORK / "anteprime"
        dest.mkdir(exist_ok=True)
        # Pagine singole ad alta risoluzione + contatti da leggere per capitolo.
        for index in selected:
            doc[index].get_pixmap(matrix=pymupdf.Matrix(1.3, 1.3)).save(
                dest / f"pagina-{index+1:03}.png")
    return {
        "pages": len(doc), "bookmarks": toc, "links": links,
        "fonts_embedded": fonts, "text_characters": len(pages_text),
        "outside_safe_area": outside, "rendered_pages": [i+1 for i in selected],
        "failures": failures,
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--render", action="store_true")
    args = parser.parse_args()
    text = SOURCE.read_text()
    rows, sources, missing, signatures = inventory(text)
    write_matrix(rows, sources)
    actual = re.findall(r"^#{2,3} (.+)$", text, re.M)
    failures = list(missing)
    if [h.lower() for h in actual] != [h.lower() for h in CHAPTERS]:
        failures.append("Ordine e numerazione Markdown non conformi")
    result = pdf_check(text, args.render)
    failures.extend(result["failures"])
    result.update(
        markdown_sha256=sha(SOURCE), pdf_sha256=sha(PDF),
        inventory_rows=len(rows), current_sources=len(sources),
        sdk_signatures=len(signatures), missing_coverage=missing,
        failures=failures,
        verification="Statica/documentale. Nessun backend, DB o invio; "
                     "copertura nominale distinta da revisione semantica.")
    (WORK / "esito-verifica.json").write_text(json.dumps(result, ensure_ascii=False,
                                                      indent=2)+"\n")
    print(json.dumps({k: v for k, v in result.items()
                      if k not in ("bookmarks", "outside_safe_area")},
                     ensure_ascii=False, indent=2))
    raise SystemExit(bool(failures))


if __name__ == "__main__":
    main()