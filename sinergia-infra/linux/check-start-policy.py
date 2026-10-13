#!/usr/bin/env python3
"""Verifica in sola lettura i collegamenti policy-entità del nodo Start. Uso: sudo python3 check-start-policy.py ISTANZA"""
import json
import subprocess
import sys
from pathlib import Path
from urllib.parse import quote

HERE = Path(__file__).resolve().parent


def main():
    if len(sys.argv) != 2:
        sys.exit("Uso: sudo python3 check-start-policy.py NOME_ISTANZA")
    name = sys.argv[1]
    conf = Path("/etc/sinergia") / name / "instance.json"
    c = json.loads(conf.read_text())
    uri = (f"mongodb://sinergia:{quote(c['mongo_password'], safe='')}@127.0.0.1:{c['ports']['mongo']}/"
           f"{c['tenant']}?authSource=admin&replicaSet=sinergia&directConnection=true")
    modules = Path("/opt") / ("sinergia-" + name) / "release/bin"
    helper = HERE / "check-start-policy.cjs"
    payload = json.dumps({"uri": uri, "database": c["tenant"], "modules": str(modules)})
    sys.exit(subprocess.run(["node", str(helper)], input=payload, text=True).returncode)


if __name__ == "__main__":
    main()
