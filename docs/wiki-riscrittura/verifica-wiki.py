#!/usr/bin/env python3
"""Verifiche documentali offline e pacchetto selettivo; nessuno stack avviato."""
from pathlib import Path
from html.parser import HTMLParser
from urllib.parse import unquote, urlsplit
import argparse
import hashlib
import importlib.util
import json
import re
import subprocess
import sys
import zipfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
WIKI = ROOT / "sinergia-wiki"
WORK = ROOT / "docs/wiki-riscrittura"
BANNED = re.compile(r"zoon|hndigee", re.I)
ADDITIONAL_PDFS = {
    "analisi-bpmn-integrazione-sinergia.pdf",
    "manuale-client-api-collaudo-8-documenti.pdf",
    "manuale-notifiche.pdf",
    "manuale-sinergiadk.pdf",
    "manuale-workflow-sinergia.pdf",
}
JAVA_EXAMPLES = {
    "esempi-regole/InviaDocumentoPush.java",
    "esempi-regole/ProgettoInviaDatiRest.java",
    "esempi-regole/ProgettoLeggiMeteo.java",
    "esempi-regole/ValidaDateProgetto.java",
    "esempi-regole/api/ApiAllegaFileDocumento.java",
    "esempi-regole/api/ApiCreaDocumento.java",
    "esempi-regole/api/ApiLeggiDocumento.java",
    "esempi-regole/api/ApiScaricaFileDocumento.java",
}

