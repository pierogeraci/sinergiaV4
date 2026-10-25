#!/usr/bin/env python3
"""Persistenza di KIE Server su PostgreSQL per un'istanza Rocky gia installata.

Due passi espliciti, separati dall'aggiornamento dei build:

  --create-db  crea ruoli e database `sinergia_jbpm` con lo script SQL ufficiale
               jBPM 7.74.1 (variante bytea), allinea le sequenze agli id gia citati
               da MongoDB. Non ferma nulla e non tocca KIE. Non cancella mai.
  --activate   in manutenzione: ferma servizi applicativi e KIE, installa il driver
               come modulo WildFly, scrive il datasource, aggiunge a kie.env le
               proprieta di persistenza, mette in quarantena timer e id di sessione
               che non appartengono al database, riavvia KIE e verifica che usi
               PostgreSQL. Non esiste ritorno automatico a H2.
  --rollback   ripristina configurazione e kie.env precedenti (KIE torna su H2).

Il database non viene mai cancellato. Nessuna password viene stampata.
"""
import argparse
import base64
import datetime
import fcntl
import hashlib
import importlib.util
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
import urllib.request
from urllib.parse import quote
import uuid

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("update_code", HERE / "update-code.py")
updater = importlib.util.module_from_spec(spec)
spec.loader.exec_module(updater)

FORMAT = "sinergia-rocky-kie-persistence-v1"
DATABASE = "sinergia_jbpm"
OWNER = "sinergia_jbpm_owner"   # proprietario dello schema, senza login
RUNTIME = "sinergia_jbpm"       # utente di KIE: solo DML, nessun DDL
DS_NAME = "SinergiaJbpmDS"
DS_JNDI = "java:jboss/datasources/" + DS_NAME
INSTALL_PREFIX = "sinergia-kie-install:"
PASSWORD_VAR = "KIE_DB_PASSWORD"
PASSWORD_FILE = "kie-db.env"
DRIVER_SHA256 = "73914527305a40cce504b0d3d90b23caf565136912d607ae8ae7c5895512332c"
SEQUENCES = {"processInstance": "process_instance_info_id_seq", "task": "task_id_seq"}
MANAGED_OPTS = (
    "-Dorg.kie.server.persistence.ds=" + DS_JNDI,
    "-Dorg.kie.server.persistence.dialect=org.hibernate.dialect.PostgreSQL95Dialect",
    "-Dorg.kie.persistence.postgresql.useBytea=true",
    "-Dorg.kie.persistence.postgresql.useText=true",
)
MARKER = "sinergia-kie-persistence.json"


def run(command, *, data=None, extra_env=None):
    # Gli errori degli strumenti possono contenere password: non mostrarli.
    env = {k: v for k, v in os.environ.items() if not k.startswith("PG") and
           k not in ("MONGODB_URI", "SPRING_DATA_MONGODB_URI", "NODE_OPTIONS")}
    env.update(extra_env or {})
    result = subprocess.run([str(v) for v in command], input=data,
                            stdout=subprocess.PIPE, stderr=subprocess.PIPE, env=env)
    if result.returncode:
        states = re.findall(rb"ERROR:\s+([0-9A-Z]{5})", result.stderr or b"")
        raise RuntimeError("Comando fallito: " + Path(str(command[0])).name
                           + (" SQLSTATE=" + ",".join(s.decode() for s in states) if states else "")
                           + "; dettagli riservati omessi")
    return result.stdout


def literal(value):
    return "'" + value.replace("'", "''") + "'"


def sha256(path):
    return updater.digest(path)


