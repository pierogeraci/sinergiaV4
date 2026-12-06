#!/usr/bin/env python3
"""Persistenza KIE su PostgreSQL per l'ambiente Replit.

  install  operazione esplicita e unica: crea ruoli e database `sinergia_jbpm`
           con lo script SQL ufficiale jBPM 7.74.1 (variante bytea). Non
           cancella mai nulla: un database parziale va esaminato a mano.
  prepare  eseguito a ogni avvio di KIE: verifica il database installato,
           installa il driver come modulo WildFly, scrive il datasource nella
           configurazione (esclusa da Git) e mette in quarantena timer e id di
           sessione che appartengono a un altro database (es. H2 in memoria).

Nessun fallback su H2: se il database non e' installato KIE non parte.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.request
import uuid
import zipfile

ROOT = Path(__file__).resolve().parents[1]
CACHE = ROOT / "runtime/cache"
WF = CACHE / "wildfly-26.1.3.Final"
PG_HOST, PG_PORT = "127.0.0.1", os.environ.get("SINERGIA_WORKSPACE_PG_PORT", "55433")
DATABASE = "sinergia_jbpm"
OWNER = "sinergia_jbpm_owner"   # proprietario dello schema, senza login
RUNTIME = "sinergia_jbpm"       # utente di KIE: solo DML, nessun DDL
DS_NAME = "SinergiaJbpmDS"
DS_JNDI = "java:jboss/datasources/" + DS_NAME
INSTALL_PREFIX = "sinergia-kie-install:"
MONGO_URL = "mongodb://127.0.0.1:" + os.environ.get("SINERGIA_WORKSPACE_MONGO_PORT", "27029") + "/?directConnection=true&serverSelectionTimeoutMS=5000"
CENTRAL = "https://repo.maven.apache.org/maven2/"
DRIVER = {
    "url": CENTRAL + "org/postgresql/postgresql/42.7.14/postgresql-42.7.14.jar",
    "file": "postgresql-42.7.14.jar",
    "sha256": "73914527305a40cce504b0d3d90b23caf565136912d607ae8ae7c5895512332c",
}
DDL = {
    "url": CENTRAL + "org/jbpm/jbpm-db-scripts/7.74.1.Final/jbpm-db-scripts-7.74.1.Final.jar",
    "file": "jbpm-db-scripts-7.74.1.Final.jar",
    "sha256": "d99b21f47772393b47831474c44cf454100f442bdde72444a5bf57ecde427df2",
    "entry": "db/ddl-scripts/postgresql/postgresql-bytea-jbpm-schema.sql",
}
# Sequenze i cui valori finiscono negli item Sinergia (taskSummary, TaskDocument).
SEQUENCES = {"processInstance": "process_instance_info_id_seq", "task": "task_id_seq"}


class Failure(Exception):
    pass


def sha256(path):
    digest = hashlib.sha256()
    with open(path, "rb") as stream:
        for block in iter(lambda: stream.read(1 << 20), b""):
            digest.update(block)
    return digest.hexdigest()


def fetch(artifact):
    """Scarica nella cache solo se assente o alterato; il checksum e' fissato."""
    target = CACHE / "kie-persistence" / artifact["file"]
    if target.is_file() and sha256(target) == artifact["sha256"]:
        return target
    target.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=target.parent, delete=False) as tmp:
        with urllib.request.urlopen(artifact["url"], timeout=120) as response:
            shutil.copyfileobj(response, tmp)
    if sha256(tmp.name) != artifact["sha256"]:
        os.unlink(tmp.name)
        raise Failure("Checksum non valido per " + artifact["file"])
    os.replace(tmp.name, target)
    return target


def psql(sql, database="postgres", user="postgres", single=False):
    args = ["psql", "-h", PG_HOST, "-p", PG_PORT, "-U", user, "-d", database,
            "-X", "-q", "-At", "--no-password", "-v", "ON_ERROR_STOP=1"]
    if single:
        args.append("--single-transaction")
    result = subprocess.run(args + ["-f", "-"], input=sql, text=True,
                            capture_output=True)
    if result.returncode != 0:
        raise Failure("psql (" + database + "): " + result.stderr.strip()[-800:])
    return result.stdout.strip()


def wait_postgres(seconds):
    deadline = time.monotonic() + seconds
    while time.monotonic() < deadline:
        ready = subprocess.run(["pg_isready", "-h", PG_HOST, "-p", PG_PORT,
                                "-U", "postgres", "-d", "postgres"],
                               capture_output=True)
        if ready.returncode == 0:
            return
        time.sleep(2)
    raise Failure("PostgreSQL non disponibile su %s:%s" % (PG_HOST, PG_PORT))


