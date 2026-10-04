#!/usr/bin/env python3
"""Costruzione offline: controller + contenuto editoriale -> OpenAPI e manuale.

Non avvia servizi, non legge registri/chiavi e non esegue gli esempi.
L'export runtime non è una fonte editoriale e non sovrascrive questa specifica.
"""
from pathlib import Path
import hashlib
import json
import re
import shlex
import subprocess
import sys

from contratto import DETAILS, VALUES, PARAMETERS, HL7

ROOT = Path(__file__).resolve().parents[2]
WIKI = ROOT / "sinergia-wiki"
WORK = Path(__file__).resolve().parent
API = ROOT / "sinergia-api/src/main/java/it/csa/sinergia/api"
METHODS = {"get", "post", "put", "delete"}


def inventory(directory):
    """Parser ristretto alle firme correnti; fail-closed su nuove annotazioni."""
    rows = []
    constant_file = directory.parent / "utils/ConstantsParameters.java"
    constants = dict(re.findall(r'\bString (\w+)\s*=\s*"([^"]+)"',
                               constant_file.read_text())) if constant_file.exists() else {}
    for source in sorted(directory.glob("*Controller.java")):
        text = source.read_text()
        base = re.search(r'@RequestMapping\("([^"]+)"\)', text)
        if not base:
            continue
        mappings = list(re.finditer(
            r'@(Get|Post|Put|Delete)Mapping\((.*?)\)\s*', text, re.S))
        for i, match in enumerate(mappings):
            section = text[match.end():mappings[i+1].start() if i+1 < len(mappings) else len(text)]
            signature = re.search(r'public ResponseEntity<.*?>\s+(\w+)\((.*?)\)\s*(?:throws[^{]+)?\{',
                                  section, re.S)
            if not signature:
                raise ValueError(f"Firma non analizzabile: {source.name}")
            route = re.search(r'"([^"]+)"', match[2])
            if not route:
                raise ValueError("Mapping non letterale")
            name, args = signature.groups()
            params = []
            for p in re.finditer(
                    r'@(RequestHeader|PathVariable)(?:\((.*?)\))?\s*(String|Boolean)\s+(\w+)', args, re.S):
                annotation = p[2] or ""
                explicit = re.search(r'"([^"]+)"', annotation)
                reference = re.search(r'ConstantsParameters\.(\w+)', annotation)
                pn = explicit[1] if explicit else constants[reference[1]] if reference else p[4]
                params.append({"name": pn, "in": "header" if p[1] == "RequestHeader" else "path",
                               "required": "required = false" not in annotation and
                                           "defaultValue" not in annotation,
                               "schema": {"type": "boolean" if p[3] == "Boolean" else "string"}})
            declared = len(re.findall(r'@(RequestHeader|PathVariable)\b', args))
            if declared != len(params):
                raise ValueError(f"Parametri non coperti: {source.name}::{name}")
            body = re.search(r'@RequestBody(?:\([^)]*\))?\s*(\w+)\s+(\w+)', args)
            call = re.search(r'service\.(\w+)\(', section[signature.end():])
            rows.append({"controller": source.name, "java": name,
                         "method": match[1].lower(), "path": base[1] + route[1],
                         "parameters": params, "bodyType": body[1] if body else None,
                         "multipart": "MULTIPART_FORM_DATA_VALUE" in match[2],
                         "service": call[1] if call else None})
    return rows