class Db:
    """Accesso amministrativo a PostgreSQL (socket privato dell'istanza)."""

    def __init__(self, prefix, connection):
        self.prefix = [str(p) for p in prefix]
        self.connection = [str(c) for c in connection]

    def psql(self, sql, database="postgres", single=False):
        args = self.prefix + ["psql", *self.connection, "-X", "-qAt", "-v", "ON_ERROR_STOP=1",
                              "-d", database] + (["-1"] if single else [])
        return run(args, data=sql.encode()).decode().strip()

    def state(self):
        """('absent'|'empty'|'installed'|'partial', install_id)."""
        if self.psql(f"select 1 from pg_database where datname = {literal(DATABASE)};") != "1":
            return "absent", None
        comment = self.psql("select coalesce(shobj_description(oid, 'pg_database'), '') "
                            f"from pg_database where datname = {literal(DATABASE)};")
        tables = int(self.psql("select count(*) from pg_tables where schemaname = 'public';",
                               DATABASE))
        marker = self.psql("select to_regclass('public.processinstanceinfo') is not null;",
                           DATABASE)
        if comment.startswith(INSTALL_PREFIX) and marker == "t":
            return "installed", comment[len(INSTALL_PREFIX):]
        if tables == 0 and not comment:
            return "empty", None
        return "partial", None


def instance_db(config, root):
    return Db(["runuser", "-u", config["user"], "--"],
              ["-h", root / "data/socket", "-p", config["ports"]["postgres"], "-U", "postgres", "-w"])


def mongo_uri(config):
    return (f"mongodb://installer:{quote(config['mongo_admin_password'], safe='')}"
            f"@127.0.0.1:{config['ports']['mongo']}/"
            "?authSource=admin&replicaSet=sinergia&directConnection=true")


MAX_IDS_JS = r"""
const fs = require('fs'), path = require('path');
const {createRequire} = require('module');
(async () => {
  const s = JSON.parse(fs.readFileSync(0, 'utf8'));
  const {MongoClient} = createRequire(path.resolve(s.modules, 'package.json'))('mongodb');
  const client = new MongoClient(s.uri, {serverSelectionTimeoutMS: 15000});
  await client.connect();
  const fields = {processInstance: ['taskSummary.processInstanceId', 'processInstanceId'],
                  task: ['taskSummary.taskId', 'jbpmId']};
  const result = {processInstance: 0, task: 0};
  for (const name of s.databases) {
    const db = client.db(name);
    for (const col of await db.listCollections({type: 'collection'}, {nameOnly: true}).toArray()) {
      for (const [kind, list] of Object.entries(fields)) for (const f of list) {
        const r = await db.collection(col.name).aggregate([
          {$match: {[f]: {$type: 'number'}}},
          {$group: {_id: null, max: {$max: '$' + f}}}]).toArray();
        if (r.length && Number(r[0].max) > result[kind]) result[kind] = Number(r[0].max);
      }
    }
  }
  console.log(JSON.stringify(result));
  await client.close();
})().catch(e => { console.error(e.message); process.exit(1); });
"""


def mongo_max_ids(uri, modules, databases):
    out = run(["node", "-e", MAX_IDS_JS],
              data=json.dumps({"uri": uri, "modules": str(modules), "databases": databases}).encode())
    return json.loads(out)


# Pacchetto ------------------------------------------------------------------------
def verify_package(package):
    updater.verify(package)
    manifest = json.loads((package / "kie/artifacts.json").read_text())
    if manifest.get("format") != FORMAT:
        raise ValueError("Pacchetto KIE non supportato")
    for key in ("driver", "schema"):
        item = manifest[key]
        path = package / "kie" / item["file"]
        if not path.is_file() or sha256(path) != item["sha256"]:
            raise ValueError("Artefatto KIE mancante o alterato: " + item["file"])
    if manifest["driver"]["sha256"] != DRIVER_SHA256:
        raise ValueError("Driver JDBC diverso da quello approvato")
    return manifest


# Password del ruolo di KIE ---------------------------------------------------------
def read_env_file(path):
    return path.read_text().splitlines() if path.is_file() else []


def env_value(lines, key):
    for line in lines:
        match = re.fullmatch(re.escape(key) + r'="(.*)"', line)
        if match:
            return match[1].replace('\\"', '"')
    return None


