#!/usr/bin/env python3
"""Mock del servizio di conservazione usato dalla regola InviaDocumentoPush.

Espone le due chiamate dell'esempio:
  POST /api/login            JSON {"username", "password"} -> {"token": "..."}
  PUT  /api/v2/pushDocument  multipart: "data" (JSON) + "listaFiles" (file), Bearer token

Ogni invio accettato viene salvato in <cartella>/<timestamp>_<documentId>/ (data.json, il file
ricevuto e esito.json con i controlli). I controlli verificano la struttura del JSON, la presenza
del file, la coerenza fra nome/hash dichiarati e file ricevuto.

Uso: python3 mock_conservazione.py [--port 9301] [--dir ./ricevuti]
Credenziali accettate: quelle dell'esempio (ws@mimit / 123456789), modificabili con
--username/--password.
"""
import argparse
import base64
import hashlib
import json
import os
import re
import secrets
import time
from email.parser import BytesParser
from email.policy import default as default_policy
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ARGS = None
TOKENS = set()
REQUIRED_ENVELOPE = ["creationDate", "documentGroup", "specificaContratto", "codiceProduttore", "documentFiles"]
REQUIRED_FILE = ["documentId", "fileExtension", "contentType", "fileName", "hash", "specificaContratto", "listaMetadati"]


class Handler(BaseHTTPRequestHandler):
    server_version = "MockConservazione/1.0"

    def _send(self, status, body):
        raw = json.dumps(body, ensure_ascii=False, indent=2).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def _body(self):
        length = int(self.headers.get("Content-Length") or 0)
        return self.rfile.read(length) if length > 0 else b""

    def do_POST(self):
        if self.path.rstrip("/") != "/api/login":
            return self._send(404, {"error": "NOT_FOUND"})
        try:
            creds = json.loads(self._body() or b"{}")
        except ValueError:
            return self._send(400, {"error": "INVALID_JSON"})
        if creds.get("username") != ARGS.username or creds.get("password") != ARGS.password:
            print("[login] credenziali errate per", creds.get("username"))
            return self._send(401, {"error": "INVALID_CREDENTIALS"})
        token = secrets.token_urlsafe(24)
        TOKENS.add(token)
        print("[login] ok per", creds.get("username"))
        return self._send(200, {"token": token, "expiresIn": 3600})

    def do_PUT(self):
        if self.path.rstrip("/") != "/api/v2/pushDocument":
            return self._send(404, {"error": "NOT_FOUND"})
        auth = self.headers.get("Authorization", "")
        if not auth.startswith("Bearer ") or auth[7:] not in TOKENS:
            print("[push] token assente o non valido")
            return self._send(401, {"error": "INVALID_TOKEN"})
        ctype = self.headers.get("Content-Type", "")
        if not ctype.startswith("multipart/form-data"):
            return self._send(400, {"error": "MULTIPART_REQUIRED"})
        body = self._body()
        msg = BytesParser(policy=default_policy).parsebytes(
            b"Content-Type: " + ctype.encode("latin-1") + b"\r\nMIME-Version: 1.0\r\n\r\n" + body)
        parts = {}
        for part in msg.iter_parts():
            name = part.get_param("name", header="content-disposition")
            parts[name] = (part.get_filename(), part.get_payload(decode=True) or b"")

        errors = []
        if "data" not in parts:
            errors.append("parte 'data' mancante")
        if "listaFiles" not in parts:
            errors.append("parte 'listaFiles' mancante")
        if errors:
            return self._send(400, {"error": "INVALID_MULTIPART", "details": errors})

        try:
            data = json.loads(parts["data"][1].decode("utf-8"))
        except ValueError:
            return self._send(400, {"error": "INVALID_DATA_JSON"})
        file_name, content = parts["listaFiles"]

        for key in REQUIRED_ENVELOPE:
            if key not in data or data[key] in (None, ""):
                errors.append("campo '%s' mancante" % key)
        files = data.get("documentFiles") or []
        if len(files) != 1:
            errors.append("documentFiles deve contenere un elemento (trovati %d)" % len(files))
        checks = {}
        if files:
            df = files[0]
            for key in REQUIRED_FILE:
                if key not in df or df[key] in (None, ""):
                    errors.append("documentFiles[0].%s mancante" % key)
            sha = hashlib.sha256(content).hexdigest()
            meta = df.get("listaMetadati") or {}
            impronta = meta.get("Document.IdDoc.ImprontaCrittograficaDelDocumento.Impronta")
            checks = {
                "fileRicevuto": file_name,
                "byteRicevuti": len(content),
                "sha256Calcolato": sha,
                "hashDichiaratoCoincide": df.get("hash") == sha,
                "improntaCoincide": impronta == base64.b64encode(sha.encode()).decode(),
                "nomeFileCoincide": df.get("fileName") == file_name,
                "numeroMetadati": len(meta),
            }
            if not content:
                errors.append("file vuoto")
            if not checks["hashDichiaratoCoincide"]:
                errors.append("hash dichiarato diverso dal file ricevuto")
            if impronta is not None and not checks["improntaCoincide"]:
                errors.append("impronta nei metadati diversa dal file ricevuto")
            if not checks["nomeFileCoincide"]:
                errors.append("fileName diverso dal nome della parte listaFiles")

        doc_id = re.sub(r"[^A-Za-z0-9._-]", "_", str(files[0].get("documentId") if files else "senza-id"))
        folder = os.path.join(ARGS.dir, "%s_%s" % (time.strftime("%Y%m%d-%H%M%S"), doc_id))
        os.makedirs(folder, exist_ok=True)
        with open(os.path.join(folder, "data.json"), "w", encoding="utf-8") as fh:
            json.dump(data, fh, ensure_ascii=False, indent=2)
        safe_name = re.sub(r"[^A-Za-z0-9._-]", "_", file_name or "file.bin")
        with open(os.path.join(folder, safe_name), "wb") as fh:
            fh.write(content)
        outcome = {"accettato": not errors, "errori": errors, "controlli": checks}
        with open(os.path.join(folder, "esito.json"), "w", encoding="utf-8") as fh:
            json.dump(outcome, fh, ensure_ascii=False, indent=2)
        print("[push] %s -> %s" % ("OK" if not errors else "RIFIUTATO " + "; ".join(errors), folder))
        if errors:
            return self._send(422, {"error": "VALIDATION_FAILED", "details": errors, "checks": checks})
        return self._send(200, {"status": "OK", "documentId": files[0].get("documentId"), "checks": checks})

    def log_message(self, fmt, *args):
        print("[http] " + fmt % args)


def main():
    global ARGS
    parser = argparse.ArgumentParser()
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=9301)
    parser.add_argument("--dir", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), "ricevuti"))
    parser.add_argument("--username", default="ws@mimit")
    parser.add_argument("--password", default="123456789")
    ARGS = parser.parse_args()
    os.makedirs(ARGS.dir, exist_ok=True)
    print("Mock conservazione su http://%s:%d, invii salvati in %s" % (ARGS.host, ARGS.port, ARGS.dir))
    ThreadingHTTPServer((ARGS.host, ARGS.port), Handler).serve_forever()


if __name__ == "__main__":
    main()
