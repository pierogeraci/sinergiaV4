#!/usr/bin/env python3
"""Misura e confronta le chiamate della pagina Cartelle sul client-doc locale.

Uso:
  python3 scripts/measure-folders.py --out /tmp/folders-before.json
  python3 scripts/measure-folders.py --out /tmp/folders-after.json --compare /tmp/folders-before.json

Credenziali da SINERGIA_E2E_FULL_USER / SINERGIA_E2E_FULL_PASSWORD (mai stampate).
Per ogni chiamata riporta il tempo e salva la risposta normalizzata; con --compare
segnala ogni differenza di nodi, conteggi, breadcrumb e opzioni di creazione.
"""
import argparse
import json
import os
import sys
import time
import urllib.request
import urllib.error

BASE = os.environ.get("CLIENT_DOC_URL", "http://127.0.0.1:8086/sinergia-client-doc")
ITEMS = BASE + "/clients/users/profiles/items"


def call(method, url, token=None, body=None, headers=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    for k, v in (headers or {}).items():
        req.add_header(k, v)
    start = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=120) as resp:
            payload = resp.read()
            status = resp.status
    except urllib.error.HTTPError as e:
        payload = e.read()
        status = e.code
    elapsed = time.perf_counter() - start
    try:
        parsed = json.loads(payload) if payload else None
    except ValueError:
        parsed = payload.decode(errors="replace")
    # Il client-doc incapsula le risposte in {"message", "data"}.
    if isinstance(parsed, dict) and set(parsed.keys()) == {"message", "data"}:
        parsed = parsed["data"]
    return status, parsed, elapsed


def login():
    user = os.environ.get("SINERGIA_E2E_FULL_USER")
    password = os.environ.get("SINERGIA_E2E_FULL_PASSWORD")
    if not user or not password:
        sys.exit("Credenziali e2e mancanti")
    status, body, _ = call("POST", BASE + "/authenticate/login/",
                           body={"username": user, "password": password})
    token = body.get("data") if isinstance(body, dict) else None
    if status != 200 or not isinstance(token, str) or not token:
        sys.exit("Login fallito: HTTP %s" % status)
    return token


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", required=True)
    ap.add_argument("--compare")
    ap.add_argument("--folders", type=int, default=5, help="cartelle da selezionare")
    args = ap.parse_args()

    token = login()
    result = {"timings": {}, "responses": {}}

    status, roots, t = call("GET", ITEMS + "/hierarchy/rootsAll?pageSize=50", token)
    if status != 200:
        sys.exit("rootsAll HTTP %s" % status)
    result["timings"]["rootsAll"] = t
    result["responses"]["rootsAll"] = roots
    print("rootsAll: %.2f s, %d radici, truncated=%s" % (t, len(roots["roots"]), roots.get("truncated")))

    folders = [n for n in roots["roots"] if n.get("sinergiaFolder")]
    # Le cartelle con più figli prima: sono le selezioni più costose.
    folders.sort(key=lambda n: -(n.get("childCount") or 0))
    for node in folders[:args.folders]:
        fid = node["id"]
        for name, method, url in (
                ("childrenWithCounts", "GET", ITEMS + "/hierarchy/childrenWithCounts/%s?pageSize=50" % fid),
                ("breadcrumb", "GET", ITEMS + "/hierarchy/breadcrumb/%s" % fid),
                ("creationOptions", "GET", ITEMS + "/hierarchy/creationOptions/%s" % fid)):
            status, body, t = call(method, url, token)
            key = "%s/%s" % (name, fid)
            result["timings"][key] = t
            result["responses"][key] = {"status": status, "body": body}
            print("%-18s %s: %.2f s (HTTP %s)" % (name, fid, t, status))

    with open(args.out, "w") as f:
        json.dump(result, f, indent=1, sort_keys=True)

    if args.compare:
        with open(args.compare) as f:
            before = json.load(f)
        diffs = 0
        for key, value in before["responses"].items():
            if key not in result["responses"]:
                print("ASSENTE ora:", key)
                diffs += 1
            elif json.dumps(value, sort_keys=True) != json.dumps(result["responses"][key], sort_keys=True):
                print("DIVERSO:", key)
                diffs += 1
        for key in result["responses"]:
            if key not in before["responses"]:
                print("NUOVO ora:", key)
                diffs += 1
        print("Differenze: %d" % diffs)
        print("Tempi prima/dopo:")
        for key, t in before["timings"].items():
            if key in result["timings"]:
                print("  %-45s %.2f -> %.2f s" % (key, t, result["timings"][key]))
        sys.exit(1 if diffs else 0)


if __name__ == "__main__":
    main()
