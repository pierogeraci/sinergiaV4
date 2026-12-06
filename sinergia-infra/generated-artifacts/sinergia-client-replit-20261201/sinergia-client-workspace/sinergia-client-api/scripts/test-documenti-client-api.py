#!/usr/bin/env python3
"""Collaudo interattivo di sinergia-client-api (endpoint diretti per documenti).

Esempi:
  python3 test-documenti-client-api.py genera-json --file ./prova.pdf --output ./prova.json
  python3 test-documenti-client-api.py collauda-10 --key-file ./chiave.txt
  python3 test-documenti-client-api.py crea --json ./prova.json
  python3 test-documenti-client-api.py allega --file ./prova.pdf --id-documento ID
  python3 test-documenti-client-api.py leggi --id-documento ID
  python3 test-documenti-client-api.py scarica --id-documento ID --id-file GUID --output ./download.pdf

Chiave: --key-file, variabile SINERGIA_CLIENT_API_KEY oppure prompt nascosto.
Il comando collauda-10 (alias genera-10) chiede dieci percorsi prima di inviare
creazione, allegato, lettura e download per ciascun documento.
"""

from __future__ import annotations

import argparse
import datetime as dt
import getpass
import hashlib
import json
import logging
import mimetypes
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid
from pathlib import Path

DEFAULT_BASE_URL = "http://192.168.2.71:8091/sinergia-client-api"
ENDPOINTS = {
    "crea": ("POST", "/v1/documents/"),
    "allega": ("POST", "/v1/documents/file/"),
    "leggi": ("GET", "/v1/documents/"),
    "scarica": ("GET", "/v1/documents/file/"),
}


def make_logger(path: str | None) -> logging.Logger:
    if path:
        log_path = Path(path).expanduser()
    else:
        log_path = Path("logs") / f"sinergia-client-api-documenti-{dt.datetime.now():%Y%m%d-%H%M%S}.log"
    log_path.parent.mkdir(parents=True, exist_ok=True)
    logger = logging.getLogger("sinergia_client_api_documenti_test")
    logger.setLevel(logging.INFO)
    logger.handlers.clear()
    formatter = logging.Formatter("%(asctime)s %(levelname)s %(message)s")
    file_handler = logging.FileHandler(log_path, encoding="utf-8")
    os.chmod(log_path, 0o600)
    file_handler.setFormatter(formatter)
    console_handler = logging.StreamHandler()
    console_handler.setFormatter(formatter)
    logger.addHandler(file_handler)
    logger.addHandler(console_handler)
    logger.info("Log dettagliato: %s (permessi 600)", log_path.resolve())
    return logger


def read_key(args: argparse.Namespace) -> str:
    key = os.environ.get("SINERGIA_CLIENT_API_KEY")
    if args.key_file:
        key = Path(args.key_file).expanduser().read_text(encoding="utf-8").strip()
    if not key:
        key = getpass.getpass("Chiave API sinergia-client-api (non verrà mostrata): ").strip()
    if not key:
        raise ValueError("Chiave API vuota")
    return key


def parse_json(raw: bytes) -> object:
    try:
        return json.loads(raw.decode("utf-8")) if raw else {}
    except (UnicodeDecodeError, json.JSONDecodeError):
        return None


def log_safe(logger: logging.Logger, message: str, key: str) -> None:
    logger.info(message.replace(key, "[CHIAVE OSCURATA]"))


def json_bytes(value: object) -> bytes:
    return json.dumps(value, ensure_ascii=False, indent=2).encode("utf-8")


def multipart_filename(path: Path) -> str:
    return path.name.replace("\\", "_").replace('"', "_").replace("\r", "_").replace("\n", "_")