def downstream(row):
    """Confronto primo hop API -> Core, senza presumere alias di header."""
    if row["path"].endswith("/authenticate/login/") or row["java"] == "userLogin":
        return {"note": "Engine identità; nessuna chiamata applicativa Core."}
    svc = {"AuthenticationController.java": "AuthServiceImpl.java",
           "UserManagerController.java": "UserServiceImpl.java",
           "ItemManagerController.java": "ItemServiceImpl.java",
           "HL7Controller.java": "HL7ServiceImpl.java"}[row["controller"]]
    text = (API / "services" / svc).read_text()
    fn = re.search(r'public \w+(?:<[^>]+>)? ' + re.escape(row["service"] or "") +
                   r'\([^)]*\)\s*(?:throws[^{]+)?\{(.*?)(?=\n    @Override|\n    private |\Z)', text, re.S)
    if not fn:
        raise ValueError(f"Servizio non risolto: {row}")
    call = re.search(r'restTemplate\.(get|post|put|delete)ForObject\(ConstantsUrl.Core.(\w+)', fn[1])
    if not call:
        return {"note": "Nessuna delega Core risolta"}
    urls = (API / "utils/ConstantsUrl.java").read_text()
    path = re.search(r'\b' + re.escape(call[2]) + r' = new Core\("([^"]+)"\)', urls)
    if not path:
        raise ValueError("URL non risolto")
    route = "/" + path[1]
    core = inventory(ROOT / "sinergia-core/src/main/java/it/csa/sinergia/core/controllers")
    target = next((r for r in core if r["method"] == call[1] and r["path"] == route), None)
    result = {"method": call[1].upper(), "path": "/sinergia-core" + route,
              "constant": call[2]}
    if target is None:
        other = [r["method"].upper() for r in core if r["path"] == route]
        result["note"] = ("Metodo non dichiarato dal Core (dichiarato: " + ", ".join(other) + ")."
                          if other else "Percorso non dichiarato dal Core corrente.")
        return result
    constants = dict(re.findall(r'String (\w+)\s*=\s*"([^"]+)"',
                               (API / "utils/ConstantsParameters.java").read_text()))
    sent = {constants[c].lower() for c in re.findall(
        r'requestHeaders\.set\(ConstantsParameters.(\w+)', fn[1]) if c in constants}
    sent.update({"token", "authorization", "sinergiaclient",
                 "zoonclient", "x-profile-id", "x-tenant-id", "x-username",
                 "x-role-id", "x-group-id", "domainurl", "keysession", "baseurl"})
    missing = [p["name"] for p in target["parameters"]
               if p["in"] == "header" and p["required"] and p["name"].lower() not in sent]
    result["missingHeaders"] = missing
    # Se il parametro API è opzionale, inoltrare null non soddisfa il Core.
    optional = {p["name"] for p in row["parameters"] if not p["required"]}
    conditional = [constants[c] for c, v in re.findall(
        r'requestHeaders\.set\(ConstantsParameters.(\w+), (\w+)\)', fn[1])
        if c in constants and v in optional and any(
            p["required"] and p["name"].lower() == constants[c].lower()
            for p in target["parameters"])]
    result["conditionalHeaders"] = conditional
    result["note"] = ("Header richiesti dal Core ma non inoltrati con quel nome: " +
                      ", ".join(missing) + "." if missing else
                      "Nessun header obbligatorio mancante rilevato nel primo hop. "
                      "Non prova compatibilità del payload o degli hop successivi.")
    if conditional:
        result["note"] += (" Parametri facoltativi al confine ma richiesti dal Core: " +
                           ", ".join(conditional) + ".")
    return result


def request_content(row, example):
    kind = row["bodyType"]
    if row["multipart"]:
        return {"multipart/form-data": {
            "schema": {"type": "object", "required": ["file", "dataItem"],
                       "properties": {"file": {"type": "string", "format": "binary"},
                                      "dataItem": {"type": "string",
                                                   "description": "Campo testuale JSON; non parte JSON.",
                                                   "example": json.dumps(example, ensure_ascii=False)}}}}}
    if kind == "MultipartFile":
        # Non attribuire un binding valido a @RequestBody MultipartFile.
        return {"multipart/form-data": {
            "schema": {"type": "object", "additionalProperties": True,
                       "description": "Intento upload soltanto; binding @RequestBody MultipartFile "
                                      "non standard, non verificato. Nessun contratto di parte garantito."}}}
    if row["java"] == "hl7":
        return {"text/plain": {"schema": {"type": "string"}, "example": example}}
    if kind in ("UserAuthDTO", "UserChangePasswordDTO"):
        schema = {"$ref": "#/components/schemas/" + kind}
    else:
        schema = {"$ref": "#/components/schemas/DynamicPayload"}
    return {"application/json": {"schema": schema, "example": example}}


