#!/usr/bin/env python3
"""Rapporto leggibile dagli esiti documentali correnti."""
import hashlib
import json
from pathlib import Path

import markdown

WORK = Path(__file__).resolve().parent
ROOT = WORK.parents[1]


def build():
    check = json.loads((WORK / "esito-verifica.json").read_text())
    if check["failures"]:
        raise SystemExit("Non pubblicare un rapporto positivo con controlli falliti.")
    evidence = json.loads((WORK / "ispezione-visiva.json").read_text())
    source = ROOT / "sinergia-wiki/manuale-api-esterna-sinergia.md"
    pdf = source.with_suffix(".pdf")
    spec = ROOT / "sinergia-wiki/sinergia-api.openapi.json"
    if evidence["pdf_sha256"] != hashlib.sha256(pdf.read_bytes()).hexdigest():
        raise SystemExit("Ispezione visiva relativa a un PDF diverso.")
    reproducibility = json.loads((WORK / "esito-riproducibilita.json").read_text())
    if (reproducibility["pdf_sha256"] != evidence["pdf_sha256"] or
            not reproducibility["pdf_identical"] or
            not reproducibility["markdown_openapi_identical"]):
        raise SystemExit("Riproducibilità non attestata per la consegna corrente.")
    summary = check["coverage"]
    examples = check["examples"]
    pdf_checks = check["pdf"]
    lines = [
        "# Rapporto di verifica — Manuale API esterna Sinergia / CSA",
        "",
        "Edizione 1 · 4 ottobre 2026 · sinergia-api **1.9.0** · contratto `/v1/api`.",
        "",
        "## Esito e ambito",
        "",
        "**PASS dei controlli documentali offline. Non è un collaudo "
        "end-to-end dell'installazione né una certificazione dell'esposizione Internet.**",
        "",
        "Il lavoro ha confrontato i quattro controller pubblicati, le implementazioni "
        "dei servizi API, filtri JWT/API key e limiti, trasporto ed eccezioni, DTO, "
        "test esistenti e gli hop applicativi pertinenti di Core, Entity, Engine e "
        "User Manager. Il manifest `fonti-correnti.json` conserva percorso e SHA-256 "
        "delle fonti verificate, senza estrarre registri, chiavi o configurazioni segrete. "
        "La versione è quella del POM, non una versione dedotta da un servizio avviato.",
        "",
        "Nessuna modifica al comportamento runtime, autenticazione, DTO, quote, Swagger "
        "runtime o infrastruttura. Nessun avvio dello stack/database, provisioning, "
        "deploy, invio HL7 o richiesta mutativa. Il materiale archiviato è invariato.",
        "",
        "## Copertura e prove eseguite",
        "",
        "| Controllo | Esito |",
        "|---|---|",
        f"| Controller → OpenAPI → schede → cURL | {summary['controller_operations']} "
        f"operazioni, {summary['paths']} percorsi; conteggio ricalcolato dai sorgenti |",
        "| Distribuzione | Authentication 5; User Manager 14; Item Manager 37; HL7 1 |",
        "| Validazione OpenAPI | openapi-spec-validator 0.7.2, OpenAPI 3.0.1; "
        "riferimenti risolti, operationId univoci, schemi degli esempi controllati |",
        "| Sicurezza per operazione | Solo POST login pubblico; tutte le altre Bearer; "
        "alternativa X-API-Key solo item/HL7 e subordinata a provisioning esatto |",
        "| Parametri | Nomi/posizione/obbligatorietà/tipo confrontati con firme; "
        "header impliciti e differenze primo hop rilevati senza ipotizzare alias |",
        f"| Esempi | {examples['json_blocks_parsed']} blocchi JSON parsati; "
        f"{examples['shell_blocks_syntax_checked']} blocchi shell verificati con bash -n; "
        f"{examples['operation_curls_checked']} cURL allineati a metodo, URL, header "
        "obbligatori, JSON, requestBody e media type OpenAPI |",
        f"| Markdown/HTML | {check['markdown_html']['pages_checked']} pagine sincronizzate "
        "con la procedura wiki; stessi contenuti, non riassunti distinti |",
        "| Terminologia e riservatezza | Nomenclatura Sinergia/CSA senza nomi precedenti "
        "nelle pubblicazioni; rilevatori mirati per JWT, private key, token di accesso "
        "e URL con credenziali; esempi sintetici. Nessun registro reale ispezionato |",
        "| Archivio wiki | PDF, Markdown, HTML e OpenAPI attuali inclusi con identici "
        "byte; strumenti esclusi; nessun file dell'archivio storico incluso/modificato |",
        "| Riproducibilità | Rigenerazioni Markdown/OpenAPI e PDF con hash identici "
        "sugli stessi sorgenti/font/librerie; HTML confrontato dal generatore |",
        "",
        "**Sono test documentali eseguiti**, non semplici dichiarazioni: il comando "
        "`verifica.py` termina con exit code non zero su divergenze; gli esiti strutturati "
        "sono in `esito-verifica.json`. Le suite Java di sicurezza, confine e HL7 "
        "sono state consultate staticamente; **non sono state rieseguite** in questo lavoro. "
        "In particolare, un test di upload su controller di prova non certifica il "
        "binding del controller applicativo reale.",
        "",
        "## Controlli PDF",
        "",
        f"- {pdf_checks['pages']} pagine A4, copertina con edizione/data/versione verificata, "
        "indice con numeri pagina e collegamenti interni.",
        f"- {pdf_checks['bookmarks']} segnalibri e {pdf_checks['links']} collegamenti; "
        "tutte le 57 operazioni presenti come testo e segnalibri.",
        "- Font effettivamente usati: DejaVu Sans, Sans Bold e Sans Mono, tutti incorporati.",
        "- Testo selezionabile/ricercabile; tutti i blocchi di codice integralmente "
        "estraibili anche con a capo visivo; zero span oltre il bordo delle pagine.",
        "- Digest del Markdown incluso nei metadati e confrontato; PDF/HTML non sono "
        "sintesi alternative del manuale.",
        "- Ispezione visiva: " + ", ".join(map(str, evidence["pages_reviewed"])) + ".",
        "- Campioni: copertina, indice, login, ricerca, tabella collaboratori, "
        "multipart, download e HL7; righe lunghe JSON/cURL osservate anche nelle pagine "
        "successive alle intestazioni.",
        "- Esito visivo: " + evidence["outcome"],
        "",
        "## Divergenze e limiti del contratto esistente",
        "",
        "Il manuale documenta il prodotto attuale, non sostituisce le chiamate "
        "esterne con rotte interne e non promette che i flussi incompatibili funzionino.",
        "",
        "1. Molte operazioni item inoltrano nomi legacy al Core, che richiede "
        "itemId/collectionName/assetId e altri identificativi correnti. Aggiungere "
        "header interni nel cURL non risolve un adapter API che non li inoltra.",
        "2. Il cambio persistente del profilo inoltra jcrUUID, ma Core richiede itemId; "
        "x-profile-id seleziona il contesto della richiesta e ne verifica la proprietà, "
        "non prova scrittura della preferenza.",
        "3. POST ricerca manca di collectionName nel primo hop. GET/DELETE/count "
        "delegano al percorso paged dove Core dichiara solo POST. Il controller Engine "
        "corrente restituisce List<ItemDTO>; SearchResults interno e SearchDTO legacy "
        "non sono risposte equivalenti né prova di un cursore searchId.",
        "4. Ricerca di riferimenti: Entity invia POST mentre Engine dichiara GET; "
        "filtri e searchKey non sono consumati dal controller Engine corrente. "
        "Download multiplo: Entity usa entityId ma Engine richiede entityIds.",
        "5. Tre upload espongono @RequestBody MultipartFile: -F è diagnostico, "
        "non un binding standard dimostrato. Il multipart combinato è diverso: "
        "dataItem è JSON nel campo testuale e file la parte binaria; upload e azione "
        "non sono atomici.",
        "6. Logout legacy non revoca JWT stateless e può fallire senza sessione online; "
        "controllo token non rinnova scadenza. confirmPassword non è confrontato "
        "nel ramo locale del cambio password.",
        "7. Swagger runtime non è stato modificato: la specifica offline ha sicurezza "
        "corretta per operazione, l'export runtime grezzo può divergere. Solo UI "
        "disabilitata in prod non dimostra blocco di /v3/api-docs; la pubblicazione "
        "rimane responsabilità della configurazione reale.",
        "8. Quote socket/IP e concorrenza sono locali per istanza, non per cliente "
        "distribuito. Retry di scritture/HL7 possono duplicare effetti; un timeout "
        "non prova annullamento remoto. HL7 restituisce ACK AA/AE/AR dentro HTTP 200; "
        "MLLP non autenticato è disabilitato, non un'alternativa disponibile.",
        "9. La sanitizzazione del trasporto downstream non equivale a sanitizzazione "
        "universale delle eccezioni locali. Gli status non sono attribuiti a ogni "
        "rotta indistintamente; errori fuori controller/connettore possono avere "
        "formato nativo.",
        "",
        "La matrice completa sotto distingue compatibilità del **solo primo hop** "
        "da funzionamento end-to-end. Nessun esito positivo della matrice equivale "
        "a una prova operativa. I modelli dinamici sono esempi della configurazione "
        "fittizia documentoDemo, non schemi universali.",
        "",
        "## Riproduzione",
        "",
        "Usare i comandi in `docs/manuale-api/README.md`, Python 3.13, dipendenze "
        "fissate e font DejaVu. `genera-manuale-rest.py` usa esclusivamente la specifica "
        "editoriale locale e non la sovrascrive con un export runtime. Le fonti "
        "editoriali e gli strumenti rendono riproducibile il pacchetto senza servizi.",
        "",
        "## Impronte della consegna",
        "",
        "| File | SHA-256 |",
        "|---|---|",
    ]
    for file in (source, pdf, spec):
        lines.append("| " + file.name + " | `" + hashlib.sha256(file.read_bytes()).hexdigest() + "` |")
    lines += ["", (WORK / "matrice-copertura.md").read_text().replace(
        "# Matrice controller", "## Matrice controller", 1)]
    content = "\n".join(lines) + "\n"
    (WORK / "rapporto-verifica.md").write_text(content)
    body = markdown.markdown(content, extensions=["tables", "fenced_code", "toc"])
    (WORK / "rapporto-verifica.html").write_text(
        '<!doctype html><html lang="it"><head><meta charset="utf-8">'
        '<meta name="viewport" content="width=device-width,initial-scale=1">'
        '<title>Rapporto verifica API esterna Sinergia</title><style>'
        'body{margin:32px auto;padding:0 24px;max-width:1200px;'
        'font:16px/1.65 system-ui,sans-serif;color:#20344a}'
        'h1,h2{color:#24618b}h2{margin-top:36px}'
        'table{border-collapse:collapse;width:100%;font-size:14px;margin:20px 0}'
        'td,th{border:1px solid #dce5ec;padding:10px;text-align:left;vertical-align:top}'
        'th{background:#edf3f8}td,p,li{overflow-wrap:anywhere}'
        'code{font-size:.9em}pre{white-space:pre-wrap}'
        '@media print{body{margin:0;font-size:11px}h2{break-after:avoid}}'
        '</style></head><body>' + body + '</body></html>\n')
    print("Rapporto Markdown/HTML generato dagli esiti correnti.")


if __name__ == "__main__":
    build()