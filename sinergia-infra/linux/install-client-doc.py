#!/usr/bin/env python3
"""Aggiunge il Client Documentale (sinergia-client-doc + client-doc-ui) a un'istanza Rocky esistente.

Passo da eseguire UNA volta, dopo update-code.py / update-with-schema.py dello stesso
pacchetto (che portano jar e UI in release/). Non tocca database, KIE, credenziali,
Client e Admin esistenti: crea file ambiente e unita systemd copiandoli da quelli di
sinergia-client e client-ui, avvia solo i due nuovi servizi.
Le istanze create con install.py recente li hanno gia: lo script lo riconosce e non fa nulla.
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

BACKEND, UI = "sinergia-client-doc", "client-doc-ui"
BASE_PORTS = {BACKEND: 8086, UI: 5000}
CLIENT_UI = "client-ui"
CLIENT_UI_NEW_BASE = 5001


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
    offset = config["offset"]
    ports = {s: config["ports"].get(s) or BASE_PORTS[s] + offset for s in BASE_PORTS}
    for name in ("sinergia-client", "client-ui"):
        if not (conf / f"{name}.env").is_file() or not unit_file(instance, name).is_file():
            raise ValueError("Client standard non installato: " + name)
    missing = [p for p in (root / "release/jars" / f"{BACKEND}.jar",
                           root / "release/ui/client-doc/index.html") if not p.is_file()]
    if missing:
        raise ValueError("Mancano jar o UI Documentale in release/: eseguire prima update-code.py "
                         "(o update-with-schema.py) dello stesso pacchetto")
    present = [s for s in BASE_PORTS if unit_file(instance, s).is_file()]
    return root, conf, config, ports, present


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
    root, conf, config, ports, present = plan(instance)
    if present == [BACKEND, UI]:
        print("Client Documentale gia installato: nessuna modifica.")
        return
    if present:
        raise RuntimeError("Installazione parziale: " + ", ".join(present) + "; verificare a mano")
    # Il Client standard lascia la 5000 al Documentale e passa alla 5001 (+ offset).
    client_port = config["ports"].get(CLIENT_UI) or 5000 + config["offset"]
    moved = client_port == ports[UI]
    new_client_port = CLIENT_UI_NEW_BASE + config["offset"]
    if moved:
        if not port_free(new_client_port):
            raise RuntimeError(f"Porta {new_client_port} occupata: impossibile spostare il Client")
        run("systemctl", "stop", unit_file(instance, CLIENT_UI).name)
    for service in (BACKEND, UI):
        if not port_free(ports[service]):
            raise RuntimeError(f"Porta {ports[service]} occupata")
    if moved:
        client_env = (conf / "client-ui.env").read_text()
        write(conf / "client-ui.env", set_env(client_env, "SINERGIA_UI_PORT", new_client_port), 0o600)
        bff = (conf / "sinergia-client.env").read_text()
        cors_now = re.search(r'^CORS_URL="(.*)"$', bff, re.M)
        items = cors_now.group(1).split(",") if cors_now and cors_now.group(1) else []
        for origin in (f"http://localhost:{new_client_port}", f"http://127.0.0.1:{new_client_port}"):
            if origin not in items:
                items.append(origin)
        write(conf / "sinergia-client.env", set_env(bff, "CORS_URL", ",".join(items)), 0o600)
        config["ports"][CLIENT_UI] = new_client_port
    # Backend: stesso ambiente di sinergia-client (DB, chiavi JWT, URL interni, emittente locale).
    env = (conf / "sinergia-client.env").read_text()
    env = set_env(env, "SERVER_PORT", ports[BACKEND])
    env = set_env(env, "PORT", ports[BACKEND])
    cors = re.search(r'^CORS_URL="(.*)"$', env, re.M)
    origins = cors.group(1).split(",") if cors and cors.group(1) else []
    for origin in (f"http://localhost:{ports[UI]}", f"http://127.0.0.1:{ports[UI]}"):
        if origin not in origins:
            origins.append(origin)
    env = set_env(env, "CORS_URL", ",".join(origins))
    write(conf / f"{BACKEND}.env", env, 0o600)
    # UI: stesso ambiente di client-ui, con proxy verso il BFF Documentale.
    ui_env = (conf / "client-ui.env").read_text()
    ui_env = re.sub(r"^SINERGIA_CLIENT_API_TARGET=.*\n?", "", ui_env, flags=re.M)
    ui_env = set_env(ui_env, "SINERGIA_UI_PORT", ports[UI])
    ui_env = set_env(ui_env, "SINERGIA_CLIENT_DOC_API_TARGET", f"http://127.0.0.1:{ports[BACKEND]}")
    write(conf / f"{UI}.env", ui_env, 0o600)
    # Unita: copiate da quelle di Client e client-ui, con nomi, jar e UI adattati.
    text = unit_file(instance, "sinergia-client").read_text()
    text = re.sub(r"sinergia-client(?![\w-])", BACKEND, text)
    write(unit_file(instance, BACKEND), text, 0o644)
    text = unit_file(instance, "client-ui").read_text()
    text = text.replace("serve-ui.js client ", "serve-ui.js client-doc ")
    text = text.replace(f"{root}/release/ui/client", f"{root}/release/ui/client-doc")
    text = re.sub(r"client-ui(?![\w-])", UI, text)
    write(unit_file(instance, UI), text, 0o644)
    # Impostazioni runtime della UI (stesse regole dell'installer).
    settings_path = root / "release/ui/client-doc/assets/environment/environment.json"
    settings = json.loads(settings_path.read_text())
    settings.update({"REALM_KEYCLOAK": config["tenant"], "AUTH_MODE": "local", "production": True})
    write(settings_path, json.dumps(settings, indent=2) + "\n", 0o644)
    # Porte nell'istanza e nel target systemd.
    config["ports"].update(ports)
    write(conf / "instance.json", json.dumps(config, indent=2) + "\n", 0o600)
    target = Path("/etc/systemd/system") / f"sinergia-{instance}.target"
    if target.is_file():
        body = target.read_text()
        extra = " ".join(f"sinergia-{instance}-{s}.service" for s in (BACKEND, UI))
        if extra.split()[0] not in body:
            target.write_text(re.sub(r"^(Wants=.*)$", lambda m: m.group(1) + " " + extra,
                                     body, count=1, flags=re.M))
    if shutil.which("restorecon"):
        run("restorecon", "-RF", unit_file(instance, BACKEND), unit_file(instance, UI),
            conf, root / "release")
    run("systemctl", "daemon-reload")
    for service in (BACKEND, UI):
        run("systemctl", "enable", "--now", unit_file(instance, service).name)
        wait_port(ports[service], timeout)
        print(f"{service}: attivo, porta {ports[service]} aperta")
    if moved:
        run("systemctl", "restart", unit_file(instance, "sinergia-client").name)
        run("systemctl", "enable", "--now", unit_file(instance, CLIENT_UI).name)
        wait_port(new_client_port, timeout)
        print(f"client-ui: spostato sulla porta {new_client_port}")
    print("Client Documentale installato. Firewall/LAN non modificati: aprire le porte "
          f"{ports[UI]} (Documentale) e {config['ports'].get(CLIENT_UI, client_port)} (Client) solo se serve l'accesso dalla rete.")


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
        _, _, _, ports, present = plan(args.instance)
        state = "gia installato" if len(present) == 2 else ("parziale" if present else "da installare")
        print(f"Preflight OK. Documentale: {state}; porte previste: backend {ports[BACKEND]}, UI {ports[UI]}; il Client standard passa alla 5001 se oggi usa la stessa porta.")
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