def set_env_value(lines, key, value):
    new = f'{key}="{value.replace(chr(34), chr(92) + chr(34))}"'
    if any(re.match(re.escape(key) + "=", line) for line in lines):
        return [new if re.match(re.escape(key) + "=", line) else line for line in lines]
    return lines + [new]


def runtime_password(conf, create):
    path = conf / PASSWORD_FILE
    value = env_value(read_env_file(path), PASSWORD_VAR)
    if value:
        return value
    if not create:
        raise ValueError(f"Password del ruolo {RUNTIME} assente: eseguire prima --create-db")
    value = secrets.token_hex(24)
    descriptor = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    with os.fdopen(descriptor, "w") as stream:
        stream.write(f'{PASSWORD_VAR}="{value}"\n')
    path.chmod(0o600)
    return value


# Creazione del database --------------------------------------------------------------
def create_database(db, package, password, maxima):
    state, install_id = db.state()
    if state == "installed":
        return False, install_id
    if state == "partial":
        raise RuntimeError(f"Database {DATABASE} presente ma incompleto: esaminarlo a mano, "
                           "nessuna cancellazione automatica")
    manifest = json.loads((package / "kie/artifacts.json").read_text())
    schema = (package / "kie" / manifest["schema"]["file"]).read_text()
    db.psql(f"""
do $$ begin
  if not exists (select 1 from pg_roles where rolname = '{OWNER}') then
    create role {OWNER} nologin;
  end if;
  if not exists (select 1 from pg_roles where rolname = '{RUNTIME}') then
    create role {RUNTIME} login;
  end if;
end $$;
alter role {RUNTIME} password {literal(password)};
""")
    if state == "absent":
        db.psql(f"create database {DATABASE} owner {OWNER} template template0 encoding 'UTF8';")
    install_id = str(uuid.uuid4())
    alignment = "".join(f"select setval('{SEQUENCES[kind]}', {int(value)});\n"
                        for kind, value in maxima.items() if value > 0)
    db.psql(f"""
revoke all on database {DATABASE} from public;
grant connect, temporary on database {DATABASE} to {RUNTIME};
revoke create on schema public from public;
grant usage on schema public to {RUNTIME};
set role {OWNER};
{schema}
reset role;
grant select, insert, update, delete on all tables in schema public to {RUNTIME};
grant usage, select, update on all sequences in schema public to {RUNTIME};
{alignment}
comment on database {DATABASE} is '{INSTALL_PREFIX}{install_id}';
""", DATABASE, single=True)
    return True, install_id


def runtime_check(config, password):
    """Login TCP con la password (SCRAM): legge i dati, non puo creare oggetti."""
    base = ["psql", "-h", "127.0.0.1", "-p", config["ports"]["postgres"], "-U", RUNTIME,
            "-d", DATABASE, "-X", "-qAt", "-v", "ON_ERROR_STOP=1"]
    env = {"PGPASSWORD": password}
    run(base + ["-c", "select count(*) from processinstanceinfo"], extra_env=env)
    try:
        run(base + ["-c", "create table sinergia_kie_probe(id int)"], extra_env=env)
    except RuntimeError:
        return
    run(base + ["-c", "drop table sinergia_kie_probe"], extra_env=env)
    raise RuntimeError(f"Il ruolo {RUNTIME} puo creare oggetti: permessi non conformi")


# Configurazione WildFly e kie.env ------------------------------------------------------
MODULE_XML = """<?xml version="1.0" encoding="UTF-8"?>
<module xmlns="urn:jboss:module:1.9" name="org.postgresql">
    <resources>
        <resource-root path="%s"/>
    </resources>
    <dependencies>
        <module name="javax.api"/>
        <module name="javax.transaction.api"/>
    </dependencies>
</module>
"""

DRIVER_XML = """<driver name="postgresql" module="org.postgresql">
                        <xa-datasource-class>org.postgresql.xa.PGXADataSource</xa-datasource-class>
                    </driver>"""


