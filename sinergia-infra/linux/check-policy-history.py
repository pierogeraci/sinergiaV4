#!/usr/bin/env python3
"""Verifica in sola lettura come si risolvono le policy degli item di un'entità.

Uso: sudo python3 check-policy-history.py ISTANZA [--entity folder] [--policy-id HEX ...]
Esempio: sudo python3 check-policy-history.py test --entity folder --policy-id 6b0d632d4e1f422352d86e5b
"""
import argparse
import json
import os
import re
import subprocess
import sys
from pathlib import Path
from urllib.parse import quote

HERE = Path(__file__).resolve().parent


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("instance", help="Nome breve istanza Rocky, ad esempio test")
    parser.add_argument("--entity", default="folder", help="Nome tecnico dell'entità (default: folder)")
    parser.add_argument("--policy-id", action="append", default=[], help="Id policy da cercare nello storico; ripetibile")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", args.instance):
        parser.error("Nome istanza non valido")
    if not re.fullmatch(r"[A-Za-z0-9_]{1,100}", args.entity):
        parser.error("Nome entità non valido")
    for value in args.policy_id:
        if not re.fullmatch(r"[0-9a-f]{24}", value):
            parser.error("Id policy non valido: " + value)
    if os.geteuid() != 0:
        parser.error("Eseguire con sudo")
    config = json.loads((Path("/etc/sinergia") / args.instance / "instance.json").read_text())
    uri = (f"mongodb://sinergia:{quote(config['mongo_password'], safe='')}@127.0.0.1:{config['ports']['mongo']}/"
           f"{config['tenant']}?authSource=admin&replicaSet=sinergia&directConnection=true")
    modules = Path("/opt") / ("sinergia-" + args.instance) / "release/bin"
    if not (modules / "node_modules/mongodb").is_dir():
        sys.exit("Driver MongoDB assente da " + str(modules / "node_modules/mongodb"))
    print("Verifica SOLA LETTURA - istanza", args.instance, "- database", config["tenant"])
    # Credenziali solo su stdin, mai negli argomenti del processo.
    payload = json.dumps({"uri": uri, "database": config["tenant"], "modules": str(modules),
                          "entity": args.entity, "policyIds": args.policy_id})
    result = subprocess.run(["node", str(HERE / "check-policy-history.cjs")], input=payload, text=True)
    sys.exit(result.returncode)


if __name__ == "__main__":
    main()