class ClientApi:
    def __init__(self, base_url: str, key: str, logger: logging.Logger, timeout: int):
        self.base = base_url.rstrip("/")
        self.key = key
        self.logger = logger
        self.timeout = timeout

    def request(self, action: str, body: dict | None = None, file_path: Path | None = None,
                document_id: str | None = None, file_id: str | None = None):
        method, path = ENDPOINTS[action]
        url = self.base + path
        headers = {"X-API-Key": self.key}
        if action == "crea":
            payload = json_bytes(body or {})
            headers["Content-Type"] = "application/json"
            detail = json.dumps(body or {}, ensure_ascii=False, indent=2)
        elif action == "allega":
            if file_path is None:
                raise ValueError("Per allegare serve --file")
            content = file_path.read_bytes()
            boundary = "----SinergiaTest" + uuid.uuid4().hex
            mime = mimetypes.guess_type(file_path.name)[0] or "application/octet-stream"
            safe_name = multipart_filename(file_path)
            payload = (
                f"--{boundary}\r\nContent-Disposition: form-data; name=\"id_documento\"\r\n\r\n"
                f"{document_id}\r\n--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; "
                f"filename=\"{safe_name}\"\r\nContent-Type: {mime}\r\n\r\n".encode()
                + content
                + f"\r\n--{boundary}--\r\n".encode()
            )
            headers["Content-Type"] = f"multipart/form-data; boundary={boundary}"
            detail = (f"id_documento={document_id}; file={file_path.resolve()}; bytes={len(content)}; "
                      f"sha256={hashlib.sha256(content).hexdigest()}")
        elif action == "leggi":
            url += "?" + urllib.parse.urlencode({"id_documento": document_id})
            payload = None
            detail = "nessun corpo; query id_documento=" + str(document_id)
        else:
            url += "?" + urllib.parse.urlencode({"id_documento": document_id, "id_file": file_id})
            payload = None
            detail = f"nessun corpo; query id_documento={document_id}, id_file={file_id}"

        self.logger.info("RICHIESTA %s %s", method, url)
        self.logger.info("Header: X-API-Key=[OSCURATA]%s",
                         f", Content-Type={headers['Content-Type']}" if "Content-Type" in headers else "")
        self.logger.info("Corpo richiesta: %s", detail)
        req = urllib.request.Request(url, data=payload, method=method, headers=headers)
        try:
            with urllib.request.urlopen(req, timeout=self.timeout) as response:
                status, response_headers, raw = response.status, response.headers, response.read()
        except urllib.error.HTTPError as error:
            status, response_headers, raw = error.code, error.headers, error.read()
        except urllib.error.URLError as error:
            self.logger.error("Errore di rete verso %s: %s", url, error.reason)
            raise RuntimeError(f"Impossibile raggiungere {url}: {error.reason}") from error

        decoded = parse_json(raw)
        log_safe(self.logger, f"RISPOSTA HTTP {status}; header={dict(response_headers.items())}", self.key)
        if decoded is not None:
            log_safe(self.logger, "Corpo risposta JSON:\n" + json.dumps(decoded, ensure_ascii=False, indent=2), self.key)
        else:
            self.logger.info("Corpo risposta binario/non JSON: %s byte; sha256=%s",
                             len(raw), hashlib.sha256(raw).hexdigest())
        return status, response_headers, raw, decoded