def install_state():
    """('absent'|'empty'|'installed'|'partial', install_id)."""
    exists = psql("select 1 from pg_database where datname = '%s';" % DATABASE)
    if exists != "1":
        return "absent", None
    comment = psql("select coalesce(shobj_description(oid, 'pg_database'), '') "
                   "from pg_database where datname = '%s';" % DATABASE)
    tables = int(psql("select count(*) from pg_tables where schemaname = 'public';",
                      database=DATABASE))
    marker = psql("select to_regclass('public.processinstanceinfo') is not null;",
                  database=DATABASE)
    if comment.startswith(INSTALL_PREFIX) and marker == "t":
        return "installed", comment[len(INSTALL_PREFIX):]
    if tables == 0 and not comment:
        return "empty", None
    return "partial", None


def mongo_max_ids():
    """Id massimi di istanze e task gia' citati dagli item Sinergia."""
    script = r"""
const { MongoClient } = require('mongodb');
(async () => {
  const client = new MongoClient(process.argv[1]);
  await client.connect();
  const fields = { processInstance: ['taskSummary.processInstanceId', 'processInstanceId'],
                   task: ['taskSummary.taskId', 'jbpmId'] };
  const result = { processInstance: 0, task: 0 };
  const names = (await client.db('admin').admin().listDatabases()).databases
    .map(d => d.name).filter(n => !['admin', 'local', 'config'].includes(n));
  for (const name of names) {
    const db = client.db(name);
    for (const col of await db.listCollections({ type: 'collection' }, { nameOnly: true }).toArray()) {
      for (const [kind, list] of Object.entries(fields)) for (const f of list) {
        const r = await db.collection(col.name).aggregate([
          { $match: { [f]: { $type: 'number' } } },
          { $group: { _id: null, max: { $max: '$' + f } } }]).toArray();
        if (r.length && Number(r[0].max) > result[kind]) result[kind] = Number(r[0].max);
      }
    }
  }
  console.log(JSON.stringify(result));
  await client.close();
})().catch(e => { console.error(e.message); process.exit(1); });
"""
    result = subprocess.run(["node", "-e", script, MONGO_URL], text=True,
                            capture_output=True, cwd=ROOT / "runtime")
    if result.returncode != 0:
        raise Failure("Lettura id da MongoDB fallita: " + result.stderr.strip()[-400:])
    return json.loads(result.stdout)


def install():
    wait_postgres(60)
    state, install_id = install_state()
    if state == "installed":
        print("Database %s gia' installato (%s): nessuna modifica" % (DATABASE, install_id))
        return
    if state == "partial":
        raise Failure("Database %s presente ma incompleto: esaminarlo a mano, "
                      "nessuna cancellazione automatica" % DATABASE)
    with zipfile.ZipFile(fetch(DDL)) as archive:
        schema = archive.read(DDL["entry"]).decode("utf-8")
    fetch(DRIVER)
    maxima = mongo_max_ids()
    psql("""
do $$ begin
  if not exists (select 1 from pg_roles where rolname = '%(owner)s') then
    create role %(owner)s nologin;
  end if;
  if not exists (select 1 from pg_roles where rolname = '%(runtime)s') then
    create role %(runtime)s login;
  end if;
end $$;
""" % {"owner": OWNER, "runtime": RUNTIME})
    if state == "absent":
        psql("create database %s owner %s template template0 encoding 'UTF8';"
             % (DATABASE, OWNER))
    install_id = str(uuid.uuid4())
    alignment = "".join(
        "select setval('%s', %d);\n" % (SEQUENCES[kind], value)
        for kind, value in maxima.items() if value > 0)
    psql("""
revoke all on database %(db)s from public;
grant connect, temporary on database %(db)s to %(runtime)s;
revoke create on schema public from public;
grant usage on schema public to %(runtime)s;
set role %(owner)s;
%(schema)s
reset role;
grant select, insert, update, delete on all tables in schema public to %(runtime)s;
grant usage, select, update on all sequences in schema public to %(runtime)s;
%(alignment)s
comment on database %(db)s is '%(prefix)s%(id)s';
""" % {"db": DATABASE, "runtime": RUNTIME, "owner": OWNER, "schema": schema,
       "alignment": alignment, "prefix": INSTALL_PREFIX, "id": install_id},
         database=DATABASE, single=True)
    print("Database %s installato (%s); id massimi gia' usati: %s"
          % (DATABASE, install_id, json.dumps(maxima)))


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

