#!/usr/bin/env python3
"""Guarded Replit -> existing native Rocky instance database migration."""
import argparse
import datetime
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
from urllib.parse import quote, urlsplit
import uuid

APPLICATIONS = (
    "admin-ui", "client-ui", "client-doc-ui", "sinergia-client-doc", "sinergia-client-api", "sinergia-api", "sinergia-core",
    "sinergia-client", "sinergia-engine", "sinergia-entity",
    "sinergia-configurator", "sinergia-user-manager", "communicator",
    "log-manager", "kie", "business-central",
)
TECHNICAL_TABLES = (
    "sinergia_configurator.cfz_sis_fwk_tab",
    "sinergia_configurator.cfz_ser_eml_tab",
)


def sha(path):
    h = hashlib.sha256()
    with Path(path).open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def verify_package(package):
    files = {}
    for line in (package / "SHA256SUMS").read_text().splitlines():
        match = re.fullmatch(r"([a-f0-9]{64})  (.+)", line)
        if not match:
            raise RuntimeError("Manifest checksum non valido")
        relative = Path(match[2])
        target = package / relative
        if relative.is_absolute() or ".." in relative.parts or target.is_symlink():
            raise RuntimeError("Percorso non sicuro nel pacchetto")
        if relative.as_posix() in files or not target.is_file() or sha(target) != match[1]:
            raise RuntimeError("Checksum errato o file duplicato")
        files[relative.as_posix()] = match[1]
    actual = {p.relative_to(package).as_posix() for p in package.rglob("*") if p.is_file()}
    if actual != set(files) | {"SHA256SUMS"} or not files:
        raise RuntimeError("File aggiuntivi/mancanti nel pacchetto")
    manifest = json.loads((package / "manifest.json").read_text())
    if manifest["format"] != "sinergia-replit-rocky-db-v1" or manifest["tenant"] != "master":
        raise RuntimeError("Formato o tenant non supportato")
    return manifest


def valid_url(value):
    url = urlsplit(value)
    if (url.scheme not in ("http", "https") or not url.hostname or url.username or
            url.password or url.query or url.fragment or url.hostname in ("localhost", "127.0.0.1", "::1")
            or any(c in value for c in "'\"\n\r<>\\") or not value.endswith("/")):
        raise ValueError("Indicare l'URL completo del Client Rocky, con / finale, senza credenziali")
    return value


def identifier(value):
    if not re.fullmatch(r"[a-zA-Z_][a-zA-Z0-9_]{0,62}", value):
        raise ValueError("Identificativo SQL non valido")
    return '"' + value + '"'


def safe_run(command, *, data=None, output=None):
    env = {k: v for k, v in os.environ.items() if not k.startswith("PG") and
           k not in ("MONGODB_URI", "SPRING_DATA_MONGODB_URI", "NODE_OPTIONS")}
    result = subprocess.run([str(v) for v in command], input=data,
                            stdout=output if output else subprocess.PIPE,
                            stderr=subprocess.PIPE, env=env)
    if result.returncode:
        raise RuntimeError("Comando fallito: " + Path(command[0]).name +
                           "; servizi lasciati fermi, dettagli riservati omessi")
    return result.stdout