# Matrice editoriale esplicita: gli identificatori originali sono confinati
# nel rapporto di lavoro, mai usati per confezionare il wiki.
DEST = {
    "home.md": ("README.md", "Indice unificato; struttura, avvisi e disponibilità delle fonti."),
    "Architettura-Complessiva-–-Big-Picture.md": ("architettura.md;componenti.md", "Flussi complessivi, database e immagine ricreata; niente attribuzioni/domìni non confermati."),
    "Architettura-Esagonale.md": ("architettura.md;sviluppo-test.md", "Ports/Adapters, ruoli dei layer, flusso e composizione."),
    "Architettura-Kubernetes-(AKS).md": ("installazione-ambienti.md;gitops.md", "Tutte le aree AKS, rete/VPN/pool/operator/porte/chart/bootstrap; dati snapshot distinti dallo stato attuale."),
    "Best-Practice-per-Estendere-ZoonEngine.md": ("sviluppo-test.md;persistenza.md", "Estensione REST, port esterno, sostituzione adapter, primitive Mongo e confini GridFS."),
    "Componenti-Principali-del-Sistema.md": ("componenti.md;architettura.md", "Servizi, UI, responsabilità e percorsi."),
    "CQRS-Light.md": ("architettura.md;modello-runtime.md", "Configurazione, documento e DTO filtrato; non event sourcing."),
    "Error-Handling-e-Domain-Exceptions.md": ("sviluppo-test.md", "Eccezioni, codici, i18n, status HTTP e payload; aggiunta validazione Item attuale."),
    "Event-Driven-Integration.md": ("eventi.md", "Unificato con handling/pubsub; envelope, store, listener, stati e affidabilità."),
    "Eventi-Applicativi-–-Handling-e-Pub/Sub-interno.md": ("eventi.md", "Entrambi i flussi publishAndPersist/publishEvent, dispatch sincrono/async e diagnosi."),
    "GitOps-&-Pipeline.md": ("gitops.md;installazione-ambienti.md", "Include YAML, template, tag, stage, variabili e secret; conflitti rules/tempi esplicitati."),
    "Governance-del-Branching-Model.md": ("gitops.md", "Feature/develop/release/main, tabella promozione, routing ambiente ed estensione cert."),
    "Integration-Test-Specification.md": ("sviluppo-test.md", "Tre basi container, RS/PRIMARY, realm/stub, copertura richiesta e test reali; niente test inventati."),
    "Janino-–-Runtime-Java-Engine.md": ("manuale-regole.md;manuale-sinergiadk.md", "Port/adapter, compilazione/reflection, metodi, risultato/errori e contesto."),
    "JBPM---Business-Central-Integration.md": ("workflow.md", "Unificato duplicato BC: Basic, /users, status 200, parsing e errori."),
    "JBPM-–-Business-Central-Integration.md": ("workflow.md", "Factory/cache/configurazioni BC e operazioni create/delete/list; slash URL."),
    "JBPM-–-Workflow-Engine-Integration.md": ("workflow.md;manuale-workflow-sinergia.html", "Client KIE, avvio/istanze/stati/task/nodi/immagini/catalogo e flussi."),
    "Keycloak---IDM-Integration.md": ("sicurezza-identita.md", "Factory/mapping, utenti/gruppi/ruoli, 201/400/409/404, BFS, reset temporaneo e errori."),
    "Kubernetes---Develop.md": ("installazione-ambienti.md", "Uso condiviso, servizi reali, ingress/port-forward, runner esterni; fully-running non dichiarato attuale."),
    "Linee-Guida-di-Sviluppo.md": ("sviluppo-test.md", "Layer, TxFacade, transazioni e eccezioni; linee guida vs dipendenze effettive."),
    "Linee-Guida-Mapping-DTO-Domain-Entity.md": ("sviluppo-test.md", "Mapper bidirezionali, DTO/documenti, validazione sintattica/semantica, mutabilità e audit."),
    "Local.md": ("installazione-ambienti.md", "Compose/manuale esterno, porte, rete, volume, healthcheck; RS obbligatorio dove transazionale."),
    "Manuale-Gestione-Regole.md": ("manuale-regole.md;manuale-sinergiadk.md;workflow.md", "Tutti i 18 capitoli, sette utilizzi, form/mapping, esempio validazione e varianti; stati funzionali corretti."),
    "Mappatura-Repository-e-Struttura-GitOps.md": ("gitops.md", "Tre categorie repo, tree canonico, config/secret e ruoli; host parametrizzati."),
    "Modello-di-Sicurezza-(Keycloak,-Gruppi,-Ruoli,-Profilazione).md": ("sicurezza-identita.md", "Fonte vuota: censita, nessun contenuto inferito. Il capitolo deriva dall'altra fonte e dai sorgenti."),
    "Modello-di-Sicurezza-(Keycloak,-Ruoli,-Profilazione).md": ("sicurezza-identita.md;identita-notifiche.md", "JWT/claim, identità, header/aspect, UI e KIE multi-tenant; limiti B2B chiariti."),
    "Mongock-–-Gestione-dei-dati-dati-di-configurazione.md": ("persistenza.md", "Accorpato con fonte Mongock; change/ordine/esecuzione/rollback e seed tecnici."),
    "Mongock-–-Gestione-dei-dati-di-configurazione.md": ("persistenza.md", "Database tecnico, tracking/lock, idempotenza e limite provisioning KIE."),
    "MongoDB-–-Entity-Management-Data.md": ("modello-entita.md;modello-runtime.md;persistenza.md", "2059 righe lette: campi aggregate/componenti/documenti, relazioni, versioni, ereditarietà e DTO; schemi corretti sui sorgenti."),
    "MongoDB-–-Gestione-dei-file-binari.md": ("file-gridfs.md", "FileModel, metadata, initialization/retry, CRUD, paging/count, versioni/restore/thumbnail/errori; implementazione update corretta."),
    "MongoDB-–-Gestione-della-persistenza.md": ("persistenza.md", "Adapter/port, tenant context finally, CRUD, update parziale, soft-delete, array e ricerca."),
    "MongoDB-–-Identity-Management-Data.md": ("sicurezza-identita.md;modello-runtime.md", "Collection/doc identità, embedded/references, gruppi/ruoli/profili/application role/gerarchia e relazioni."),
    "Onboarding-e-Gestione-dei-Microservizi.md": ("gitops.md", "Include Maven/NPM, manifest servizio, discovery Argo da verificare, naming e ciclo completo."),
    "Package-–-Application-Layer-(`it.hndigee.zoonengine.application`).md": ("sviluppo-test.md", "Input/output port, orchestrazione, mapper e facades; package canonico."),
    "Package-–-Config-(`it.hndigee.zoonengine.config`).md": ("sviluppo-test.md", "Composition root, bean, adapter e configurazione."),
    "Package-–-Domain-Layer-(`it.hndigee.zoonengine.domain`).md": ("sviluppo-test.md;modello-entita.md", "Entità/value object, servizi, eventi/eccezioni; purezza come obiettivo."),
    "Package-–-Infrastructure-Layer-(`it.hndigee.zoonengine.infrastructure`).md": ("sviluppo-test.md;componenti.md", "REST/persistence/IDM/workflow/Janino/events e mapper."),
    "Panoramica-Generale-del-Framework-Zoon.md": ("architettura.md;componenti.md", "Finalità low-code, interpretazione runtime e stack; attribuzione societaria non confermata non ripubblicata."),
    "Pattern-e-Principi-Usati.md": ("architettura.md;sviluppo-test.md;eventi.md", "Hexagonal, CQRS light, DI, mapper, eventi e port/adapter."),
    "Principi-Architetturali-e-Linee-Guida.md": ("architettura.md;sviluppo-test.md", "Separazione layer, gestione transazioni/exception/mapping e stato reale."),
    "Replica-di-un-Nuovo-Ambiente-(cert/prod).md": ("installazione-ambienti.md;gitops.md", "Cluster/identità/rete/Helm/GitOps/secret nuovi, Application e rules CI; niente copia dei dati."),
    "Tecnologie-e-Stack-Tecnologico.md": ("architettura.md;sviluppo-test.md;installazione-ambienti.md", "Tecnologie core/librerie/test/delivery e versioni dipendenti dai moduli."),
    "ZoonEngine-–-Concetti-Fondamentali-(Workflow,-Domain-Model,-Java-Runtime-Engine).md": ("modello-entita.md;modello-runtime.md;workflow.md;manuale-regole.md", "Concetti dominio/configurazione, workflow e Java dinamico; contratti ed effetti distinti."),
    "ZoonEngine-–-Overview.md": ("architettura.md;componenti.md", "Overview engine, dipendenze e API; evitare capitoli concorrenti."),
    "zoon-ref-architecture.png": ("assets/architettura-sinergia.svg;architettura.md", "Immagine ispezionata e ricreata; relazioni logiche senza logo/footer societario."),
    "README.md": ("README.md", "Indice corrente integrato con navigazione tematica unica."),
    "manuale-sinergiadk.md": ("manuale-sinergiadk.md;manuale-regole.md", "Tutte le firme SDK mantenute, esempi/cast corretti, assignTask/executeAction e test read-only chiariti."),
    "manuale-notifiche.md": ("manuale-notifiche.md;identita-notifiche.md", "Tutti i 14 capitoli mantenuti; identità SQL e key vuota corretti con contratto recente."),
    "identita-notifiche.md": ("identita-notifiche.md;manuale-notifiche.md", "Manuale recente preservato: JWT/current records, isolamento, SQL opzionale, upgrade e prove precedenti."),
    "cataloghi-applicazioni-engine.md": ("cataloghi-applicazioni-engine.md;componenti.md", "Manuale recente preservato: resolver, visibilità, app/tab/preferenze, errori e test precedenti."),
    "storico-attivita.md": ("storico-attivita.md", "Manuale recente preservato: proprietà verificata, isolamento, upgrade, paging/Riprova e prove precedenti."),
    "manuale-workflow-zoon.html": ("manuale-workflow-sinergia.html;workflow.md", "Tutti gli 11 capitoli HTML preservati, nome/imports/metadata canonici e riferimento REST incompleto corretto."),
}


