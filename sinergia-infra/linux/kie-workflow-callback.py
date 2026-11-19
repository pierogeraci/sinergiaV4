#!/usr/bin/env python3
"""Collega KIE all'engine per i Business Rule Task e per il riallineamento degli item.

Scrive, per l'istanza indicata:
- in kie.env: -Dsinergia.callback.url (porta reale dell'engine) e -Dsinergia.callback.token;
- in sinergia-engine.env: WORKFLOW_CALLBACK_TOKEN (stesso segreto), WORKFLOW_RULE_TASK_USER_ID
  e WORKFLOW_RULE_TASK_PROFILE_ID (profilo tecnico con cui gira la regola).
Il segreto si genera una volta, non viene mai stampato e si riusa se l'engine ne ha gia uno.
Poi riavvia engine e KIE (non Business Central). Con persistenza H2 in memoria il riavvio di KIE
perde le istanze aperte: il preflight lo segnala.

  python3 kie-workflow-callback.py --instance test --preflight
  sudo python3 kie-workflow-callback.py --instance test --apply --confirm test
"""
import argparse
import datetime
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import socket
import subprocess
import sys
import time
import urllib.error
import urllib.request
from urllib.parse import quote

HERE = Path(__file__).resolve().parent
TECH_USER = "admin"
CALLBACK_PATH = "/internal/workflow/callback"

FIND_PROFILES = r"""
const fs = require('fs'), path = require('path'), {createRequire} = require('module');
const s = JSON.parse(fs.readFileSync(0, 'utf8'));
const {MongoClient} = createRequire(path.resolve(s.modules, 'package.json'))('mongodb');
(async () => {
  const client = new MongoClient(s.uri, {serverSelectionTimeoutMS: 15000});
  try {
    await client.connect();
    const db = client.db(s.tenant);
    const user = await db.collection('UserCollection').findOne({username: s.user});
    if (!user) { console.log('[]'); return; }
    const docs = await db.collection('ProfileCollection')
      .find({userId: user._id, enabled: true, endDate: null}, {projection: {_id: 1}}).sort({_id: 1}).toArray();
    console.log(JSON.stringify(docs.map(d => ({id: d._id.toString(), enabled: true}))));
  } finally { await client.close(); }
})().catch(() => { console.error('Lettura profili non riuscita'); process.exitCode = 1; });
"""


def fail(message):
    print("ERRORE: " + message, file=sys.stderr)
    sys.exit(1)


def run(*args, **kwargs):
    return subprocess.run([str(a) for a in args], check=True, **kwargs)


def env_value(text, key):
    match = re.search(rf'^{re.escape(key)}="(.*)"$', text, re.M)
    return match.group(1) if match else ""


def set_env(text, key, value):
    line = f'{key}="{value}"'
    pattern = re.compile(rf"^{re.escape(key)}=.*$", re.M)
    return pattern.sub(lambda _: line, text) if pattern.search(text) else text.rstrip("\n") + "\n" + line + "\n"


def with_callback(java_opts, url, token):
    kept = [o for o in java_opts.split() if not o.startswith("-Dsinergia.callback.")]
    return " ".join(kept + [f"-Dsinergia.callback.url={url}", f"-Dsinergia.callback.token={token}"])


def mongo_uri(c):
    return (f"mongodb://installer:{quote(c['mongo_admin_password'], safe='')}@127.0.0.1:{c['ports']['mongo']}/"
            f"?authSource=admin&replicaSet=sinergia&directConnection=true")


def find_admin_profile(root, package, c):
    modules = package / "tools"
    if not (modules / "node_modules/mongodb").is_dir():
        modules = root / "release/bin"
    settings = json.dumps({"modules": str(modules), "uri": mongo_uri(c), "tenant": c["tenant"], "user": TECH_USER})
    result = subprocess.run(["node", "-e", FIND_PROFILES], input=settings, text=True, capture_output=True)
    if result.returncode:
        fail("impossibile leggere i profili da MongoDB; indicare --profile-id")
    profiles = [p for p in json.loads(result.stdout) if p["enabled"]]
    if not profiles:
        fail(f"l'utente {TECH_USER} non ha profili attivi; indicare --profile-id")
    if len(profiles) > 1:
        print(f"Nota: l'utente {TECH_USER} ha {len(profiles)} profili attivi; uso il primo, come fa l'engine")
    return profiles[0]["id"]


def kie_persistence(kie_env):
    return "org.kie.server.persistence.ds" in env_value(kie_env, "JAVA_OPTS")


def port_open(port):
    try:
        with socket.create_connection(("127.0.0.1", port), timeout=2):
            return True
    except OSError:
        return False