class Rocky:
    def __init__(self, name, helper):
        if not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", name):
            raise ValueError("Nome istanza non valido")
        self.root = Path("/opt") / ("sinergia-" + name)
        self.conf = Path("/etc/sinergia") / name
        self.c = json.loads((self.conf / "instance.json").read_text())
        if self.c["name"] != name or self.c["tenant"] != "master" or not (self.conf / "READY").is_file():
            raise RuntimeError("Istanza pronta master richiesta")
        identifier(self.c["database"])
        self.helper = helper
        self.prefix = ["runuser", "-u", self.c["user"], "--"]
        self.connection = ["-h", self.root / "data/socket", "-p", self.c["ports"]["postgres"],
                           "-U", "postgres", "-w"]
        self.uri = (f"mongodb://installer:{quote(self.c['mongo_admin_password'], safe='')}"
                    f"@127.0.0.1:{self.c['ports']['mongo']}/"
                    "?authSource=admin&replicaSet=sinergia&directConnection=true")
        self.modules = self.root / "release/bin"

    def pg(self, sql, database="postgres"):
        return safe_run(self.prefix + ["psql", *self.connection, "-X", "-qAt",
                        "-v", "ON_ERROR_STOP=1", "-d", database], data=sql.encode()).decode()

    def dump(self, database, file):
        # Let the instance OS user write to stdout; the root process owns backup files.
        with file.open("wb") as stream:
            safe_run(self.prefix + ["pg_dump", *self.connection, "-d", database,
                     "-Fc", "--no-owner", "--no-acl"], output=stream)
        safe_run(["pg_restore", "--list", file])

    def mongo(self, action, **kwargs):
        payload = dict(action=action, uri=self.uri, modules=str(self.modules),
                       tenant=self.c["tenant"], **kwargs)
        safe_run(["node", self.helper], data=json.dumps(payload).encode())

    def restore_pg(self, database, file):
        self.pg(f"CREATE DATABASE {identifier(database)} OWNER sinergia;")
        # Root's 0700 backup is not readable by instance OS user: stream via stdin.
        data = file.read_bytes()
        safe_run(self.prefix + ["pg_restore", *self.connection, "-d", database,
                 "--role=sinergia", "--no-owner", "--no-acl", "--exit-on-error",
                 "--single-transaction"], data=data)

    def stop(self):
        active = []
        for service in APPLICATIONS:
            unit = f"sinergia-{self.c['name']}-{service}.service"
            if subprocess.run(["systemctl", "is-active", "--quiet", unit],
                              stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL).returncode == 0:
                active.append(unit)
        if active:
            safe_run(["systemctl", "stop", *active])
        for service in APPLICATIONS:
            unit = f"sinergia-{self.c['name']}-{service}.service"
            if subprocess.run(["systemctl", "is-active", "--quiet", unit],
                              stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL).returncode == 0:
                raise RuntimeError("Un servizio applicativo e ancora attivo")
        for service in ("postgres", "mongo"):
            safe_run(["systemctl", "is-active", "--quiet",
                      f"sinergia-{self.c['name']}-{service}.service"])
        return active


def technical_rows(rocky):
    result = {}
    for table in TECHNICAL_TABLES:
        result[table] = json.loads(rocky.pg(
            f"SELECT coalesce(json_agg(t),'[]'::json) FROM {table} t;",
            rocky.c["database"]))
    if any(not rows for rows in result.values()):
        raise RuntimeError("Configurazione tecnica engine/SMTP Rocky assente")
    return result


def corrections(rocky, database, technical, client_url):
    # JSON records preserve SQL nulls/types. Match stable organization and config ID.
    sql = ["BEGIN;"]
    for table, rows in technical.items():
        if not rows:
            continue
        delimiter = "$cfg_" + uuid.uuid4().hex + "$"
        columns = list(rows[0])
        primary = columns[0]
        if any(list(row) != columns for row in rows):
            raise RuntimeError("Schema configurazione tecnica non uniforme")
        incoming = json.dumps(rows, ensure_ascii=False)
        sql += [f"CREATE TEMP TABLE cfg_import AS SELECT * FROM "
                f"json_populate_recordset(NULL::{table},{delimiter}{incoming}{delimiter});",
                f"DO $$ BEGIN IF EXISTS (SELECT 1 FROM {table} s LEFT JOIN cfg_import d "
                f"ON s.{primary}=d.{primary} AND s.ide_ppo IS NOT DISTINCT FROM d.ide_ppo WHERE d.{primary} IS NULL) "
                "THEN RAISE EXCEPTION 'Configurazione destinazione mancante'; END IF; END; $$;",
                f"UPDATE {table} s SET " +
                ",".join(f"{col}=d.{col}" for col in columns if col not in (primary, "ide_ppo")) +
                f" FROM cfg_import d WHERE s.{primary}=d.{primary} AND s.ide_ppo IS NOT DISTINCT FROM d.ide_ppo;",
                "DROP TABLE cfg_import;"]
    sql += ["UPDATE sinergia_configurator.cfz_ser_eml_tab SET flg_att='0';",
            "UPDATE sinergia_configurator.ana_tmt_tab SET tmt=replace(tmt,"
            "'http://localhost/zoon/','" + client_url + "');",
            "COMMIT;"]
    rocky.pg("\n".join(sql), database)