DATASOURCE_XML = """<datasource jndi-name="%(jndi)s" pool-name="%(pool)s" enabled="true" use-java-context="true">
                    <connection-url>jdbc:postgresql://%(host)s:%(port)s/%(db)s</connection-url>
                    <driver>postgresql</driver>
                    <pool>
                        <min-pool-size>1</min-pool-size>
                        <max-pool-size>10</max-pool-size>
                    </pool>
                    <security>
                        <user-name>%(user)s</user-name>
                    </security>
                    <validation>
                        <valid-connection-checker class-name="org.jboss.jca.adapters.jdbc.extensions.postgres.PostgreSQLValidConnectionChecker"/>
                        <background-validation>true</background-validation>
                        <exception-sorter class-name="org.jboss.jca.adapters.jdbc.extensions.postgres.PostgreSQLExceptionSorter"/>
                    </validation>
                </datasource>""" % {"jndi": DS_JNDI, "pool": DS_NAME, "host": PG_HOST,
                                    "port": PG_PORT, "db": DATABASE, "user": RUNTIME}

DRIVER_XML = """<driver name="postgresql" module="org.postgresql">
                        <xa-datasource-class>org.postgresql.xa.PGXADataSource</xa-datasource-class>
                    </driver>"""


def ensure_module(wildfly, driver_jar):
    directory = wildfly / "modules/org/postgresql/main"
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


def configure_datasource(text):
    """Sostituisce o inserisce datasource e driver; idempotente sul testo."""
    if text.count("<subsystem xmlns=\"urn:jboss:domain:datasources:") != 1:
        raise Failure("Sottosistema datasources non riconosciuto")
    block = re.compile(r'<datasource jndi-name="%s".*?</datasource>' % re.escape(DS_JNDI), re.S)
    found = block.findall(text)
    if len(found) > 1:
        raise Failure("Datasource %s duplicato nella configurazione" % DS_NAME)
    if found:
        text = block.sub(lambda _: DATASOURCE_XML, text)
    else:
        if text.count("                <drivers>") != 1:
            raise Failure("Sezione <drivers> non riconosciuta")
        text = text.replace("                <drivers>",
                            "                " + DATASOURCE_XML + "\n                <drivers>")
    driver = re.compile(r'<driver name="postgresql" module="org.postgresql">.*?</driver>', re.S)
    found = driver.findall(text)
    if len(found) > 1:
        raise Failure("Driver postgresql duplicato nella configurazione")
    if found:
        text = driver.sub(lambda _: DRIVER_XML, text)
    else:
        if text.count("                </drivers>") != 1:
            raise Failure("Sezione </drivers> non riconosciuta")
        text = text.replace("                </drivers>",
                            "                    " + DRIVER_XML + "\n                </drivers>")
    return text


def quarantine_foreign_state(data, install_id, stamp):
    """Timer e id di sessione restano validi solo per il database che li ha creati."""
    marker = data / "sinergia-kie-persistence.json"
    expected = {"database": DATABASE, "installId": install_id}
    if marker.is_file() and json.loads(marker.read_text()) == expected:
        return None
    moved = []
    target = data / ("quarantena-kie-" + stamp)
    candidates = sorted(data.glob("*-jbpmSessionId.ser"))
    timers = data / "timer-service-data/kie-server.kie-server.EJBTimerScheduler"
    if timers.is_dir():
        candidates.append(timers)
    for item in candidates:
        target.mkdir(parents=True, exist_ok=True)
        shutil.move(str(item), str(target / item.name))
        moved.append(item.name)
    marker.write_text(json.dumps(expected, indent=2) + "\n")
    return target if moved else None


def prepare():
    wait_postgres(120)
    state, install_id = install_state()
    if state != "installed":
        raise Failure("Persistenza KIE non installata (stato: %s). Eseguire una volta: "
                      "python3 sinergia-infra/scripts/replit_kie_persistence.py install"
                      % state)
    psql("select count(*) from processinstanceinfo;", database=DATABASE, user=RUNTIME)
    ensure_module(WF, fetch(DRIVER))
    configuration = WF / "standalone/configuration/standalone-full.xml"
    original = configuration.read_text()
    updated = configure_datasource(original)
    if updated != original:
        configuration.write_text(updated)
    stamp = time.strftime("%Y%m%dT%H%M%SZ", time.gmtime())
    moved = quarantine_foreign_state(WF / "standalone/data", install_id, stamp)
    if moved:
        print("Timer e id di sessione di un altro database spostati in " + str(moved))
    print("Persistenza KIE pronta: %s -> %s (%s)" % (DS_JNDI, DATABASE, install_id))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("command", choices=["install", "prepare"])
    args = parser.parse_args()
    try:
        install() if args.command == "install" else prepare()
    except Failure as error:
        print(str(error), file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    main()