def datasource_xml(port):
    return f"""<datasource jndi-name="{DS_JNDI}" pool-name="{DS_NAME}" enabled="true" use-java-context="true">
                    <connection-url>jdbc:postgresql://127.0.0.1:{port}/{DATABASE}</connection-url>
                    <driver>postgresql</driver>
                    <pool>
                        <min-pool-size>1</min-pool-size>
                        <max-pool-size>10</max-pool-size>
                    </pool>
                    <security>
                        <user-name>{RUNTIME}</user-name>
                        <password>${{env.{PASSWORD_VAR}}}</password>
                    </security>
                    <validation>
                        <valid-connection-checker class-name="org.jboss.jca.adapters.jdbc.extensions.postgres.PostgreSQLValidConnectionChecker"/>
                        <background-validation>true</background-validation>
                        <exception-sorter class-name="org.jboss.jca.adapters.jdbc.extensions.postgres.PostgreSQLExceptionSorter"/>
                    </validation>
                </datasource>"""


def configure_datasource(text, port):
    """Sostituisce o inserisce datasource e driver; idempotente sul testo."""
    if text.count('<subsystem xmlns="urn:jboss:domain:datasources:') != 1:
        raise ValueError("Sottosistema datasources non riconosciuto")
    block = re.compile(r'<datasource jndi-name="%s".*?</datasource>' % re.escape(DS_JNDI), re.S)
    found = block.findall(text)
    if len(found) > 1:
        raise ValueError("Datasource " + DS_NAME + " duplicato nella configurazione")
    if found:
        text = block.sub(lambda _: datasource_xml(port), text)
    else:
        if text.count("                <drivers>") != 1:
            raise ValueError("Sezione <drivers> non riconosciuta")
        text = text.replace("                <drivers>",
                            "                " + datasource_xml(port) + "\n                <drivers>")
    driver = re.compile(r'<driver name="postgresql" module="org.postgresql">.*?</driver>', re.S)
    found = driver.findall(text)
    if len(found) > 1:
        raise ValueError("Driver postgresql duplicato nella configurazione")
    if found:
        text = driver.sub(lambda _: DRIVER_XML, text)
    else:
        if text.count("                </drivers>") != 1:
            raise ValueError("Sezione </drivers> non riconosciuta")
        text = text.replace("                </drivers>",
                            "                    " + DRIVER_XML + "\n                </drivers>")
    return text


def merge_java_opts(current):
    kept = [t for t in current.split() if not any(
        t.startswith(m.split("=")[0] + "=") for m in MANAGED_OPTS)]
    return " ".join(kept + list(MANAGED_OPTS))


def configure_env(lines, password):
    current = env_value(lines, "JAVA_OPTS")
    if current is None:
        raise ValueError("JAVA_OPTS assente in kie.env: ambiente KIE non riconosciuto")
    lines = set_env_value(lines, "JAVA_OPTS", merge_java_opts(current))
    return set_env_value(lines, PASSWORD_VAR, password)


def persistence_active(env_lines, xml_text):
    opts = (env_value(env_lines, "JAVA_OPTS") or "").split()
    return all(m in opts for m in MANAGED_OPTS) and ('jndi-name="%s"' % DS_JNDI) in xml_text


def ensure_module(kie_home, driver_jar):
    directory = kie_home / "modules/org/postgresql/main"
    directory.mkdir(parents=True, exist_ok=True)
    for old in directory.glob("*.jar"):
        if old.name != driver_jar.name:
            old.unlink()
    target = directory / driver_jar.name
    if not target.is_file() or sha256(target) != sha256(driver_jar):
        shutil.copyfile(driver_jar, target)
    descriptor = directory / "module.xml"
    content = MODULE_XML % driver_jar.name
    if not descriptor.is_file() or descriptor.read_text() != content:
        descriptor.write_text(content)
    return directory