def generate_json(file_path: Path, output: Path, document_id: str | None, force: bool) -> dict:
    content = file_path.read_bytes()
    doc_id = document_id or str(uuid.uuid4())
    mime = mimetypes.guess_type(file_path.name)[0] or "application/octet-stream"
    now = dt.datetime.now().astimezone().isoformat(timespec="seconds")
    document = {
        "id_documento": doc_id,
        "nome_file": file_path.name,
        "mime_type": mime,
        "dimensione_byte": str(len(content)),
        "hash": hashlib.sha256(content).hexdigest(),
        "hash_algoritmo": "SHA-256",
        "data_acquisizione": now,
        "tipo_documento": "Offerta tecnico-economica",
        "origine": "generato",
        "firmato": "si",
        "procedura": "Collaudo API",
        "protocollo_oggetto": f"Documento di collaudo {doc_id}",
    }
    output = output.expanduser()
    if output.exists() and not force:
        raise FileExistsError(f"Il file esiste già: {output} (aggiungere --force per sostituirlo)")
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(document, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    os.chmod(output, 0o600)
    return document


def collect_ten_file_paths() -> list[Path]:
    paths: list[Path] = []
    for number in range(1, 11):
        while True:
            try:
                raw_path = input(f"[{number}/10] Percorso del file da allegare (q per annullare): ").strip()
            except EOFError as error:
                raise ValueError("Input terminato prima di indicare tutti i 10 file") from error
            if raw_path.lower() in {"q", "quit", "esci"}:
                raise ValueError("Generazione dei 10 casi annullata; nessun JSON è stato creato")
            raw_path = raw_path.strip("\"'")
            file_path = Path(raw_path).expanduser()
            if not file_path.is_file():
                print(f"File non trovato o non valido: {file_path}. Riprova.")
                continue
            try:
                with file_path.open("rb"):
                    pass
            except OSError as error:
                print(f"File non leggibile ({error}). Riprova.")
                continue
            paths.append(file_path)
            break
    return paths


def generate_ten_cases(paths: list[Path], output_dir: Path, force: bool,
                       logger: logging.Logger) -> list[dict]:
    output_dir = output_dir.expanduser()
    output_paths = [output_dir / f"caso-{number:02d}.json" for number in range(1, 11)]
    manifest_path = output_dir / "manifest.json"
    results_path = output_dir / "risultati-collaudo.json"
    existing = [path for path in [*output_paths, manifest_path, results_path] if path.exists()]
    if existing and not force:
        raise FileExistsError(
            "Esistono già file di output: " + ", ".join(str(path) for path in existing)
            + " (scegliere un'altra directory o aggiungere --force; attenzione: verranno creati nuovi documenti)"
        )

    output_dir.mkdir(parents=True, exist_ok=True)
    cases = []
    for number, file_path in enumerate(paths, 1):
        output_path = output_paths[number - 1]
        document = generate_json(file_path, output_path, None, force)
        case = {
            "caso": number,
            "id_documento": document["id_documento"],
            "file_path": str(file_path.resolve()),
            "json_path": str(output_path.resolve()),
            "dimensione_byte": document["dimensione_byte"],
            "sha256": document["hash"],
        }
        cases.append(case)
        logger.info("Caso %02d: JSON=%s; id_documento=%s; file=%s; byte=%s; SHA-256=%s",
                    number, case["json_path"], case["id_documento"], case["file_path"],
                    case["dimensione_byte"], case["sha256"])

    manifest = {
        "servizio": "sinergia-client-api",
        "generato_il": dt.datetime.now().astimezone().isoformat(timespec="seconds"),
        "casi": cases,
    }
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    os.chmod(manifest_path, 0o600)
    logger.info("Manifest dei 10 casi: %s", manifest_path.resolve())
    return cases


def write_private_json(path: Path, data: object) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary = path.with_name(f".{path.name}.{uuid.uuid4().hex}.tmp")
    try:
        temporary.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        os.chmod(temporary, 0o600)
        temporary.replace(path)
    finally:
        if temporary.exists():
            temporary.unlink()


def response_code(body: object) -> str | None:
    return body.get("message") if isinstance(body, dict) and isinstance(body.get("message"), str) else None


def response_data(body: object) -> dict:
    if isinstance(body, dict) and isinstance(body.get("data"), dict):
        return body["data"]
    return {}


def find_asset_id(body: object) -> str | None:
    data = response_data(body)
    asset_id = data.get("assetId")
    if isinstance(asset_id, str) and asset_id:
        return asset_id
    assets = data.get("assets")
    if isinstance(assets, list):
        for asset in assets:
            if isinstance(asset, dict):
                asset_id = asset.get("assetId") or asset.get("id")
                if isinstance(asset_id, str) and asset_id:
                    return asset_id
    return None


def run_ten_tests(cases: list[dict], client: ClientApi, output_dir: Path,
                  logger: logging.Logger) -> tuple[list[dict], bool]:
    results_path = output_dir.expanduser() / "risultati-collaudo.json"
    report = {
        "servizio": "sinergia-client-api",
        "base_url": client.base,
        "iniziato_il": dt.datetime.now().astimezone().isoformat(timespec="seconds"),
        "casi": [],
    }
    all_ok = True

    def persist() -> None:
        report["aggiornato_il"] = dt.datetime.now().astimezone().isoformat(timespec="seconds")
        in_progress = any(case.get("stato") == "IN_CORSO" for case in report["casi"])
        report["esito"] = "IN_CORSO" if in_progress or len(report["casi"]) < 10 else (
            "OK" if all_ok else "ERRORI")
        write_private_json(results_path, report)

    for case in cases:
        number = case["caso"]
        document_id = case["id_documento"]
        file_path = Path(case["file_path"])
        result = {
            "caso": number,
            "id_documento": document_id,
            "file_path": case["file_path"],
            "json_path": case["json_path"],
            "stato": "IN_CORSO",
        }
        report["casi"].append(result)
        persist()
        logger.info("========== CASO %02d/10: creazione Documento %s ==========", number, document_id)

        try:
            status, _, _, body = client.request(
                "crea", json.loads(Path(case["json_path"]).read_text(encoding="utf-8")))
        except (OSError, RuntimeError) as error:
            result["creazione"] = {"errore": str(error)}
            result["stato"] = "ERRORE"
            all_ok = False
            persist()
            logger.error("Batch interrotto al caso %02d; controllare il log e il report parziale", number)
            return report["casi"], False
        create_code = response_code(body)
        create_ok = status == 201 and create_code in {"CREATED", "CREATED_WITHOUT_WORKFLOW"}
        result["creazione"] = {"http_status": status, "codice": create_code, "ok": create_ok}
        persist()
        if not create_ok:
            result["ok"] = False
            result["stato"] = "ERRORE"
            result["nota"] = "Creazione non riuscita: allegato, lettura e download non eseguiti"
            logger.error("Caso %02d: creazione fallita (HTTP %s, %s)", number, status, create_code)
            all_ok = False
            persist()
            continue

        logger.info("========== CASO %02d/10: allegato file ==========", number)
        try:
            status, _, _, attach_body = client.request(
                "allega", file_path=file_path, document_id=document_id)
        except (OSError, RuntimeError) as error:
            result["allegato"] = {"errore": str(error)}
            result["stato"] = "ERRORE"
            all_ok = False
            persist()
            logger.error("Batch interrotto al caso %02d durante l'allegato", number)
            return report["casi"], False
        attach_code = response_code(attach_body)
        attached_asset_id = find_asset_id(attach_body)
        attach_ok = status == 201 and attach_code == "FILE_ATTACHED"
        result["allegato"] = {
            "http_status": status,
            "codice": attach_code,
            "assetId": attached_asset_id,
            "ok": attach_ok,
        }
        persist()

        logger.info("========== CASO %02d/10: lettura Documento e allegati ==========", number)
        try:
            status, _, _, read_body = client.request("leggi", document_id=document_id)
        except RuntimeError as error:
            result["lettura"] = {"errore": str(error)}
            result["stato"] = "ERRORE"
            all_ok = False
            persist()
            logger.error("Batch interrotto al caso %02d durante la lettura", number)
            return report["casi"], False
        read_code = response_code(read_body)
        read_data = response_data(read_body)
        assets = read_data.get("assets") if isinstance(read_data.get("assets"), list) else []
        read_asset_ids = [
            asset.get("assetId") or asset.get("id")
            for asset in assets if isinstance(asset, dict) and (asset.get("assetId") or asset.get("id"))
        ]
        read_ok = status == 200 and read_code == "DOCUMENT"
        result["lettura"] = {
            "http_status": status,
            "codice": read_code,
            "numero_allegati": len(assets),
            "assetIds": read_asset_ids,
            "ok": read_ok,
        }
        asset_id = attached_asset_id or (read_asset_ids[0] if read_asset_ids else None)
        result["assetId_download"] = asset_id
        persist()

        download_ok = False
        if asset_id:
            logger.info("========== CASO %02d/10: download allegato %s ==========", number, asset_id)
            try:
                status, headers, raw, body = client.request(
                    "scarica", document_id=document_id, file_id=asset_id)
            except RuntimeError as error:
                result["download"] = {"errore": str(error)}
                result["stato"] = "ERRORE"
                all_ok = False
                persist()
                logger.error("Batch interrotto al caso %02d durante il download", number)
                return report["casi"], False
            content_type = headers.get("Content-Type", "").lower()
            disposition = headers.get("Content-Disposition", "")
            binary_response = "attachment" in disposition.lower() or "json" not in content_type
            if status == 200 and binary_response:
                downloads_dir = output_dir.expanduser() / "downloads"
                safe_name = multipart_filename(file_path)
                download_path = downloads_dir / f"caso-{number:02d}-{document_id[:8]}-{safe_name}"
                downloads_dir.mkdir(parents=True, exist_ok=True)
                download_path.write_bytes(raw)
                os.chmod(download_path, 0o600)
                downloaded_hash = hashlib.sha256(raw).hexdigest()
                download_ok = downloaded_hash == case["sha256"]
                result["download"] = {
                    "http_status": status,
                    "file_path": str(download_path.resolve()),
                    "byte": len(raw),
                    "sha256": downloaded_hash,
                    "hash_corrispondente": download_ok,
                    "ok": download_ok,
                }
                logger.info("Caso %02d download: %s byte; SHA-256 %s", number, len(raw),
                            "CORRISPONDE" if download_ok else "DIVERSO")
            else:
                result["download"] = {
                    "http_status": status,
                    "codice": response_code(body),
                    "errore": "Il server non ha restituito un allegato binario HTTP 200",
                    "ok": False,
                }
                logger.error("Caso %02d: download fallito (HTTP %s)", number, status)
        else:
            result["download"] = {
                "errore": "Nessun assetId trovato nella risposta di allegato o lettura",
                "ok": False,
            }
            logger.error("Caso %02d: nessun assetId da scaricare", number)

        result["ok"] = create_ok and attach_ok and read_ok and download_ok
        if not result["ok"]:
            all_ok = False
        result["stato"] = "OK" if result["ok"] else "ERRORE"
        logger.info("ESITO CASO %02d: %s", number, "OK" if result["ok"] else "ERRORE")
        persist()

    report["completato_il"] = dt.datetime.now().astimezone().isoformat(timespec="seconds")
    persist()
    logger.info("ESITO BATCH: %s (%d/10 casi riusciti)", "OK" if all_ok else "ERRORI",
                sum(1 for case in report["casi"] if case.get("ok")))
    return report["casi"], all_ok


def add_global_options(parser: argparse.ArgumentParser, subcommand: bool = False) -> None:
    default = argparse.SUPPRESS if subcommand else None
    parser.add_argument("--base-url", default=default or os.environ.get("SINERGIA_CLIENT_API_BASE_URL", DEFAULT_BASE_URL),
                        help=f"URL base del servizio (default: {DEFAULT_BASE_URL})")
    parser.add_argument("--key-file", default=default,
                        help="File con la chiave API; altrimenti SINERGIA_CLIENT_API_KEY o prompt nascosto")
    parser.add_argument("--log-file", default=default,
                        help="File di log (default: logs/sinergia-client-api-documenti-DATA-ORA.log)")
    parser.add_argument("--timeout", type=int, default=default or 300, help="Timeout in secondi (default: 300)")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    add_global_options(parser)
    commands = parser.add_subparsers(dest="command", required=True)

    p = commands.add_parser("genera-json", help="Crea un JSON di test calcolando hash e dimensione dal file")
    add_global_options(p, subcommand=True)
    p.add_argument("--file", required=True, type=Path, help="File locale da allegare in seguito")
    p.add_argument("--output", required=True, type=Path, help="Percorso dove salvare il JSON")
    p.add_argument("--id-documento", help="ID documento; se omesso viene generato un UUID")
    p.add_argument("--force", action="store_true", help="Sostituisce il JSON di output se esiste già")

    p = commands.add_parser("collauda-10", aliases=["genera-10"],
                            help="Chiede 10 percorsi e crea, allega, legge e scarica tutti i documenti")
    add_global_options(p, subcommand=True)
    p.add_argument("--output-dir", type=Path, default=Path("./test-output/client-api-10"),
                   help="Directory per JSON, manifest, download e risultati")
    p.add_argument("--force", action="store_true",
                   help="Sostituisce gli output locali; non evita la creazione di nuovi documenti")

    p = commands.add_parser("crea", help="Crea il documento inviando il JSON")
    add_global_options(p, subcommand=True)
    p.add_argument("--json", required=True, type=Path, help="JSON del documento")

    p = commands.add_parser("allega", help="Allega un file locale al documento")
    add_global_options(p, subcommand=True)
    p.add_argument("--file", required=True, type=Path, help="Percorso locale del file")
    p.add_argument("--id-documento", required=True)

    p = commands.add_parser("leggi", help="Legge JSON e lista degli allegati")
    add_global_options(p, subcommand=True)
    p.add_argument("--id-documento", required=True)

    p = commands.add_parser("scarica", help="Scarica un allegato usando il GUID restituito dalla lettura")
    add_global_options(p, subcommand=True)
    p.add_argument("--id-documento", required=True)
    p.add_argument("--id-file", required=True, help="GUID assetId dell'allegato")
    p.add_argument("--output", required=True, type=Path, help="Percorso locale per il file scaricato")
    p.add_argument("--force", action="store_true", help="Sostituisce il file di output se esiste già")

    args = parser.parse_args()
    logger = make_logger(args.log_file)
    try:
        if args.command == "genera-json":
            document = generate_json(args.file, args.output, args.id_documento, args.force)
            logger.info("JSON creato: %s; id_documento=%s; dimensione=%s; SHA-256=%s",
                        args.output.resolve(), document["id_documento"], document["dimensione_byte"], document["hash"])
            print(json.dumps(document, ensure_ascii=False, indent=2))
            return 0
        if args.command in {"collauda-10", "genera-10"}:
            paths = collect_ten_file_paths()
            confirmation = input(
                f"Verranno creati 10 documenti su {args.base_url} e avviati i test di allegato, "
                "lettura e download. Per continuare digitare COLLAUDA-10: "
            ).strip()
            if confirmation != "COLLAUDA-10":
                logger.warning("Collaudo batch annullato prima di generare JSON o contattare il server")
                print("Collaudo annullato; nessuna richiesta è stata inviata.")
                return 1
            key = read_key(args)
            cases = generate_ten_cases(paths, args.output_dir, args.force, logger)
            client = ClientApi(args.base_url, key, logger, args.timeout)
            _, successful = run_ten_tests(cases, client, args.output_dir, logger)
            print(f"Manifest: {(args.output_dir.expanduser() / 'manifest.json').resolve()}")
            print(f"Risultati aggiornati progressivamente: "
                  f"{(args.output_dir.expanduser() / 'risultati-collaudo.json').resolve()}")
            return 0 if successful else 1

        key = read_key(args)
        client = ClientApi(args.base_url, key, logger, args.timeout)
        if args.command == "crea":
            document = json.loads(args.json.expanduser().read_text(encoding="utf-8"))
            if not isinstance(document, dict):
                raise ValueError("Il JSON deve contenere un oggetto")
            status, _, _, decoded = client.request("crea", document)
        elif args.command == "allega":
            status, _, _, decoded = client.request("allega", file_path=args.file.expanduser(),
                                                    document_id=args.id_documento)
        elif args.command == "leggi":
            status, _, _, decoded = client.request("leggi", document_id=args.id_documento)
        else:
            status, headers, raw, decoded = client.request("scarica", document_id=args.id_documento,
                                                            file_id=args.id_file)
            if 200 <= status < 300:
                output = args.output.expanduser()
                if output.exists() and not args.force:
                    raise FileExistsError(f"Il file esiste già: {output} (aggiungere --force per sostituirlo)")
                output.parent.mkdir(parents=True, exist_ok=True)
                output.write_bytes(raw)
                os.chmod(output, 0o600)
                logger.info("File scaricato: %s; byte=%d; sha256=%s; Content-Disposition=%s",
                            output.resolve(), len(raw), hashlib.sha256(raw).hexdigest(),
                            headers.get("Content-Disposition", ""))
                print(f"Scaricato: {output.resolve()} ({len(raw)} byte)")
                return 0

        if 200 <= status < 300 and decoded is None:
            raise ValueError("Il servizio ha restituito una risposta non JSON inattesa")
        printable = json.dumps(decoded, ensure_ascii=False, indent=2).replace(key, "[CHIAVE OSCURATA]") if decoded is not None else "Risposta vuota/non JSON"
        print(printable)
        return 0 if 200 <= status < 300 else 1
    except (OSError, ValueError, json.JSONDecodeError, RuntimeError) as error:
        logger.exception("Collaudo non riuscito: %s", error)
        print(f"ERRORE: {error}", file=sys.stderr)
        return 2
    except KeyboardInterrupt:
        logger.warning("Operazione interrotta dall'utente")
        print("Operazione interrotta.", file=sys.stderr)
        return 130


if __name__ == "__main__":
    raise SystemExit(main())
