#!/usr/bin/env python3
"""Aggiunge sinergia-client-api (acquisizione documenti da sistemi esterni) a un'istanza Rocky esistente.

Passo da eseguire UNA volta, dopo update-code.py / update-with-schema.py dello stesso
pacchetto (che porta il jar in release/jars). Non tocca database, KIE, credenziali o altri
servizi: crea file ambiente e unita systemd copiandoli da quelli di sinergia-api e avvia solo
il nuovo servizio, in ascolto su 127.0.0.1.

Il registro delle chiavi (data/client-api-integrations.json) NON viene creato: finche
l'operatore non emette una chiave con bin/client-api-integration-keys.py ogni richiesta
riceve 503 INTEGRATION_REGISTRY_UNAVAILABLE. Le istanze create con install.py recente hanno
gia il servizio: lo script lo riconosce e non fa nulla.
"""
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import socket
import subprocess
import sys
import time

SERVICE, TEMPLATE, BASE_PORT = "sinergia-client-api", "sinergia-api", 8091


def run(*args):
    result = subprocess.run([str(a) for a in args], capture_output=True)
    if result.returncode:
        raise RuntimeError("Comando fallito: " + " ".join(str(a) for a in args[:2])
                           + "; consultare i log sul server")
    return result.stdout.decode()


def unit_file(instance, service):
    return Path("/etc/systemd/system") / f"sinergia-{instance}-{service}.service"


def write(path, text, mode):
    path.write_text(text)
    path.chmod(mode)


def set_env(text, key, value):
    line = f'{key}="{value}"'
    pattern = re.compile(rf"^{re.escape(key)}=.*$", re.M)
    return pattern.sub(lambda _: line, text) if pattern.search(text) else text.rstrip("\n") + "\n" + line + "\n"


def plan(instance):
    root = Path("/opt") / f"sinergia-{instance}"
    conf = Path("/etc/sinergia") / instance
    if not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", instance) or not (conf / "READY").is_file():
        raise ValueError("Richiesta un'installazione nativa completata (READY)")
    config = json.loads((conf / "instance.json").read_text())
    port = config["ports"].get(SERVICE) or BASE_PORT + config["offset"]
    if not (conf / f"{TEMPLATE}.env").is_file() or not unit_file(instance, TEMPLATE).is_file():
        raise ValueError("sinergia-api non installato: impossibile ricavare ambiente e unita")
    if not (root / "release/jars" / f"{SERVICE}.jar").is_file():
        raise ValueError("Manca il jar in release/jars: eseguire prima update-code.py "
                         "(o update-with-schema.py) dello stesso pacchetto")
    return root, conf, config, port, unit_file(instance, SERVICE).is_file()


def port_free(port):
    with socket.socket() as probe:
        try:
            probe.bind(("127.0.0.1", port))
            return True
        except OSError:
            return False


def wait_port(port, timeout):
    until = time.monotonic() + timeout
    while time.monotonic() < until:
        try:
            with socket.create_connection(("127.0.0.1", port), timeout=2):
                return
        except OSError:
            time.sleep(2)
    raise RuntimeError(f"Porta {port} non aperta: consultare journalctl")


def apply(instance, timeout):
    root, conf, config, port, present = plan(instance)
    if present:
        print("sinergia-client-api gia installato: nessuna modifica.")
        return
    if (conf / f"{SERVICE}.env").exists():
        raise RuntimeError("Installazione parziale (file ambiente senza unita): verificare a mano")
    if not port_free(port):
        raise RuntimeError(f"Porta {port} occupata")
    # Ambiente: stesso di sinergia-api (URL engine, chiave privata JWT, emittente locale),
    # con porta e registro chiavi propri. Il registro di sinergia-api resta separato.
    env = (conf / f"{TEMPLATE}.env").read_text()
    env = set_env(env, "SERVER_PORT", port)
    env = set_env(env, "PORT", port)
    env = set_env(env, "CLIENT_API_INTEGRATIONS_REGISTRY_PATH", root / "data/client-api-integrations.json")
    write(conf / f"{SERVICE}.env", env, 0o600)
    text = unit_file(instance, TEMPLATE).read_text()
    text = re.sub(r"sinergia-api(?![\w-])", SERVICE, text)
    write(unit_file(instance, SERVICE), text, 0o644)
    config["ports"][SERVICE] = port
    write(conf / "instance.json", json.dumps(config, indent=2) + "\n", 0o600)
    target = Path("/etc/systemd/system") / f"sinergia-{instance}.target"
    if target.is_file():
        body = target.read_text()
        name = unit_file(instance, SERVICE).name
        if name not in body:
            target.write_text(re.sub(r"^(Wants=.*)$", lambda m: m.group(1) + " " + name,
                                     body, count=1, flags=re.M))
    if shutil.which("restorecon"):
        run("restorecon", "-RF", unit_file(instance, SERVICE), conf)
    run("systemctl", "daemon-reload")
    run("systemctl", "enable", "--now", unit_file(instance, SERVICE).name)
    wait_port(port, timeout)
    print(f"{SERVICE}: attivo su 127.0.0.1:{port}. Nessuna chiave emessa e nessuna esposizione "
          "in rete: vedere la guida 'API acquisizione documenti' nella documentazione.")


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--instance", default="test")
    parser.add_argument("--preflight", action="store_true")
    parser.add_argument("--apply", action="store_true")
    parser.add_argument("--confirm")
    parser.add_argument("--timeout", type=int, default=240)
    args = parser.parse_args()
    if os.geteuid() != 0:
        raise ValueError("Usare sudo")
    if args.preflight or not args.apply:
        _, _, _, port, present = plan(args.instance)
        print(f"Preflight OK. sinergia-client-api: {'gia installato' if present else 'da installare'}; "
              f"porta prevista {port} (solo 127.0.0.1).")
        return
    if args.confirm != args.instance:
        raise ValueError("Richiesto --confirm NOME_ISTANZA")
    apply(args.instance, args.timeout)


if __name__ == "__main__":
    try:
        main()
    except (ValueError, RuntimeError) as error:
        print("Operazione non completata: " + str(error), file=sys.stderr)
        sys.exit(1)