def quarantine_foreign_state(data, install_id, stamp, force=False):
    """Timer e id di sessione restano validi solo per il database che li ha creati."""
    marker = data / MARKER
    expected = {"database": DATABASE, "installId": install_id}
    if not force and marker.is_file() and json.loads(marker.read_text()) == expected:
        return None
    target = data / ("quarantena-kie-" + stamp)
    candidates = sorted(data.glob("*-jbpmSessionId.ser"))
    timers = data / "timer-service-data/kie-server.kie-server.EJBTimerScheduler"
    if timers.is_dir():
        candidates.append(timers)
    moved = []
    for item in candidates:
        target.mkdir(parents=True, exist_ok=True)
        shutil.move(str(item), str(target / item.name))
        moved.append(item.name)
    if force:
        marker.unlink(missing_ok=True)
    else:
        marker.write_text(json.dumps(expected, indent=2) + "\n")
    return target if moved else None


def rewrite(path, text):
    """Riscrive sul posto: proprietario e permessi del file restano quelli originali."""
    path.write_text(text)


def apply_configuration(kie_home, env_path, port, password, install_id, driver_jar, stamp):
    module = ensure_module(kie_home, driver_jar)
    xml = kie_home / "standalone/configuration/standalone-full.xml"
    original = xml.read_text()
    updated = configure_datasource(original, port)
    if updated != original:
        rewrite(xml, updated)
    lines = read_env_file(env_path)
    rewrite(env_path, "\n".join(configure_env(lines, password)) + "\n")
    moved = quarantine_foreign_state(kie_home / "standalone/data", install_id, stamp)
    return module, moved


# KIE REST ----------------------------------------------------------------------------
def kie_get(config, path, timeout=20):
    token = base64.b64encode(f"sinergia:{config['kie_password']}".encode()).decode()
    request = urllib.request.Request(
        f"http://127.0.0.1:{config['ports']['kie']}/kie-server/services/rest/server/{path}",
        headers={"Accept": "application/json", "Authorization": "Basic " + token})
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
    with opener.open(request, timeout=timeout) as response:
        return json.loads(response.read())


def active_process_instances(config):
    """Numero di istanze attive in KIE, oppure None se KIE non risponde."""
    try:
        data = kie_get(config, "queries/processes/instances?status=1&page=0&pageSize=1000")
    except Exception:
        return None
    return len(data.get("process-instance", []))


def containers_started(config):
    try:
        data = kie_get(config, "containers")
        items = data["result"]["kie-containers"]["kie-container"]
    except Exception:
        return False
    return bool(items) and all(item.get("status") == "STARTED" for item in items)


def wait_port(port, timeout):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            with socket.create_connection(("127.0.0.1", port), timeout=2):
                return
        except OSError:
            time.sleep(2)
    raise RuntimeError("KIE non ha aperto la porta; consultare journalctl")


def wait_containers(config, timeout):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        if containers_started(config):
            return
        time.sleep(5)
    raise RuntimeError("Container KIE non STARTED entro il tempo previsto")


def save(directory, state):
    temporary = directory / "state.tmp"
    temporary.write_text(json.dumps(state, indent=2) + "\n")
    os.replace(temporary, directory / "state.json")


def stamp_now():
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%SZ")


def restorecon(*paths):
    if shutil.which("restorecon"):
        run(["restorecon", "-RF", *paths])