def audit_pg(rocky, database):
    """Exact logical signatures privately compared; no data/hash values printed."""
    tables = json.loads(rocky.pg("""
      SELECT coalesce(json_agg(n.nspname||'.'||c.relname ORDER BY n.nspname,c.relname),'[]')
      FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
      WHERE c.relkind='r' AND n.nspname NOT LIKE 'pg_%' AND n.nspname<>'information_schema';
    """, database))
    signatures = {}
    for table in tables:
        if not re.fullmatch(r"[a-zA-Z0-9_.]+", table):
            raise RuntimeError("Tabella non supportata")
        data = rocky.pg(
            f"SELECT row_to_json(t)::text FROM {table} t ORDER BY row_to_json(t)::text COLLATE \"C\";",
            database)
        signatures[table] = hashlib.sha256(data.encode()).hexdigest()
    sequences = rocky.pg("""
      SELECT schemaname,sequencename,start_value,min_value,max_value,increment_by,cycle,
      cache_size,last_value FROM pg_sequences
      WHERE schemaname NOT LIKE 'pg_%' ORDER BY schemaname,sequencename;
    """, database)
    # Include is_called (pg_sequences.last_value alone does not preserve it).
    names = rocky.pg("SELECT schemaname||'.'||sequencename FROM pg_sequences "
                    "WHERE schemaname NOT LIKE 'pg_%' ORDER BY 1;", database).splitlines()
    for name in names:
        if not re.fullmatch(r"[a-zA-Z0-9_.]+", name):
            raise RuntimeError("Sequenza non supportata")
        sequences += name + rocky.pg(f"SELECT last_value,is_called FROM {name};", database)
    schema = rocky.pg("""
      SELECT n.nspname,c.relname,a.attname,format_type(a.atttypid,a.atttypmod),a.attnotnull,
      coalesce(pg_get_expr(d.adbin,d.adrelid),'')
      FROM pg_attribute a JOIN pg_class c ON c.oid=a.attrelid
      JOIN pg_namespace n ON n.oid=c.relnamespace
      LEFT JOIN pg_attrdef d ON d.adrelid=c.oid AND d.adnum=a.attnum
      WHERE c.relkind='r' AND a.attnum>0 AND NOT a.attisdropped
      AND n.nspname NOT LIKE 'pg_%' AND n.nspname<>'information_schema'
      ORDER BY n.nspname,c.relname,a.attnum;
      SELECT schemaname,tablename,indexname,indexdef FROM pg_indexes
      WHERE schemaname NOT LIKE 'pg_%' ORDER BY schemaname,tablename,indexname;
      SELECT n.nspname,c.relname,p.conname,pg_get_constraintdef(p.oid)
      FROM pg_constraint p JOIN pg_class c ON c.oid=p.conrelid
      JOIN pg_namespace n ON n.oid=c.relnamespace
      WHERE n.nspname NOT LIKE 'pg_%' ORDER BY 1,2,3;
    """, database)
    return dict(tables=signatures, sequences=sequences, schema=schema)


def switch_pg(rocky, stage, previous):
    live = rocky.c["database"]
    # No active clients allowed: refuse instead of killing arbitrary sessions.
    if rocky.pg("SELECT count(*) FROM pg_stat_activity WHERE datname IN "
                f"('{live}','{stage}') AND pid<>pg_backend_pid();").strip() != "0":
        raise RuntimeError("Connessioni SQL ancora aperte; nessuna sostituzione eseguita")
    rocky.pg(f"BEGIN; ALTER DATABASE {identifier(live)} RENAME TO {identifier(previous)}; "
             f"ALTER DATABASE {identifier(stage)} RENAME TO {identifier(live)}; COMMIT;")


