#!/usr/bin/env python3
"""Recover the local bootstrap Admin UI account; run on the Rocky host as root."""
import argparse
import base64
from datetime import datetime, timezone
import getpass
import json
import os
from pathlib import Path
import re
import shlex
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request
import uuid


def write_private(path, text):
    temporary = path.with_name(path.name + ".recovery-" + str(os.getpid()))
    fd = os.open(temporary, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    try:
        with os.fdopen(fd, "w") as stream:
            stream.write(text)
            stream.flush()
            os.fsync(stream.fileno())
        os.replace(temporary, path)
    finally:
        temporary.unlink(missing_ok=True)


def env_value(text, key, default=None):
    matches = re.findall(rf"(?m)^{re.escape(key)}=(.*)$", text)
    if not matches:
        return default
    if len(matches) != 1:
        raise ValueError(f"Chiave duplicata: {key}")
    values = shlex.split(matches[0])
    if len(values) != 1:
        raise ValueError(f"Formato inatteso: {key}")
    return values[0]


def admin_environment(text):
    key = "LOCAL_AUTH_ADMIN_USERS"
    old = env_value(text, key, "testadmin,admin")
    users = [x.strip() for x in old.split(",") if x.strip()]
    if "admin" in users:
        return text
    users.append("admin")
    line = key + "=" + json.dumps(",".join(dict.fromkeys(users)))
    pattern = rf"(?m)^{key}=.*$"
    if re.search(pattern, text):
        return re.sub(pattern, lambda _: line, text)
    return text.rstrip("\n") + "\n" + line + "\n"


def recovery_sql(hashed, identity):
    if not re.fullmatch(r"\$2[aby]\$\d{2}\$[./A-Za-z0-9]{53}", hashed):
        raise ValueError("Hash BCrypt inatteso")
    uuid.UUID(identity)
    return f"""
BEGIN;
LOCK TABLE sinergia_user_manager.ana_utn_tab IN SHARE ROW EXCLUSIVE MODE;
DO $recover$
DECLARE
    n integer;
    organization_id bigint;
BEGIN
    SELECT count(*) INTO n
      FROM sinergia_user_manager.ana_utn_tab WHERE usd_utn = 'admin';
    IF n > 1 THEN
        RAISE EXCEPTION 'Username admin duplicato: recupero interrotto';
    END IF;
    IF n = 0 THEN
        SELECT ide_ppo INTO organization_id
          FROM sinergia_user_manager.ana_ppo_tab ORDER BY ide_ppo LIMIT 1;
        IF organization_id IS NULL THEN
            RAISE EXCEPTION 'Organizzazione assente: recupero interrotto';
        END IF;
        INSERT INTO sinergia_user_manager.ana_utn_tab
            (ide_ppo, jcr_uuid, usd_utn, idz_eml, pwd_hash)
        VALUES (organization_id, '{identity}', 'admin', 'admin@localhost', '{hashed}');
    ELSE
        IF EXISTS (SELECT 1 FROM sinergia_user_manager.ana_utn_tab
                   WHERE usd_utn = 'admin' AND (jcr_uuid IS NULL OR jcr_uuid = '')) THEN
            RAISE EXCEPTION 'Identita admin assente: recupero interrotto';
        END IF;
        UPDATE sinergia_user_manager.ana_utn_tab
           SET pwd_hash = '{hashed}' WHERE usd_utn = 'admin';
    END IF;
END;
$recover$;
COMMIT;
"""


def admin_claims(response):
    if response.get("success") is not True:
        raise ValueError("Login locale non riuscito")
    token = response.get("accessToken", "")
    parts = token.split(".")
    if len(parts) != 3:
        raise ValueError("Risposta di login inattesa")
    # This is a check of the token returned by the local server, not JWT signature
    # validation for arbitrary callers. Never print the token or its full claims.
    payload = json.loads(base64.urlsafe_b64decode(parts[1] + "=" * (-len(parts[1]) % 4)))
    roles = payload.get("profile-roles")
    if payload.get("preferred_username") != "admin" or not isinstance(roles, list) or "admin" not in roles:
        raise ValueError(
            "Password aggiornata, ma ruolo admin NON verificato. Un profilo Mongo "
            "esistente o un errore dell'engine puo impedire il bootstrap. "
            "Non modificare automaticamente i profili: usare il backup e verificare "
            "la configurazione autorizzativa."
        )
    return True


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance", default="test")
    args = parser.parse_args()
    if os.geteuid() != 0:
        parser.error("Eseguire con sudo python3 recover-admin.py --instance test")
    if not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", args.instance):
        parser.error("Nome istanza non valido")
    if not sys.stdin.isatty():
        parser.error("Eseguire da un terminale interattivo; non passare password via pipe")

    root = Path("/opt") / ("sinergia-" + args.instance)
    conf = Path("/etc/sinergia") / args.instance
    config_path = conf / "instance.json"
    config = json.loads(config_path.read_text())
    engine_path = conf / "sinergia-engine.env"
    engine_env = engine_path.read_text()
    if env_value(engine_env, "AUTH_MODE") != "local":
        raise ValueError("Lo script richiede AUTH_MODE=local; nessuna modifica effettuata")
    new_engine_env = admin_environment(engine_env)
    if not (root / "release/bin/node_modules/bcryptjs").is_dir():
        raise ValueError("bcryptjs assente dalla release; nessuna modifica effettuata")

    print("Crea admin se assente, altrimenti sostituisce SOLO la sua password.")
    print("Conserva identita e riferimenti esistenti. Non modifica utenti Client o profili Mongo.")
    password = getpass.getpass("Nuova password admin: ")
    if len(password) < 8 or len(password.encode("utf-8")) > 72 or any(x in password for x in "\r\n\0"):
        raise ValueError("Usare almeno 8 caratteri e al massimo 72 byte UTF-8")
    if password != getpass.getpass("Ripeti la password: "):
        raise ValueError("Le password non coincidono; nessuna modifica effettuata")

    psql = ["runuser", "-u", config["user"], "--", "psql", "-X", "-q", "-A", "-t",
            "-v", "ON_ERROR_STOP=1", "-h", str(root / "data/socket"),
            "-p", str(config["ports"]["postgres"]), "-U", "postgres", "-d", config["database"]]

    def query(sql):
        result = subprocess.run(psql, input=sql, text=True, capture_output=True)
        if result.returncode:
            # psql stderr may contain an entire SQL statement including a hash.
            raise RuntimeError("Operazione PostgreSQL fallita; dettagli non stampati per proteggere le credenziali")
        return result.stdout.strip()

    rows = json.loads(query(
        "SELECT COALESCE(json_agg(u), '[]'::json) FROM "
        "(SELECT * FROM sinergia_user_manager.ana_utn_tab WHERE usd_utn='admin') u;"))
    if len(rows) > 1:
        raise ValueError("Username admin duplicato; nessuna modifica effettuata")

    hashed_result = subprocess.run(
        ["node", "-e", "let s='';process.stdin.on('data',d=>s+=d);"
         "process.stdin.on('end',()=>process.stdout.write(require('bcryptjs').hashSync(s,12)));"],
        cwd=root / "release/bin", input=password, text=True, capture_output=True)
    if hashed_result.returncode:
        raise RuntimeError("Generazione BCrypt fallita; nessuna modifica effettuata")
    sql = recovery_sql(hashed_result.stdout.strip(), str(uuid.uuid4()))

    stamp = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ") + "-" + str(os.getpid())
    backup = conf / ("admin-recovery-" + stamp)
    backup.mkdir(mode=0o700)
    for path in (config_path, engine_path, conf / "access.txt"):
        if path.exists():
            dest = backup / path.name
            shutil.copy2(path, dest)
            dest.chmod(0o600)
    snapshot = backup / "admin-before.json"
    fd = os.open(snapshot, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    with os.fdopen(fd, "w") as stream:
        json.dump(rows, stream)
    print(f"Backup riservato: {backup}")

    query(sql)
    print("Account SQL admin creato/aggiornato. La vecchia password non e piu valida.")

    # Canonical private credentials must reflect the committed password change,
    # even if the subsequent application-role check fails.
    config["admin_password"] = password
    write_private(config_path, json.dumps(config, indent=2) + "\n")
    access = conf / "access.txt"
    if access.exists():
        text = access.read_text()
        text = re.sub(r"(?m)^Admin password:.*$", lambda _: "Admin password: " + password, text)
        write_private(access, text)

    if new_engine_env != engine_env:
        engine_path.write_text(new_engine_env)
        subprocess.run(["systemctl", "restart", f"sinergia-{args.instance}-sinergia-engine.service"],
                       check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        print("Configurazione bootstrap aggiornata; engine riavviato.")

    url = f"http://127.0.0.1:{config['ports']['admin-ui']}/local-auth/login"
    body = json.dumps({"username": "admin", "password": password, "realm": config["tenant"]}).encode()
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
    deadline = time.monotonic() + 120
    while True:
        request = urllib.request.Request(url, data=body, headers={"Content-Type": "application/json"})
        try:
            with opener.open(request, timeout=10) as reply:
                response = json.load(reply)
            admin_claims(response)
            break
        except urllib.error.HTTPError as error:
            if error.code not in (502, 503, 504) or time.monotonic() >= deadline:
                raise RuntimeError(f"Account aggiornato, verifica login fallita: HTTP {error.code}") from None
        except (urllib.error.URLError, TimeoutError):
            if time.monotonic() >= deadline:
                raise RuntimeError("Account aggiornato, ma endpoint di login non raggiungibile") from None
        time.sleep(3)
    print("OK: login admin verificato attraverso Admin UI; ruolo applicativo admin presente.")
    print("Aprire una finestra privata del browser ed entrare con admin e la nuova password.")
    print("I token gia emessi non vengono revocati dal cambio password.")


if __name__ == "__main__":
    try:
        main()
    except (ValueError, RuntimeError, OSError, subprocess.SubprocessError) as error:
        if isinstance(error, (ValueError, RuntimeError)):
            print(f"ERRORE: {error}", file=sys.stderr)
        else:
            print("ERRORE operativo. Il recupero puo essere parziale; conservare il backup riservato.", file=sys.stderr)
        sys.exit(1)