def slug(title):
    text = re.sub(r"<[^>]*>", "", title).strip().lower()
    text = text.replace("`", "")
    text = re.sub(r"[^\w\- ]", "", text, flags=re.UNICODE)
    return text.replace(" ", "-")


class HTML(HTMLParser):
    def __init__(self):
        super().__init__()
        self.ids, self.links = set(), []
        self.duplicates = []

    def handle_starttag(self, tag, attrs):
        d = dict(attrs)
        if "id" in d:
            if d["id"] in self.ids:
                self.duplicates.append(d["id"])
            self.ids.add(d["id"])
        for key in ("href", "src"):
            if key in d:
                self.links.append(d[key])


def markdown(text):
    ids, links, headings, duplicates = set(), [], [], {}
    fenced = False
    fence_marker = None
    for number, line in enumerate(text.splitlines(), 1):
        fm = re.match(r"^\s*(`{3,}|~{3,})", line)
        if fm:
            if not fenced:
                fenced, fence_marker = True, fm[1][0]
            elif fm[1][0] == fence_marker:
                fenced = False
            continue
        if fenced:
            continue
        for explicit in re.finditer(r'<a\s+[^>]*id=["\']([^"\']+)["\']', line):
            ids.add(explicit[1])
        hm = re.match(r"^#{1,6}\s+(.+?)\s*#*$", line)
        if hm:
            title = hm[1]
            anchor = slug(title)
            count = duplicates.get(anchor, 0)
            duplicates[anchor] = count + 1
            if count:
                anchor += "-" + str(count)
            ids.add(anchor)
            headings.append((number, title, anchor))
        for match in re.finditer(r"!?\[[^\]]*\]\(([^)\n]+)\)", line):
            target = match[1].split(' "', 1)[0].strip("<>")
            links.append(target)
    return ids, links, headings, fenced


