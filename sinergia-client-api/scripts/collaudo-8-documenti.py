#!/usr/bin/env python3
"""Genera gli 8 JSON di collaudo (collaudo/json) e, con --upload, li carica via client-api.

Uso:
  python3 scripts/collaudo-8-documenti.py            # solo generazione JSON
  python3 scripts/collaudo-8-documenti.py --upload   # genera e carica (crea + allega file)

Variabili: BASE_URL (default http://127.0.0.1:8091/sinergia-client-api), API_KEY oppure
API_KEY_FILE. La chiave non viene mai stampata.
"""
import hashlib, json, os, sys, urllib.request, uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent / "collaudo"
PERSONE = [
    ("Giorgio", "Verdi", "VRDGRG61A01H501N", "Roma", "Via delle Lanterne, 13"),
    ("Maria", "Rossi", "RSSMRA70B41F205X", "Milano", "Via Torino, 21"),
    ("Luca", "Bianchi", "BNCLCU82C15L219K", "Torino", "Corso Francia, 8"),
    ("Anna", "Ferrari", "FRRNNA75D50D612Z", "Firenze", "Via dei Servi, 4"),
    ("Paolo", "Esposito", "SPSPLA68E10F839T", "Napoli", "Via Toledo, 120"),
    ("Chiara", "Romano", "RMNCHR90F55A662Q", "Bari", "Via Sparano, 17"),
    ("Marco", "Colombo", "CLMMRC85G20A794P", "Bergamo", "Via Pignolo, 2"),
    ("Elena", "Ricci", "RCCLNE79H60G273W", "Palermo", "Via Maqueda, 55"),
]
TIPI = ["Autorizzazione permesso L. 53", "Offerta tecnico-economica"]
NS = uuid.UUID("5d0c2c1e-0b8a-4a63-9a43-2f2b6d0a7c11")


def documento(i, pdf, persona):
    nome, cognome, cf, citta, ind = persona
    dati = pdf.read_bytes()
    base = f"collaudo-capi-{i:02d}"
    nome_file = f"{pdf.stem.split('-', 1)[1]}_{cognome}.pdf"
    oggetto = f"Documento di collaudo {i:02d} - {nome} {cognome}"
    return {
        "id_documento": str(uuid.uuid5(NS, base)),
        "urn_documento": f"urn:flexagon:documents:{uuid.uuid5(NS, base)}:{nome_file}",
        "nome_file": nome_file,
        "mime_type": "application/pdf",
        "dimensione_byte": str(len(dati)),
        "hash": hashlib.sha256(dati).hexdigest(),
        "hash_algoritmo": "SHA-256",
        "data_acquisizione": "2026-11-21T08:00:%02d+01:00" % i,
        "tipo_documento": TIPI[0] if i <= 2 else TIPI[1],
        "origine": "generato",
        "firmato": "si",
        "procedura": "Gestione del personale MIMIT",
        "codice_processo": "Process_permesso_53",
        "nome_processo": "Permessi per grave infermità (L. 53/2000)",
        "id_istanza_processo": str(uuid.uuid5(NS, base + "-istanza")),
        "intestatario_id": str(uuid.uuid5(NS, base + "-intestatario")),
        "intestatario_codice_fiscale": cf,
        "intestatario_nome": nome,
        "intestatario_cognome": cognome,
        "intestatario_email": f"{nome}.{cognome}@locale.test".lower(),
        "autore_ruolo": "firmatario",
        "id_pratica": str(uuid.uuid5(NS, base + "-pratica")),
        "protocollo_tipo": "R",
        "protocollo_oggetto": oggetto,
        "protocollo_data_documento": "2026-11-21T08:00:%02d+01:00" % i,
        "protocollo_timbro": "no",
        "protocollo_nome_file": nome_file,
        "protocollo_corrispondente_tipo": "F",
        "protocollo_corrispondente_nome": nome,
        "protocollo_corrispondente_cognome": cognome,
        "protocollo_corrispondente_email": f"{nome}.{cognome}@locale.test".lower(),
        "protocollo_corrispondente_indirizzo": ind,
        "protocollo_corrispondente_citta": citta,
    }


def post(url, key, body, ctype, ):
    req = urllib.request.Request(url, data=body, method="POST",
                                 headers={"X-API-Key": key, "Content-Type": ctype})
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            return r.status, json.loads(r.read())
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read() or b"{}")


def multipart(id_doc, pdf):
    b = "----sinergia" + uuid.uuid4().hex
    parts = (f"--{b}\r\nContent-Disposition: form-data; name=\"id_documento\"\r\n\r\n{id_doc}\r\n"
             f"--{b}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{pdf.name}\"\r\n"
             "Content-Type: application/pdf\r\n\r\n").encode() + pdf.read_bytes() + f"\r\n--{b}--\r\n".encode()
    return parts, f"multipart/form-data; boundary={b}"


def main():
    pdfs = sorted((ROOT / "pdf").glob("*.pdf"))
    assert len(pdfs) == 8, "servono 8 PDF"
    (ROOT / "json").mkdir(exist_ok=True)
    docs = []
    for i, (pdf, p) in enumerate(zip(pdfs, PERSONE), 1):
        d = documento(i, pdf, p)
        (ROOT / "json" / f"{i:02d}-documento.json").write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n")
        docs.append((pdf, d))
    if "--upload" not in sys.argv:
        return
    base = os.environ.get("BASE_URL", "http://127.0.0.1:8091/sinergia-client-api")
    key = os.environ.get("API_KEY") or Path(os.environ["API_KEY_FILE"]).read_text().strip()
    ko = 0
    for pdf, d in docs:
        s1, r1 = post(base + "/v1/documents/", key, json.dumps(d).encode(), "application/json")
        body, ct = multipart(d["id_documento"], pdf)
        s2, r2 = post(base + "/v1/documents/file/", key, body, ct)
        print(f"{pdf.name}: crea {s1} {r1.get('message')} wf={((r1.get('data') or {}).get('workflow') or {}).get('started')}"
              f" | file {s2} {r2.get('message')}")
        ko += s1 != 201 or s2 != 201
    sys.exit(1 if ko else 0)


main()