def backup_destination(rocky, directory, active):
    directory.mkdir(mode=0o700, parents=True, exist_ok=False)
    (directory / "recovery.json").write_text(json.dumps({
        "instance": rocky.c["name"], "database": rocky.c["database"],
        "servicesPreviouslyActive": active, "phase": "backup-started",
        "createdUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
    }, indent=2))
    rocky.dump(rocky.c["database"], directory / "postgres.dump")
    rocky.mongo("export", directory=str(directory / "mongo"),
                databases=["master", "SinergiaEngine"])
    shutil.copytree(rocky.conf, directory / "config")
    for relative in ("business-data", "kie/standalone/data",
                     "business-central/standalone/data", "maven"):
        source = rocky.root / relative
        if not source.is_dir():
            raise RuntimeError("Stato Rocky da salvare assente: " + relative)
        shutil.copytree(source, directory / "state" / relative, symlinks=True)
    data_dir = directory / "state/data"
    data_dir.mkdir(parents=True)
    for file in (rocky.root / "data").iterdir():
        if file.is_file() and file.suffix in (".xml", ".json"):
            shutil.copy2(file, data_dir / file.name)
    files = sorted(p for p in directory.rglob("*") if p.is_file() and
                   p.name not in ("recovery.json", "SHA256SUMS"))
    (directory / "SHA256SUMS").write_text("".join(
        f"{sha(p)}  {p.relative_to(directory)}\n" for p in files))


def recovery_verify(directory):
    for line in (directory / "SHA256SUMS").read_text().splitlines():
        h, relative = line.split("  ", 1)
        file = directory / relative
        if not file.resolve().is_relative_to(directory.resolve()) or sha(file) != h:
            raise RuntimeError("Backup di ritorno corrotto")


