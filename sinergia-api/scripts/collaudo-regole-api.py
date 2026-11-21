#!/usr/bin/env python3
"""Collaudo delle 4 regole API di esempio su sinergia-api (equivalenti di sinergia-client-api).

Per ognuno degli 8 PDF di collaudo: ApiCreaDocumento (JSON) -> ApiAllegaFileDocumento (multipart)
-> ApiLeggiDocumento -> ApiScaricaFileDocumento, con confronto SHA-256 del file scaricato.

Uso:
  API_KEY_FILE=/percorso/chiave python3 scripts/collaudo-regole-api.py [--prefisso collaudo-rapi]

Variabili: BASE_URL (default http://127.0.0.1:8090/sinergia-api), API_KEY oppure API_KEY_FILE.
Gli id_documento sono derivati dal prefisso: rieseguire con lo stesso prefisso dà 409 (duplicato).
La chiave non viene mai stampata.
"""
import base64, hashlib, json, os, sys, urllib.error, urllib.request, uuid
from pathlib import Path

PDF_DIR = Path(__file__).resolve().parents[2] / "sinergia-client-api" / "collaudo" / "pdf"
PERSONE = [
    ("Giorgio", "Verdi", "VRDGRG61A01H501N"), ("Maria", "Rossi", "RSSMRA70B41F205X"),
    ("Luca", "Bianchi", "BNCLCU82C15L219K"), ("Anna", "Ferrari", "FRRNNA75D50D612Z"),
    ("Paolo", "Esposito", "SPSPLA68E10F839T"), ("Chiara", "Romano", "RMNCHR90F55A662Q"),
    ("Marco", "Colombo", "CLMMRC85G20A794P"), ("Elena", "Ricci", "RCCLNE79H60G273W"),
]
NS = uuid.UUID("9a3c71f2-5c0e-4d1b-8f6e-2b7d4e0a1c55")


def metadati(prefisso, i, dati, nome_file, persona):
    nome, cognome, cf = persona
    base = f"{prefisso}-{i:02d}"
    return {
        "id_documento": str(uuid.uuid5(NS, base)),
        "nome_file": nome_file,
        "mime_type": "application/pdf",
        "dimensione_byte": str(len(dati)),
        "hash": hashlib.sha256(dati).hexdigest(),
        "hash_algoritmo": "SHA-256",
        "data_acquisizione": "2026-11-21T09:00:%02d+01:00" % i,
        "tipo_documento": "Offerta tecnico-economica",
        "origine": "generato",
        "firmato": "si",
        "procedura": "Collaudo regole API",
        "intestatario_codice_fiscale": cf,
        "intestatario_nome": nome,
        "intestatario_cognome": cognome,
        "protocollo_oggetto": f"Collaudo regole API {i:02d} - {nome} {cognome}",
    }


class Client:
    def __init__(self, base, key):
        self.base, self.key = base.rstrip("/"), key

    def call(self, rule, body=None, file=None, params=None, timeout=300):
        url = f"{self.base}/v1/api/rules/{rule}"
        if file is None:
            data, ctype = json.dumps(body or {}).encode(), "application/json"
        else:
            name, content = file
            b = "----sinergia" + uuid.uuid4().hex
            data = b""
            if params is not None:
                data += (f"--{b}\r\nContent-Disposition: form-data; name=\"parameters\"\r\n"
                         "Content-Type: application/json\r\n\r\n").encode() + json.dumps(params).encode() + b"\r\n"
            data += (f"--{b}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{name}\"\r\n"
                     "Content-Type: application/octet-stream\r\n\r\n").encode() + content + f"\r\n--{b}--\r\n".encode()
            ctype = f"multipart/form-data; boundary={b}"
        req = urllib.request.Request(url, data=data, method="POST",
                                     headers={"X-API-Key": self.key, "Content-Type": ctype})
        try:
            with urllib.request.urlopen(req, timeout=timeout) as r:
                return r.status, r.headers, r.read()
        except urllib.error.HTTPError as e:
            return e.code, e.headers, e.read()


def as_json(raw):
    try:
        return json.loads(raw or b"{}")
    except ValueError:
        return {}


def main():
    prefisso = sys.argv[sys.argv.index("--prefisso") + 1] if "--prefisso" in sys.argv else "collaudo-rapi"
    base = os.environ.get("BASE_URL", "http://127.0.0.1:8090/sinergia-api")
    key = os.environ.get("API_KEY") or Path(os.environ["API_KEY_FILE"]).read_text().strip()
    api = Client(base, key)
    pdfs = sorted(PDF_DIR.glob("*.pdf"))
    assert len(pdfs) == 8, "servono gli 8 PDF di collaudo in " + str(PDF_DIR)
    ko = 0
    for i, (pdf, persona) in enumerate(zip(pdfs, PERSONE), 1):
        dati = pdf.read_bytes()
        nome_file = f"{pdf.stem.split('-', 1)[1]}_{persona[1]}.pdf"
        doc = metadati(prefisso, i, dati, nome_file, persona)
        doc_id = doc["id_documento"]
        s1, _, r1 = api.call("ApiCreaDocumento", doc)
        s2, _, r2 = api.call("ApiAllegaFileDocumento", file=(pdf.name, dati), params={"id_documento": doc_id})
        asset = (as_json(r2).get("data") or {}).get("assetId")
        s3, _, r3 = api.call("ApiLeggiDocumento", {"id_documento": doc_id})
        visibili = [a.get("id") or a.get("assetId") for a in (as_json(r3).get("data") or {}).get("assets") or []]
        s4, h4, r4 = api.call("ApiScaricaFileDocumento", {"id_documento": doc_id, "id_file": asset or ""})
        uguale = hashlib.sha256(r4).hexdigest() == doc["hash"]
        ok = s1 == 201 and s2 == 201 and s3 == 200 and s4 == 200 and uguale
        ko += not ok
        print(f"{i:02d} {pdf.name}: crea {s1} {as_json(r1).get('message')} | file {s2} {as_json(r2).get('message')}"
              f" | leggi {s3} allegati={len(visibili)} | scarica {s4} {len(r4)} byte sha256={'OK' if uguale else 'DIVERSO'}"
              f" {h4.get('Content-Disposition', '')}")
    print("ESITO:", "OK" if not ko else f"{ko} documenti con errori")
    sys.exit(1 if ko else 0)


if __name__ == "__main__":
    main()