def published():
    return sorted(p for p in WIKI.rglob("*")
                  if p.is_file() and "OLD" not in p.relative_to(WIKI).parts
                  and p.name != "genera-manuale-rest.py")


def sha(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()

def source_key(source):
    # Due titoli sorgente contengono "/" e sono directory reali.
    relative = source.split("/OLD/", 1)[-1]
    return relative if relative in DEST else Path(source).name


def html_builder():
    spec = importlib.util.spec_from_file_location("sinergia_doc_html", WORK / "genera-html.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def validate():
    failures, summary = [], {}
    html_count, html_mismatches = html_builder().build(check=True)
    failures += ["HTML non sincronizzato: " + name for name in html_mismatches]
    baseline = json.loads((WORK / "fonti-baseline.json").read_text())
    archive = [x for x in baseline if "/OLD/" in x["source"]]
    actual = {str(p.relative_to(ROOT)) for p in (WIKI / "OLD").rglob("*") if p.is_file()}
    expected = {x["source"] for x in archive}
    if actual != expected:
        failures.append("Elenco archivio cambiato")
    for src in archive:
        p = ROOT / src["source"]
        if not p.is_file() or sha(p) != src["sha256"]:
            failures.append("Archivio modificato: " + src["source"])
    files = published()
    ids, links = {}, []
    md_headings = 0
    for p in files:
        rel = str(p.relative_to(WIKI))
        content = p.read_bytes()
        if p.suffix == ".pdf" and rel == "manuale-admin-sinergia.pdf":
            # Non cercare nel flusso compresso: leggere il testo e i metadati.
            # Il solo PDF ammesso è il manuale verificato, non PDF arbitrari.
            import pymupdf
            spec = importlib.util.spec_from_file_location(
                "admin_manual_check", ROOT / "docs/manuale-admin/verifica-manuale.py")
            checker = importlib.util.module_from_spec(spec)
            spec.loader.exec_module(checker)
            result = checker.pdf_check(checker.SOURCE.read_text())
            failures += ["PDF Admin: " + error for error in result["failures"]]
            with pymupdf.open(p) as pdf:
                text = "\n".join(page.get_text() for page in pdf)
                text += "\n".join(str(v) for v in pdf.metadata.values())
            page_ids, page_links = set(), []
        elif p.suffix == ".pdf" and rel == "manuale-api-esterna-sinergia.pdf":
            import pymupdf
            with pymupdf.open(p) as pdf:
                text = "\n".join(page.get_text() for page in pdf)
                text += "\n".join(str(v) for v in pdf.metadata.values())
            source = WIKI / "manuale-api-esterna-sinergia.md"
            if ("source-sha256:" + sha(source)) not in text:
                failures.append("PDF API esterna non sincronizzato con Markdown")
            page_ids, page_links = set(), []
        elif p.suffix == ".pdf" and rel == "manuale-regole.pdf":
            import pymupdf
            with pymupdf.open(p) as pdf:
                text = "\n".join(page.get_text() for page in pdf)
            source = WIKI / "manuale-regole.md"
            if ("source-sha256:" + sha(source)) not in text.replace("\n", ""):
                failures.append("PDF regole non sincronizzato con Markdown")
            page_ids, page_links = set(), []
        elif p.suffix == ".json" and rel == "sinergia-api.openapi.json":
            text = content.decode("utf-8")
            specification = json.loads(text)
            if not specification.get("openapi") or not isinstance(
                    specification.get("paths"), dict):
                failures.append("Specifica OpenAPI non valida: " + rel)
            page_ids, page_links = set(), []
        elif p.suffix == ".pdf" and rel in ADDITIONAL_PDFS:
            import pymupdf
            with pymupdf.open(p) as pdf:
                if pdf.page_count == 0:
                    failures.append("PDF senza pagine: " + rel)
                text = "\n".join(page.get_text() for page in pdf)
                text += "\n".join(str(v) for v in pdf.metadata.values())
            page_ids, page_links = set(), []
        elif p.suffix == ".png" and p.parent == WIKI / "assets" / "regressione-layout":
            from PIL import Image
            with Image.open(p) as image:
                if image.format != "PNG":
                    failures.append("Formato immagine inatteso: " + rel)
                image.verify()
            text = ""
            page_ids, page_links = set(), []
        elif rel in JAVA_EXAMPLES or p.suffix in {".md", ".html", ".svg"}:
            text = content.decode("utf-8")
            page_ids, page_links = set(), []
        else:
            failures.append("Asset non ispezionabile o file inatteso: " + rel)
            continue
        if BANNED.search(rel) or BANNED.search(text):
            failures.append("Nome o contenuto vietato: " + rel)
        if p.suffix == ".md":
            page_ids, page_links, headings, unclosed = markdown(text)
            md_headings += len(headings)
            if unclosed:
                failures.append("Blocco codice non chiuso: " + rel)
            if re.search(r"\[\[[^\]]+\]\]", text):
                failures.append("Link wiki-style residuo: " + rel)
        elif p.suffix in {".html", ".svg"}:
            parser = HTML()
            parser.feed(text)
            page_ids, page_links = parser.ids, parser.links
            if parser.duplicates:
                failures.append("ID HTML duplicati: " + rel)
            if p.suffix == ".svg":
                ET.fromstring(text)
        ids[p.resolve()] = page_ids
        links += [(p, target) for target in page_links]
        # Rilevatori mirati: segreti reali non vengono stampati nel report.
        patterns = [r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----",
                    r"\beyJ[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]+\.",
                    r"\bglpat-[A-Za-z0-9_-]{16,}",
                    r"(?:postgres(?:ql)?|mongodb(?:\+srv)?)://[^/\s]+:[^@\s]+@"]
        if any(re.search(pattern, text) for pattern in patterns):
            failures.append("Possibile segreto da esaminare: " + rel)
    checked = 0
    for page, target in links:
        url = urlsplit(target)
        if url.scheme or url.netloc:
            continue
        path = unquote(url.path)
        resolved = (page.parent / path).resolve() if path else page.resolve()
        if not resolved.is_relative_to(WIKI.resolve()) or "OLD" in resolved.relative_to(WIKI.resolve()).parts:
            failures.append(f"Link fuori perimetro: {page.name} -> {target}")
            continue
        if not resolved.exists():
            failures.append(f"Link assente: {page.name} -> {target}")
        elif url.fragment and unquote(url.fragment) not in ids.get(resolved, set()):
            failures.append(f"Ancora assente: {page.name} -> {target}")
        checked += 1
    unknown = [x["source"] for x in baseline if source_key(x["source"]) not in DEST]
    if unknown:
        failures.append("Fonti senza corrispondenza: " + ", ".join(unknown))
    for dest, _ in DEST.values():
        for name in dest.split(";"):
            if not (WIKI / name).is_file():
                failures.append("Destinazione matrice assente: " + name)
    summary.update(
        sources=len(baseline), archive_files=len(archive), archive_hashes_unchanged=not any(
            "Archivio" in f or "archivio" in f for f in failures),
        published_files=len(files), local_links_checked=checked,
        html_pages=html_count, html_synchronized=not html_mismatches,
        markdown_headings=md_headings, forbidden_matches=sum("vietato" in f for f in failures),
        failures=failures,
        verification="Documentale/offline; nessun test applicativo, deploy o database avviato")
    (WORK / "esito-verifica.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2) + "\n")
    (WORK / "manifest-pubblicabile.json").write_text(json.dumps([
        {"path": str(p.relative_to(WIKI)), "bytes": p.stat().st_size, "sha256": sha(p)}
        for p in files], ensure_ascii=False, indent=2) + "\n")
    return summary, baseline, files


def coverage(baseline):
    rows = [
        "# Inventario e matrice fonte → destinazione",
        "",
        "Documento di lavoro separato dal wiki pubblicato. Ogni file è censito",
        "con impronta originale; le intestazioni delle fonti testuali rendono",
        "espliciti i sottoargomenti da confrontare con i capitoli destinazione.",
        "Le righe sono corrispondenze editoriali, non test automatici di equivalenza",
        "semantica. La lettura integrale e l'accorpamento sono attività documentali.",
        "",
        "Fonti: 44 Markdown archivio (uno vuoto), una PNG, sei Markdown correnti,",
        "un HTML. I Markdown pubblicati sono stati riscritti per argomento;",
        "manuali recenti preservati e aggiornati dove contraddicevano i sorgenti.",
        "Tutti i capitoli e manuali correnti hanno anche una versione HTML",
        "generata dagli stessi Markdown; sincronizzazione controllata dal verificatore.",
        "",
        "## File per file",
    ]
    by_hash = {}
    for x in baseline:
        by_hash.setdefault(x["sha256"], []).append(x["source"])
    for n, x in enumerate(baseline, 1):
        name = source_key(x["source"])
        dest, note = DEST[name]
        rows += ["", f"### Fonte {n}: `{x['source']}`", "",
                 f"- Originale: {x['bytes']} byte; {x['lines']} righe; SHA-256 `{x['sha256']}`.",
                 "- Destinazioni: " + ", ".join(
                     f"[{d}](../../sinergia-wiki/{d})" for d in dest.split(";")) + ".",
                 "- Contenuto unico / accorpamento / incongruenza: " + note]
        rows.append("- Sezioni destinazione navigabili:")
        for destination in dest.split(";"):
            dp = WIKI / destination
            if dp.suffix == ".md":
                _, _, dh, _ = markdown(dp.read_text())
                for _, title, anchor in dh:
                    rows.append(f"  - [{title}](../../sinergia-wiki/{destination}#{anchor})")
            elif dp.suffix == ".html":
                hp = HTML()
                hp.feed(dp.read_text())
                for anchor in sorted(hp.ids):
                    rows.append(f"  - [{anchor}](../../sinergia-wiki/{destination}#{anchor})")
        exact = [s for s in by_hash[x["sha256"]] if s != x["source"]]
        rows.append("- Duplicati byte-identici: " + (", ".join(f"`{s}`" for s in exact) if exact else "nessuno") + ".")
        p = ROOT / x["source"]
        # Le fonti archivio sono sempre integre. I manuali correnti sono
        # aggiornati: lista headings della versione integrata, hash originale
        # conservato separatamente. Il README e l'HTML hanno destinazione nuova.
        if x["bytes"] == 0:
            rows.append("- Fonte vuota: censita senza aggiungere un contenuto attribuito alla fonte.")
        elif p.suffix == ".png":
            rows.append("- Lettura visuale: frontend, microservizi, motore e database; logo/footer non ripubblicati.")
        elif "/OLD/" in x["source"]:
            text = p.read_text()
            _, targets, headings, _ = markdown(text)
            rows.append("- Sezioni originali e destinazione tematica (numeri di riga dell'originale):")
            for line, title, _ in headings:
                rows.append(f"  - riga {line}: {title} → " + " / ".join(dest.split(";")))
            if not headings:
                rows.append("  - Testo senza intestazioni → capitolo destinazione completo.")
            rows.append(f"- Collegamenti originali rilevati: {len(targets)}; risolti tematicamente, senza collegare l'archivio.")
            flags = []
            if re.search(r"password|credential|secret|token|basic.auth", text, re.I):
                flags.append("credenziali/configurazioni sensibili menzionate: solo parametri nella riscrittura")
            if re.search(r"https?://|[\\w.-]+@|copyright|©", text, re.I):
                flags.append("URL/contatti/attribuzioni: non dichiarati correnti senza evidenza")
            rows.append("- Revisione dati sensibili/ambienti: " + ("; ".join(flags) if flags else "nessuna indicazione specifica") + ".")
        else:
            rows.append("- Manuale recente: contenuti/firme/procedure mantenuti; esiti precedenti marcati come non rieseguiti.")
    rows += ["", "## Lettura integrale e limiti",
             "", "Tutte le fonti testuali sono state lette integralmente, includendo le",
             "parti lunghe dello schema entità (2059 righe) e del manuale regole.",
             "L'immagine è stata ispezionata. Gli hash provano l'invarianza archivio,",
             "non l'accuratezza semantica: per le correzioni usare il rapporto tecnico.",
             "I titoli originali qui sono identificatori di lavoro, non nomi pubblicati.",
             "La fonte vuota non viene trattata come una specifica da completare.",
             ""]
    (WORK / "matrice-copertura.md").write_text("\n".join(rows), encoding="utf-8")


def package(files):
    output = WORK / "sinergia-wiki-pubblicabile.zip"
    with zipfile.ZipFile(output, "w", compression=zipfile.ZIP_DEFLATED) as z:
        for p in files:
            z.write(p, str(p.relative_to(WIKI)))
    with zipfile.ZipFile(output) as z:
        assert all("OLD" not in Path(n).parts and not BANNED.search(n) for n in z.namelist())
        assert len(z.namelist()) == len(files)
    return output


def self_test():
    ids, links, heads, bad = markdown("# Titolo\n\n[link](a.md#b)\n```java\n# non titolo\n```\n")
    assert ids == {"titolo"} and links == ["a.md#b"] and len(heads) == 1 and not bad
    assert markdown("```java\n")[3]
    assert slug("Replica cert/prod") == "replica-certprod"
    assert BANNED.search("PREFIXZooNSuffix")
    h = HTML()
    h.feed('<h2 id="a">A</h2><a href="#a">Vai</a>')
    assert h.ids == {"a"} and h.links == ["#a"]
    assert "concetti" in markdown('<a id="concetti"></a>\n\n## Concetti')[0]
    assert html_builder().rewrite_link("persistenza.md#ricerca") == "persistenza.html#ricerca"
    assert html_builder().rewrite_link("README.md") == "index.html"
    assert html_builder().rewrite_link("https://example.test/a.md") == "https://example.test/a.md"


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--package", action="store_true")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.package:
        if (WIKI / "manuale-admin-sinergia.md").is_file():
            subprocess.run([sys.executable, str(
                ROOT / "docs/manuale-admin/genera-pdf.py")], check=True)
        html_builder().build()
    if args.self_test:
        self_test()
    result, sources, pub = validate()
    coverage(sources)
    print(json.dumps(result, ensure_ascii=False, indent=2))
    if result["failures"]:
        raise SystemExit(1)
    if args.package:
        print("Pacchetto: " + str(package(pub).relative_to(ROOT)))