def parameter_example(row, name):
    value = VALUES[name]
    if name == "itemJcrUUID" and row["java"] in ("getItemVersions", "downloadFile"):
        value = "650000000000000000000020"
    if name == "jcrUUID":
        value = ("650000000000000000000010" if row["controller"] ==
                 "UserManagerController.java" else "650000000000000000000040"
                 if row["java"] in ("updateItemNote", "deleteItemNote") else
                 "650000000000000000000020")
    return value


def curl_example(row, example):
    path = row["path"].replace("{entityType}", "documentoDemo")
    parts = [f'curl --request {row["method"].upper()} \\', f'  "$BASE_URL{path}" \\']
    if row["operationId"] != "userLogin_1":
        parts += ['  --header "Authorization: Bearer $TOKEN" \\',
                  '  --header "x-profile-id: $PROFILE_ID" \\']
    parts += ["  --header 'Accept: " + ("application/octet-stream" if
              row["java"] in ("downloadFile", "downloadMultiFile") else "application/json") + "' \\"]
    for p in row["parameters"]:
        if p["in"] != "header" or not (p["required"] or
                p["name"] == "version" and row["java"] == "downloadFile"):
            continue
        value = parameter_example(row, p["name"])
        if isinstance(value, bool):
            value = str(value).lower()
        parts += ["  --header " + shlex.quote(f"{p['name']}: {value}") + " \\"]
    if row["multipart"]:
        parts += ["  --form 'file=@demo.txt;type=text/plain' \\",
                  "  --form-string " + shlex.quote("dataItem=" + json.dumps(example, ensure_ascii=False))]
    elif row["bodyType"] == "MultipartFile":
        parts += ["  --form 'file=@demo.txt;type=text/plain'"]
    elif row["java"] == "hl7":
        parts += ["  --header 'Content-Type: text/plain; charset=UTF-8' \\",
                  "  --data-binary @messaggio-demo.hl7"]
    elif row["bodyType"]:
        parts += ["  --header 'Content-Type: application/json' \\",
                  "  --data-binary " + shlex.quote(json.dumps(example, ensure_ascii=False))]
    elif row["java"] in ("downloadFile", "downloadMultiFile"):
        parts += ["  --dump-header risposta-file.headers \\",
                  "  --output " + ("demo.bin" if row["java"] == "downloadFile" else "archivio-demo.bin")]
    else:
        parts[-1] = parts[-1].removesuffix(" \\")
    return "\n".join(parts)


ERRORS = {
    "400": "INVALID_REQUEST: header/parametro richiesto assente o non convertibile, corpo illeggibile.",
    "401": "Autenticazione assente, JWT non valido/scaduto o credenziale rifiutata.",
    "403": "Identità, tenant, appartenenza al profilo o header discordanti; accesso negato.",
    "408": "REQUEST_TIMEOUT: timeout durante la lettura del corpo quando intercettato dal filtro.",
    "405": "METHOD_NOT_ALLOWED: metodo non supportato su questo percorso.",
    "413": "REQUEST_TOO_LARGE: limite del corpo; UPLOAD_TOO_LARGE per upload; HL7_MESSAGE_TOO_LARGE su HL7.",
    "415": "UNSUPPORTED_MEDIA_TYPE: nessun convertitore per il Content-Type/corpo richiesto.",
    "429": "RATE_LIMIT_EXCEEDED: quota per indirizzo socket/istanza. Retry-After: 60.",
    "502": "DOWNSTREAM_INVALID_RESPONSE: risposta interna non leggibile o redirect applicativo.",
    "503": "Indisponibilità identità/trasporto; REQUEST_CAPACITY_EXCEEDED (Retry-After: 1).",
    "504": "Timeout del servizio d'identità o del trasporto downstream.",
    "500": "Errore tecnico locale o incompatibilità non gestita. Non presumere sanitizzazione di ogni eccezione locale.",
    "404": "File non disponibile: il controller solleva NotFoundException se il FileDTO è nullo/non utilizzabile.",
}