def wait_port(port, timeout):
    until = time.monotonic() + timeout
    while time.monotonic() < until:
        if port_open(port):
            return
        time.sleep(3)
    fail(f"porta {port} non aperta: consultare journalctl")


def rejects_wrong_token(port):
    """L'engine raggiungibile e protetto risponde 401 a un token sbagliato (mai 404/connessione rifiutata)."""
    request = urllib.request.Request(
        f"http://127.0.0.1:{port}{CALLBACK_PATH}", data=b'{"tenantId":"verifica"}', method="POST",
        headers={"Content-Type": "application/json", "x-sinergia-callback-token": "token-errato"})
    try:
        urllib.request.urlopen(request, timeout=10)
    except urllib.error.HTTPError as error:
        return error.code in (401, 403, 500)
    except OSError:
        return False
    return False


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--package", type=Path, default=HERE.parent)
    parser.add_argument("--instance")
    parser.add_argument("--profile-id", help="id del profilo tecnico (di default l'unico profilo ADMIN attivo)")
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--check", action="store_true")
    mode.add_argument("--preflight", action="store_true")
    mode.add_argument("--apply", action="store_true")
    parser.add_argument("--confirm")
    args = parser.parse_args()
    if args.check:
        print("OK: kie-workflow-callback.py")
        return
    if not args.instance or not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", args.instance):
        fail("indicare --instance")
    if os.geteuid() != 0:
        fail("eseguire come root (sudo)")
    root = Path("/opt") / f"sinergia-{args.instance}"
    conf = Path("/etc/sinergia") / args.instance
    if not (conf / "READY").is_file():
        fail("istanza non completata (READY assente)")
    c = json.loads((conf / "instance.json").read_text())
    engine_port, kie_port = c["ports"]["sinergia-engine"], c["ports"]["kie"]
    kie_file, engine_file = conf / "kie.env", conf / "sinergia-engine.env"
    kie_env, engine_env = kie_file.read_text(), engine_file.read_text()
    url = f"http://127.0.0.1:{engine_port}{CALLBACK_PATH}"
    token = env_value(engine_env, "WORKFLOW_CALLBACK_TOKEN")
    profile = args.profile_id or env_value(engine_env, "WORKFLOW_RULE_TASK_PROFILE_ID") \
        or find_admin_profile(root, args.package, c)
    if not re.fullmatch(r"[0-9a-f]{24}", profile):
        fail("id profilo non valido")
    current_url = re.search(r"-Dsinergia\.callback\.url=(\S+)", env_value(kie_env, "JAVA_OPTS"))
    print(f"Istanza {args.instance}: engine sulla porta {engine_port}, KIE sulla porta {kie_port}")
    print("URL callback in KIE ora:", current_url.group(1) if current_url else "assente", "-> da impostare:", url)
    print("Segreto:", "da riusare" if token else "da generare (non verra stampato)")
    print("Profilo tecnico:", TECH_USER, profile)
    print("Persistenza KIE su PostgreSQL:", "si" if kie_persistence(kie_env) else
          "NO: il riavvio di KIE perde le istanze aperte")
    if args.preflight:
        print("Nessuna modifica eseguita.")
        return
    if args.confirm != args.instance:
        fail("ripetere con --confirm " + args.instance)
    token = token or secrets.token_hex(24)
    stamp = datetime.datetime.now().strftime("%Y%m%d-%H%M%S")
    for path in (kie_file, engine_file):
        backup = path.with_name(path.name + ".bak-" + stamp)
        shutil.copy2(path, backup)
        backup.chmod(0o600)
        print("Copia di sicurezza:", backup)
    kie_env = set_env(kie_env, "JAVA_OPTS", with_callback(env_value(kie_env, "JAVA_OPTS"), url, token))
    engine_env = set_env(engine_env, "WORKFLOW_CALLBACK_TOKEN", token)
    engine_env = set_env(engine_env, "WORKFLOW_RULE_TASK_USER_ID", TECH_USER)
    engine_env = set_env(engine_env, "WORKFLOW_RULE_TASK_PROFILE_ID", profile)
    for path, text in ((kie_file, kie_env), (engine_file, engine_env)):
        path.write_text(text)
        path.chmod(0o600)
    run("systemctl", "restart", f"sinergia-{args.instance}-sinergia-engine.service")
    wait_port(engine_port, 300)
    run("systemctl", "restart", f"sinergia-{args.instance}-kie.service")
    wait_port(kie_port, 600)
    if not rejects_wrong_token(engine_port):
        fail("l'engine non risponde come atteso sul callback: consultare journalctl")
    print("Fatto: KIE avvisa l'engine su", url)
    print("Provare con un nuovo item. KIE puo impiegare ancora qualche minuto a deployare i container.")


if __name__ == "__main__":
    main()