def start_services(instance, config, selected, timeout):
    for service in selected:
        subprocess.run(["systemctl", "reset-failed", updater.unit(instance, service)],
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    if selected:
        updater.start(instance, config, selected, timeout)


# Modalita ------------------------------------------------------------------------------
def kie_paths(root, conf):
    home = root / "kie"
    xml = home / "standalone/configuration/standalone-full.xml"
    env = conf / "kie.env"
    for path in (xml, env):
        if not path.is_file():
            raise ValueError("Installazione KIE non riconosciuta: manca " + path.name)
    return home, xml, env


def report(db, config, home, xml, env):
    state, install_id = db.state()
    labels = {"absent": "assente", "empty": "vuoto", "installed": "installato",
              "partial": "INCOMPLETO"}
    print(f"Database {DATABASE}: {labels[state]}")
    active = persistence_active(read_env_file(env), xml.read_text())
    print("Configurazione KIE: " + ("PostgreSQL (gia attiva)" if active
                                     else "H2 in memoria (predefinita)"))
    count = active_process_instances(config)
    print("Istanze attive in KIE: " + ("KIE non raggiungibile" if count is None else str(count)))
    return state, install_id, active, count


def execute(args):
    package = args.package.resolve()
    manifest = verify_package(package)
    if args.check:
        print("Integrita pacchetto KIE: OK (schema jBPM %s, driver %s)."
              % (manifest["schema"]["version"], manifest["driver"]["version"]))
        return
    if os.geteuid() != 0:
        raise ValueError("Usare sudo")
    for binary in ("psql", "runuser", "node", "systemctl"):
        if not shutil.which(binary):
            raise ValueError("Strumento mancante: " + binary)
    root, conf, config = updater.preflight(args.instance, recovering=bool(args.rollback))
    for service in ("postgres", "mongo"):
        if not updater.active(args.instance, service):
            raise ValueError("Database non attivo: " + service + "; nessuna modifica")
    home, xml, env = kie_paths(root, conf)
    db = instance_db(config, root)
    modules = package / "tools" if (package / "tools/node_modules/mongodb").is_dir() \
        else root / "release/bin"
    if args.rollback:
        return rollback(args, root, conf, config, home, xml, env)
    state, install_id, active, count = report(db, config, home, xml, env)
    if args.preflight:
        print("Preflight completo: nessun servizio fermato, nessun dato modificato.")
        return
    if args.confirm != args.instance:
        raise ValueError("Richiesto --confirm NOME_ISTANZA")
    os.umask(0o077)
    backups = root / "backups"
    backups.mkdir(exist_ok=True)
    if args.create_db:
        password = runtime_password(conf, create=True)
        maxima = mongo_max_ids(mongo_uri(config), modules, [config["tenant"], "SinergiaEngine"])
        created, install_id = create_database(db, package, password, maxima)
        runtime_check(config, password)
        print((f"Database {DATABASE} installato ({install_id}); id massimi gia usati: "
               + json.dumps(maxima)) if created
              else f"Database {DATABASE} gia installato ({install_id}): nessuna modifica")
        print("KIE non e stato toccato. Passo successivo: --activate.")
        return
    # --activate
    if active:
        print("Persistenza gia attiva: nessuna modifica.")
        return
    if state != "installed":
        raise ValueError(f"Database {DATABASE} non installato (stato: {state}): eseguire prima --create-db")
    if not args.maintenance:
        raise ValueError("Richiesto --maintenance")
    if count is None or count > 0:
        if not args.accept_lost_instances:
            raise ValueError(
                "Istanze KIE attive o non verificabili: con H2 in memoria non sono migrabili e "
                "vanno perse al riavvio. Completarle, oppure ripetere con --accept-lost-instances.")
    password = runtime_password(conf, create=False)
    runtime_check(config, password)
    driver = package / "kie" / manifest["driver"]["file"]
    with (backups / ".kie-persistence.lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        directory = backups / ("kie-persistence-" + stamp_now() + "-" + uuid.uuid4().hex[:8])
        directory.mkdir()
        shutil.copy2(xml, directory / "standalone-full.xml")
        shutil.copy2(env, directory / "kie.env")
        active_before = [s for s in updater.SERVICES if updater.active(args.instance, s)]
        info = {"format": FORMAT, "instance": args.instance, "activeBefore": active_before,
                "activeInstancesBefore": count, "phase": "stopping"}
        save(directory, info)
        print("BACKUP_KIE=" + str(directory), flush=True)
        updater.stop(args.instance)
        updater.command("systemctl", "stop", updater.unit(args.instance, "kie"))
        try:
            info["phase"] = "configuring"
            save(directory, info)
            module, moved = apply_configuration(home, env, config["ports"]["postgres"], password,
                                                install_id, driver, stamp_now())
            if moved:
                print("Timer e id di sessione del vecchio stato spostati in " + str(moved))
            run(["chown", "-R", config["user"] + ":" + config["user"], module.parents[2]])
            restorecon(module.parents[2], xml)
            info["phase"] = "starting"
            save(directory, info)
            updater.command("systemctl", "start", updater.unit(args.instance, "kie"))
            wait_port(config["ports"]["kie"], args.timeout)
            wait_containers(config, args.timeout)
            sessions = db.psql(f"select count(*) from pg_stat_activity where usename = "
                               f"{literal(RUNTIME)} and datname = {literal(DATABASE)};")
            if sessions == "0":
                raise RuntimeError("KIE e attivo ma non usa il database PostgreSQL")
        except Exception:
            info["phase"] = "failed-activation"
            save(directory, info)
            print("Servizi applicativi lasciati fermi. Analizzare: journalctl -u "
                  + updater.unit(args.instance, "kie") + ". Ritorno a H2: --rollback "
                  + str(directory), file=sys.stderr)
            raise
        info["phase"] = "activated"
        save(directory, info)
        print("KIE usa PostgreSQL: container STARTED, sessioni aperte sul database.", flush=True)
        if not args.leave_stopped:
            start_services(args.instance, config, active_before, args.timeout)
        print("Persistenza KIE attivata. BACKUP_KIE=" + str(directory))


def rollback(args, root, conf, config, home, xml, env):
    if not args.maintenance or args.confirm != args.instance:
        raise ValueError("Richiesti --maintenance e --confirm NOME_ISTANZA")
    directory = args.rollback.resolve()
    if (directory.parent != (root / "backups").resolve() or directory.is_symlink()
            or not directory.name.startswith("kie-persistence-")):
        raise ValueError("Usare un backup KIE di questa istanza")
    info = json.loads((directory / "state.json").read_text())
    if info.get("format") != FORMAT or info.get("instance") != args.instance:
        raise ValueError("Backup di un'altra istanza")
    os.umask(0o077)
    with (root / "backups/.kie-persistence.lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        updater.stop(args.instance)
        updater.command("systemctl", "stop", updater.unit(args.instance, "kie"))
        rewrite(xml, (directory / "standalone-full.xml").read_text())
        rewrite(env, (directory / "kie.env").read_text())
        moved = quarantine_foreign_state(home / "standalone/data", None, stamp_now() + "-rollback",
                                         force=True)
        if moved:
            print("Timer e id di sessione del database PostgreSQL spostati in " + str(moved))
        restorecon(xml)
        updater.command("systemctl", "start", updater.unit(args.instance, "kie"))
        wait_port(config["ports"]["kie"], args.timeout)
        info["phase"] = "rolled-back"
        save(directory, info)
        print("KIE di nuovo su H2 in memoria. Il database " + DATABASE + " non e stato toccato.")
        if not args.leave_stopped:
            start_services(args.instance, config, info.get("activeBefore", []), args.timeout)


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--package", type=Path, default=HERE.parent)
    parser.add_argument("--instance", default="test")
    modes = parser.add_mutually_exclusive_group(required=True)
    modes.add_argument("--check", action="store_true")
    modes.add_argument("--preflight", action="store_true")
    modes.add_argument("--create-db", action="store_true")
    modes.add_argument("--activate", action="store_true")
    modes.add_argument("--rollback", type=Path, metavar="BACKUP_KIE")
    parser.add_argument("--maintenance", action="store_true")
    parser.add_argument("--confirm")
    parser.add_argument("--accept-lost-instances", action="store_true")
    parser.add_argument("--leave-stopped", action="store_true")
    parser.add_argument("--timeout", type=int, default=600)
    args = parser.parse_args()
    if args.timeout < 1:
        parser.error("--timeout deve essere positivo")
    execute(args)


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("Operazione non completata: " + str(error) if isinstance(error, (ValueError, RuntimeError))
              else "Operazione non completata: " + type(error).__name__, file=sys.stderr)
        sys.exit(1)