def build():
    rows = inventory(API / "controllers")
    used = set()
    paths, matrix = {}, []
    for row in rows:
        oid = row["java"]
        if row["path"] == "/v1/api/authenticate/login/":
            oid += "_1"
        row["operationId"] = oid
        if oid not in DETAILS:
            raise ValueError(f"Operazione senza contenuto editoriale: {oid}")
        used.add(oid)
        title, meaning, result, example = DETAILS[oid]
        hop = downstream(row)
        key = row["path"].startswith("/v1/api/users/profiles/items/") or row["java"] == "hl7"
        public = oid == "userLogin_1"
        security = [] if public else [{"BearerAuth": []}] + ([{"IntegrationKey": []}] if key else [])
        params = row["parameters"].copy()
        for p in params:
            p["description"] = PARAMETERS.get(p["name"], "Parametro specifico: " + p["name"] +
                                              ". Vedere semantica operativa di questa scheda.")
            p["example"] = parameter_example(row, p["name"])
            # Header non sono numeri di pagina: rispettare String effettiva.
        if not public:
            params += [{"name": "x-profile-id", "in": "header", "required": False,
                        "description": "Profilo attivo posseduto; omesso = risoluzione del predefinito "
                                       "Engine. Per API key deve coincidere con il profilo vincolato.",
                        "schema": {"type": "string"}, "example": "650000000000000000000010"}]
        statuses = ["401", "403", "413", "429", "503", "504"]
        if row["parameters"] or row["bodyType"] or row["multipart"]:
            statuses.append("400")
        if row["bodyType"] or row["multipart"]:
            statuses += ["408", "415"]
        if not public and oid != "userLogin":
            statuses += ["502", "500"]
        if "Metodo non dichiarato" in hop["note"]:
            statuses += ["405"]
        if row["java"] in ("downloadFile", "downloadMultiFile"):
            statuses += ["404"]
        if row["java"] == "hl7":
            # Solo il downstream della regola è intercettato in ACK AE.
            statuses = ["400", "401", "403", "408", "413", "415", "429", "503", "504", "500"]
        responses = {status: {"description": ERRORS[status],
                     "content": {"application/json": {
                         "schema": {"$ref": "#/components/schemas/ErrorResponse"}}}}
                     for status in sorted(set(statuses))}
        for status in ("429", "503"):
            responses[status]["headers"] = {"Retry-After": {
                "description": "Secondi, presente per limiti locali; non garantito su ogni 503.",
                "schema": {"type": "string"}}}
        binary = row["java"] in ("downloadFile", "downloadMultiFile")
        response_example = {"message": None, "data": result}
        response_schema = ("TokenResultResponse" if oid in ("userLogin_1", "userLogin") else
                           "CountResultResponse" if oid == "getUserProfileNotificationsUnread" else
                           "HL7ResultResponse" if oid == "hl7" else
                           "WorkflowImageResultResponse" if oid == "getItemWorkflowImage" else
                           "BooleanResultResponse" if oid in {
                               "userLogout", "userLogoutByToken", "userPasswordChange",
                               "createItemNote", "updateItemNote", "deleteItemNote",
                               "saveItemAttach", "deleteItemAttach", "associateItemTag",
                               "saveItemTag", "deleteItemAsset", "deleteItemAssetsMulti",
                               "saveReadUserProfileNotification", "saveReadAllUserProfileNotification"
                           } else "ResultResponse")
        responses["200"] = {
            "description": "Successo HTTP. " + meaning,
            "content": {("application/octet-stream" if binary else "application/json"): {
                "schema": ({"type": "string", "format": "binary"} if binary else
                           {"$ref": "#/components/schemas/" + response_schema}),
                **({} if binary else {"example": response_example})}}}
        if binary:
            responses["200"]["headers"] = {
                "Content-Disposition": {"description": "attachment; filename=nome.estensione",
                                        "schema": {"type": "string"}},
                "Content-Length": {"description": "Dimensione binario in byte",
                                   "schema": {"type": "integer", "format": "int64"}}}
        if oid not in ("userLogin_1", "userLogin"):
            responses["default"] = {
                "description": "Errori dominio/downstream 4xx/5xx mantengono lo status; "
                               "trasporto Core: message=DOWNSTREAM_HTTP_<status>, data=null. "
                               "Su HL7 errori di esecuzione regola diventano ACK AE in HTTP 200.",
                "content": {"application/json": {"schema": {"$ref": "#/components/schemas/ResultResponse"}}}}
        op = {"operationId": oid, "summary": title,
              "description": meaning + "\n\nVerifica primo hop: " + hop["note"] +
              "\n\nEsempi sintetici illustrativi, non collaudati end-to-end. "
              "Permessi: identità/profilo attivi, policy/ACE e permessi dei campi/contenuti "
              "correnti; credenziale di rotta non li sostituisce.",
              "tags": [{"AuthenticationController.java": "Autenticazione",
                        "UserManagerController.java": "Profili e cataloghi",
                        "ItemManagerController.java": "Item e contenuti",
                        "HL7Controller.java": "HL7 REST"}[row["controller"]]],
              "security": security, "parameters": params, "responses": responses,
              "x-source-controller": row["controller"], "x-first-hop": hop,
              "x-example-status": "illustrativo-non-eseguito",
              "x-curl-example": curl_example(row, example)}
        if row["bodyType"] or row["multipart"]:
            op["requestBody"] = {"required": True,
                                "content": request_content(row, example)}
            if row["bodyType"] == "MultipartFile":
                op["requestBody"]["description"] = (
                    "Contratto upload ambiguo: @RequestBody MultipartFile. "
                    "Il media type descrive l'intento, non un binding standard funzionante. "
                    "Il cURL è diagnostico. Non sostituire implicitamente con @RequestPart.")
                op["x-binding-status"] = "non-standard-non-verificato"
        paths.setdefault(row["path"], {})[row["method"]] = op
        matrix.append({**row, "downstream": hop})
    if used != DETAILS.keys():
        raise ValueError("Contenuto editoriale senza controller: " + str(DETAILS.keys() - used))
    spec = {
        "openapi": "3.0.1",
        "info": {"title": "Sinergia / CSA — API esterna", "version": "1.9.0",
                 "description": "Edizione documentale 1, 4 ottobre 2026. Contratto staticamente "
                 "verificato; non certificazione end-to-end. Solo login pubblico; "
                 "API key esclusivamente item/HL7 provisionati. Payload dinamici e divergenze "
                 "primo hop documentati per operazione. Runtime Swagger non modificato."},
        "servers": [{"url": "{baseUrl}", "description": "Configurare origine e context path reali.",
                     "variables": {"baseUrl": {"default": "/sinergia-api",
                                               "description": "URL completo o relativo del servizio, "
                                                              "senza slash finale; nessun host di produzione presunto."}}}],
        "paths": paths,
        "components": {
            "securitySchemes": {
                "BearerAuth": {"type": "http", "scheme": "bearer", "bearerFormat": "JWT",
                               "description": "JWT locale verificato; non refresh token."},
                "IntegrationKey": {"type": "apiKey", "in": "header", "name": "X-API-Key",
                                   "description": "Alternativa esclusiva a Bearer solo per item/HL7 "
                                                  "provisionati. Metodo e percorso esatti."}},
            "schemas": {
                "ResultResponse": {"type": "object", "properties": {
                    "message": {"nullable": True, "description": "Stringa, oggetto multilingua o null; "
                                                "non indicatore universale di successo."},
                    "data": {"nullable": True, "description": "Valore arbitrario: booleano, stringa, "
                                             "numero, lista o oggetto secondo l'operazione."}}},
                "ErrorResponse": {"type": "object", "properties": {
                    "message": {"type": "string", "example": "AUTHENTICATION_REQUIRED"},
                    "data": {"nullable": True, "example": None}}},
                "DynamicPayload": {"type": "object", "additionalProperties": True,
                                   "description": "Oggetto governato da configurazione entità/regola; "
                                                  "nessun insieme universale di campi garantito."},
                "UserAuthDTO": {"type": "object", "required": ["username", "password"],
                                "properties": {
                                    "username": {"type": "string"},
                                    "password": {"type": "string", "format": "password", "writeOnly": True},
                                    "language": {"type": "string", "description": "Non usato dal login Engine"},
                                    "tenant": {"type": "string", "description": "Non seleziona il tenant: usare x-tenant-id"}}},
                "UserChangePasswordDTO": {"type": "object", "properties": {
                    p: {"type": "string", **({"writeOnly": True, "format": "password"} if p != "username" else {}),
                        "description": ("Alias di oldPassword" if p == "passwordOld" else
                                        "Alias di newPassword" if p == "passwordNew" else
                                        "Identità corrente dall'header, non dal corpo" if p == "username" else
                                        "Non confrontato dal ramo locale" if p == "confirmPassword" else
                                        "Necessario semanticamente nel ramo locale")}
                    for p in ["oldPassword", "newPassword", "confirmPassword", "username",
                              "passwordOld", "passwordNew"]}},
            }},
    }
    for name, schema in {
        "TokenResultResponse": {"type": "string", "description": "JWT locale, non refresh token"},
        "CountResultResponse": {"type": "integer", "format": "int32"},
        "BooleanResultResponse": {"type": "boolean"},
        "HL7ResultResponse": {"type": "string", "description": "ACK ER7 HL7 in data, segmenti CR"},
        "WorkflowImageResultResponse": {"type": "string", "format": "byte",
                                       "description": "byte[] Jackson in Base64 dentro JSON"},
    }.items():
        spec["components"]["schemas"][name] = {
            "allOf": [{"$ref": "#/components/schemas/ResultResponse"},
                      {"type": "object", "properties": {"data": schema}}]}
    (WIKI / "sinergia-api.openapi.json").write_text(
        json.dumps(spec, ensure_ascii=False, indent=2) + "\n")
    (WORK / "matrice-copertura.json").write_text(
        json.dumps(matrix, ensure_ascii=False, indent=2) + "\n")
    lines = [
        "# Manuale API esterna Sinergia / CSA\n",
        "Edizione 1 · 4 ottobre 2026 · servizio sinergia-api 1.9.0 · contratto /v1/api.\n",
        "[PDF scaricabile](manuale-api-esterna-sinergia.pdf) · "
        "[Specifica Swagger/OpenAPI JSON](sinergia-api.openapi.json)\n",
        "Verifica statica dei quattro controller, filtri, servizi, DTO e test correnti. "
        f"Copertura: **{len(rows)} operazioni su {len(paths)} percorsi**. "
        "Gli esempi sono illustrativi e sintetici, non prove su dati reali. "
        "Le divergenze segnalate non sono state corrette nei servizi.\n",
    ]
    for source in ["api-esterna-guida.md", "api-esterna-autenticazione.md",
                   "api-esterna-integrazioni-hl7.md", "api-esterna-limiti.md",
                   "api-esterna-percorso-operativo.md"]:
        text = (WIKI / source).read_text()
        # Incorporare integralmente il contenuto e scalare titoli: stesso manuale,
        # nessuna sintesi o link necessario per comprenderlo.
        text = re.sub(r"^(#{1,5}) ", lambda m: "#" + m[1] + " ", text, flags=re.M)
        lines += [text]
    for group in ["Autenticazione", "Profili e cataloghi", "Item e contenuti", "HL7 REST"]:
        lines += ["\n## Catalogo — " + group + "\n"]
        for row in rows:
            op = paths[row["path"]][row["method"]]
            if op["tags"][0] != group:
                continue
            oid = row["operationId"]
            title, meaning, result, example = DETAILS[oid]
            lines += [f"\n### {oid} — {title}\n",
                      f"**Metodo e percorso:** `{row['method'].upper()} {row['path']}`. "
                      "Percorso relativo a BASE_URL; slash finale significativo.\n",
                      "**Scopo, risultato ed effetti:** " + meaning + "\n",
                      "**Primo hop verificato:** " + op["x-first-hop"]["note"] + "\n",
                      "**Prerequisiti e permessi:** " + (
                          "credenziali locali e tenant, utente/profilo corrente attivi. Nessun JWT richiesto."
                          if not op["security"] else
                          "JWT Bearer valido e identità/profilo attivi; visibilità e scrittura "
                          "soggette alle policy/ACE, permessi campi/contenuti e regole correnti. "
                          "Un esito autorizzato al confine non prova accesso applicativo downstream.") + "\n",
                      "**Autenticazione:** " + ("login pubblico" if not op["security"] else
                          "Bearer JWT" + (" oppure X-API-Key provisionata per metodo/percorso esatti, "
                          "mai entrambe" if len(op["security"]) == 2 else
                          "; X-API-Key non ammessa")) + ".\n",
                      "| Parametro | Posizione | Obbligatorio | Tipo/formato | Descrizione / esempio |",
                      "|---|---|---|---|---|"]
            for p in op["parameters"]:
                lines += [f"| `{p['name']}` | {p['in']} | {'sì' if p['required'] else 'no'} "
                          f"| {p['schema']['type']} | {p['description']} "
                          f"Esempio: `{p['example']}` |"]
            if not op["parameters"]:
                lines += ["| Nessuno specifico | — | — | — | Solo credenziali previste |"]
            lines += ["\n**Query string:** nessun parametro query dichiarato da questa operazione. "
                      "Non trasferire in query gli header della tabella.\n"]
            if "requestBody" in op:
                body = op["requestBody"]
                lines += ["**Corpo obbligatorio e Content-Type:** " +
                          ", ".join("`" + m + "`" for m in body["content"]) + ". " +
                          body.get("description", "Forma illustrativa dipendente dal contratto sopra.") + "\n"]
                if example != "file":
                    lines += ["```" + ("text" if row["java"] == "hl7" else "json"),
                              (example.replace("\r", "\n") if row["java"] == "hl7" else
                               json.dumps(example, ensure_ascii=False, indent=2)), "```\n"]
                    if row["java"] == "hl7":
                        lines += ["La visualizzazione usa righe leggibili; il file effettivo usa CR, "
                                  "come mostrato nel flusso HL7. Non copiare i newline LF del riquadro.\n"]
            else:
                lines += ["**Corpo e Content-Type:** nessun corpo richiesto; non inviare un JSON vuoto "
                          "per aggiungere parametri non previsti.\n"]
            lines += ["**Esempio cURL completo — illustrativo, non eseguito:** "
                      "usare le variabili definite nel percorso operativo. "
                      "I segnaposto non sono credenziali né identificatori reali.\n",
                      "```sh", op["x-curl-example"], "```\n",
                      "**Risposta illustrativa dopo esecuzione riuscita "
                      "(non attesta che il primo hop attuale sia compatibile):**\n"]
            if row["java"] in ("downloadFile", "downloadMultiFile"):
                lines += ["```http", "HTTP/1.1 200 OK",
                          "Content-Type: application/octet-stream",
                          "Content-Disposition: attachment; filename=demo.bin",
                          "Content-Length: 4", "", "<4 byte binari, non JSON>", "```\n",
                          "Non passare il file a jq. Conservare separatamente status/header e binario. "
                          "Un errore può invece avere corpo JSON; non usare ciecamente il file salvato.\n"]
            else:
                lines += ["```json", json.dumps({"message": None, "data": result},
                                               ensure_ascii=False, indent=2), "```\n"]
            lines += ["**Errori pertinenti:**\n"]
            for status, response in op["responses"].items():
                if status != "200":
                    lines += [f"- `{status}` — {response['description']}"]
            lines += ["\nGli errori 405 riguardano un metodo diverso da quello indicato; "
                      "415 è pertinente quando si invia un corpo con media type non supportato. "
                      "Nessun retry automatico delle scritture. "
                      "Una risposta HTTP 200 con data=false/null o ACK AE/AR "
                      "non garantisce successo applicativo.\n"]
    lines += ["\n## Riferimenti di verifica e manutenzione\n",
              "Il rapporto separato documenta controlli, limiti e matrice per operazione. "
              "Il manuale include integralmente le guide di autenticazione, integrazioni e limiti. "
              "La specifica deriva dai controller con arricchimenti mantenuti separatamente; "
              "non viene sovrascritta da un export Swagger runtime.\n",
              "Per rigenerare: eseguire `python3 docs/manuale-api/genera.py`, "
              "`python3 docs/manuale-api/genera-pdf.py`, "
              "`python3 docs/wiki-riscrittura/verifica-wiki.py --package`, "
              "`python3 docs/manuale-api/verifica.py`. Usare le dipendenze e i font "
              "indicati nel documento di manutenzione. Nessun comando avvia lo stack.\n"]
    (WIKI / "manuale-api-esterna-sinergia.md").write_text("\n".join(lines))
    print(f"Generati OpenAPI e manuale: {len(rows)} operazioni, {len(paths)} percorsi.")


if __name__ == "__main__":
    build()