def execute(args):
    os.umask(0o077)
    package = args.package.resolve()
    manifest = verify_package(package)
    if args.check:
        print("Integrita pacchetto: OK. Nessuna modifica ai database.")
        print("Sorgente:", manifest["postgresDatabase"], "; tenant:", manifest["tenant"])
        return
    if os.geteuid() != 0:
        raise RuntimeError("Usare sudo")
    if not args.maintenance or not args.ack_workflow_excluded:
        raise RuntimeError("Richiesti --maintenance e --ack-workflow-excluded")
    if args.confirm_replace != args.instance:
        raise RuntimeError("--confirm-replace deve coincidere con --instance")
    if not args.rollback:
        valid_url(args.client_url or "")
    for binary in ("psql", "pg_dump", "pg_restore", "runuser", "node", "systemctl"):
        if not shutil.which(binary):
            raise RuntimeError("Strumento mancante: " + binary)
    rocky = Rocky(args.instance, package / "bin/mongo-transfer.cjs")
    if int(rocky.pg("SHOW server_version_num;").strip()) // 10000 != 16:
        raise RuntimeError("Questa procedura richiede PostgreSQL 16")
    rocky.mongo("check")
    # Lock prevents two operator processes interleaving across both DB engines.
    import fcntl
    with (rocky.conf / "database-migration.lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        active = rocky.stop()
        stamp = uuid.uuid4().hex[:12]
        recovery = rocky.root / "backups" / ("pre-replit-" + stamp)
        print("Servizi applicativi fermi. Backup preventivo:", recovery, flush=True)
        backup_destination(rocky, recovery, active)
        journal = json.loads((recovery / "recovery.json").read_text())
        journal["phase"] = "backup-complete"
        (recovery / "recovery.json").write_text(json.dumps(journal, indent=2))
        source = package / "data"
        if args.rollback:
            source = args.rollback.resolve()
            old = json.loads((source / "recovery.json").read_text())
            if old["instance"] != args.instance or old["database"] != rocky.c["database"]:
                raise RuntimeError("Backup di ritorno di un'altra istanza")
            recovery_verify(source)
        work = recovery / "prepared"
        work.mkdir()
        shutil.copy2(source / "postgres.dump", work / "postgres.dump")
        shutil.copytree(source / "mongo", work / "mongo")
        stage = "sinergia_mig_" + stamp
        previous = "sinergia_previous_" + stamp
        mapping = {"master": stage + "_master", "SinergiaEngine": stage + "_engine"}
        journal.update(stage=stage, previousDatabase=previous, mapping=mapping, phase="staging")
        (recovery / "recovery.json").write_text(json.dumps(journal, indent=2))
        if not args.rollback:
            technical = technical_rows(rocky)
            rocky.mongo("overlay", directory=str(work / "mongo"))
        rocky.restore_pg(stage, work / "postgres.dump")
        if not args.rollback:
            corrections(rocky, stage, technical, args.client_url)
        rocky.dump(stage, work / "postgres.dump")
        expected = audit_pg(rocky, stage)
        # Test the corrected dump too, not just the original restore.
        rehearsal = stage + "_verify"
        rocky.restore_pg(rehearsal, work / "postgres.dump")
        if audit_pg(rocky, rehearsal) != expected:
            raise RuntimeError("Verifica PostgreSQL preparato fallita")
        rocky.pg(f"DROP DATABASE {identifier(rehearsal)};")
        rocky.mongo("restore", directory=str(work / "mongo"), mapping=mapping)
        rocky.mongo("verify", directory=str(work / "mongo"), mapping=mapping)
        journal["phase"] = "staging-verified"
        (recovery / "recovery.json").write_text(json.dumps(journal, indent=2))
        # Databases cannot commit together. Record phase BEFORE the irreversible step.
        journal["phase"] = "switch-started"
        (recovery / "recovery.json").write_text(json.dumps(journal, indent=2))
        switch_pg(rocky, stage, previous)
        journal["phase"] = "postgres-switched"
        (recovery / "recovery.json").write_text(json.dumps(journal, indent=2))
        live = {"master": "master", "SinergiaEngine": "SinergiaEngine"}
        rocky.mongo("restore", directory=str(work / "mongo"), mapping=live, allowLive=True)
        rocky.mongo("verify", directory=str(work / "mongo"), mapping=live)
        if audit_pg(rocky, rocky.c["database"]) != expected:
            raise RuntimeError("Verifica finale PostgreSQL fallita")
        rocky.mongo("drop-stage", databases=list(mapping.values()))
        journal["phase"] = "complete"
        (recovery / "recovery.json").write_text(json.dumps(journal, indent=2))
        print("Ripristino e confronto dati: OK.")
        print("Database SQL precedente conservato:", previous)
        print("Backup di ritorno:", recovery)
        print("Servizi lasciati FERMI. Eseguire il collaudo e l'avvio come da manuale.")
        print("Email disabilitate" if not args.rollback else "Configurazioni DB originali ripristinate")


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--package", type=Path, default=Path(__file__).resolve().parent.parent)
    p.add_argument("--instance", default="test")
    p.add_argument("--check", action="store_true")
    p.add_argument("--maintenance", action="store_true")
    p.add_argument("--ack-workflow-excluded", action="store_true")
    p.add_argument("--confirm-replace")
    p.add_argument("--client-url")
    p.add_argument("--rollback", type=Path)
    args = p.parse_args()
    try:
        execute(args)
    except RuntimeError as error:
        # These messages are authored above; no driver exception text is propagated.
        p.exit(1, "ERRORE: " + str(error) + ". Non avviare i servizi dopo un errore "
               "di manutenzione; consultare il manuale di ritorno.\n")
    except Exception:
        # Never echo subprocess output, config, connection strings or query payloads.
        p.exit(1, "ERRORE: procedura non completata. Non avviare i servizi. "
               "Consultare recovery.json nel backup preventivo e il manuale di ritorno. "
               "Dettagli riservati omessi.\n")


if __name__ == "__main__":
    main()