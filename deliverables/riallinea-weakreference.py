#!/usr/bin/env python3
import json, os, subprocess, sys, tempfile, time
from collections import defaultdict
from pathlib import Path
from urllib.parse import quote

ISTANZA = "test"
COLLEZIONE = "SinergiaEntityModel"
APPLICA = "--applica" in sys.argv

c = json.loads(Path(f"/etc/sinergia/{ISTANZA}/instance.json").read_text())
uri = (f"mongodb://sinergia:{quote(c['mongo_password'], safe='')}@127.0.0.1:{c['ports']['mongo']}/"
       f"{c['tenant']}?authSource=admin&replicaSet=sinergia&directConnection=true")
fd, cfg = tempfile.mkstemp(); os.close(fd); os.chmod(cfg, 0o600)
Path(cfg).write_text(f'uri: "{uri}"\n')
cartella = Path("/root/riallinea-weakref-" + time.strftime("%Y%m%dT%H%M%S"))
cartella.mkdir(mode=0o700)

def cleanup():
    try: os.remove(cfg)
    except FileNotFoundError: pass

def run(*a):
    r = subprocess.run(a, capture_output=True, text=True)
    if r.returncode:
        print("ERRORE:", a[0], r.stderr.strip()[-500:].replace(uri, "***")); cleanup(); sys.exit(1)
    return r

def esporta(dest):
    run("mongoexport", "--config", cfg, "--collection", COLLEZIONE,
        "--jsonFormat", "canonical", "--out", str(dest))
    return [json.loads(l) for l in Path(dest).read_text().splitlines() if l.strip()]

def oid(v): return v.get("$oid") if isinstance(v, dict) else v
def attivo(d): return d.get("latestVersion") is True and d.get("endDate") is None

def mappe(nodo):
    if isinstance(nodo, dict):
        m = nodo.get("entityReferenceListIds")
        if isinstance(m, dict):
            yield nodo, m
        for v in nodo.values():
            yield from mappe(v)
    elif isinstance(nodo, list):
        for v in nodo:
            yield from mappe(v)

def calcola(docs):
    per_id = {oid(d["_id"]): d for d in docs}
    attivi = [d for d in docs if attivo(d)]
    per_nome = defaultdict(list)
    for d in attivi:
        per_nome[d.get("entityName")].append(oid(d["_id"]))
    modifiche, saltati = defaultdict(list), []
    for d in attivi:
        for prop, m in mappe(d):
            for k in list(m.keys()):
                t = per_id.get(k)
                if t is None:
                    saltati.append((d.get("entityName"), prop.get("propertyName"), k, "MANCANTE")); continue
                if t.get("endDate") is None:
                    continue
                cand = per_nome.get(t.get("entityName"), [])
                if len(cand) != 1:
                    saltati.append((d.get("entityName"), prop.get("propertyName"), k,
                                    f"{len(cand)} versioni attive per '{t.get('entityName')}'")); continue
                modifiche[oid(d["_id"])].append((prop.get("propertyName"), k, cand[0], t.get("entityName")))
    return modifiche, saltati

try:
    prima = esporta(cartella / "prima.jsonl")
    modifiche, saltati = calcola(prima)
    n = sum(len(v) for v in modifiche.values())
    nomi = {oid(d["_id"]): d.get("entityName") for d in prima}
    print(f"Documenti totali: {len(prima)}")
    print(f"Riferimenti da riallineare: {n} in {len(modifiche)} entita")
    for did, lst in modifiche.items():
        for prop, vecchio, nuovo, nome in lst:
            print(f"  - {nomi[did]}.{prop}: {nome} {vecchio} -> {nuovo}")
    for e, p, k, motivo in saltati:
        print(f"  ! SALTATO {e}.{p} -> {k}: {motivo}")
    if not APPLICA:
        print("\nSimulazione: nessuna modifica. Rilancia con --applica per scrivere.")
        cleanup(); sys.exit(0)
    if not modifiche:
        print("Niente da fare."); cleanup(); sys.exit(0)

    run("mongodump", "--config", cfg, "--collection", COLLEZIONE, "--gzip",
        "--archive=" + str(cartella / "backup-collezione.archive.gz"))
    per_id = {oid(d["_id"]): d for d in prima}
    originali, modificati = [], []
    for did in modifiche:
        d = per_id[did]
        originali.append(json.dumps(d))
        nuova = json.loads(json.dumps(d))
        for prop, m in mappe(nuova):
            for k in list(m.keys()):
                for _, vecchio, nuovo, _n in modifiche[did]:
                    if k == vecchio:
                        val = m.pop(k)
                        m[nuovo] = bool(m.get(nuovo)) or bool(val)
        modificati.append(json.dumps(nuova))
    (cartella / "originali.jsonl").write_text("\n".join(originali) + "\n")
    (cartella / "modificati.jsonl").write_text("\n".join(modificati) + "\n")
    run("mongoimport", "--config", cfg, "--collection", COLLEZIONE,
        "--mode", "upsert", "--file", str(cartella / "modificati.jsonl"))

    dopo = esporta(cartella / "dopo.jsonl")
    mod2, salt2 = calcola(dopo)
    ok = len(dopo) == len(prima) and not mod2
    print(f"Documenti dopo: {len(dopo)} (prima: {len(prima)})")
    print(f"Riferimenti ancora da riallineare: {sum(len(v) for v in mod2.values())}")
    print("ESITO:", "OK" if ok else "DA CONTROLLARE")
    print("Cartella di lavoro:", cartella)
finally:
    cleanup()
