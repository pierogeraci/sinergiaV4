#!/usr/bin/env python3
"""Aggiornamento Rocky: backup DB, correzione schema verificata, poi build.

Ordine fisso, con servizi applicativi fermi dall'inizio alla fine:
1. backup PostgreSQL (tutti i database) e MongoDB (tenant e SinergiaEngine);
2. verifica del backup: MongoDB confrontato con il live, PostgreSQL ripristinato
   in un database temporaneo e confrontato tabella per tabella;
3. correzioni di schema mancanti rispetto alla versione installata, ciascuna
   in una transazione e solo se la sonda riconosce lo stato precedente;
4. verifica che righe, contenuti e sequenze PostgreSQL e documenti MongoDB
   siano identici a prima della correzione;
5. sostituzione dei build con update-code.py e riavvio dei servizi.

KIE, Business Central, Keycloak, configurazioni, credenziali e SELinux non
vengono toccati. Nessun valore di documenti o credenziali viene stampato.
"""
import argparse
import datetime
import fcntl
import importlib.util
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
from urllib.parse import quote
import uuid

HERE = Path(__file__).resolve().parent
# Il pacchetto e verificato file per file: niente __pycache__ accanto agli script.
sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("update_code", HERE / "update-code.py")
updater = importlib.util.module_from_spec(spec)
spec.loader.exec_module(updater)

SCHEMA_FORMAT = "sinergia-rocky-schema-update-v1"
DATA_FORMAT = "sinergia-rocky-data-backup-v1"
MONGO_DATABASES = ("SinergiaEngine",)  # il tenant viene aggiunto dall'istanza
# Persistenza KIE (kie-persistence.py): KIE resta attivo e scrive durante
# l'aggiornamento, quindi non e confrontabile prima/dopo. Ne viene salvato solo un dump.
KIE_DATABASES = ("sinergia_jbpm",)


def run(command, *, data=None, output=None):
    # Errori di driver/strumenti possono contenere password o valori: non mostrarli.
    env = {k: v for k, v in os.environ.items() if not k.startswith("PG") and
           k not in ("MONGODB_URI", "SPRING_DATA_MONGODB_URI", "NODE_OPTIONS")}
    result = subprocess.run([str(v) for v in command], input=data,
                            stdout=output if output is not None else subprocess.PIPE,
                            stderr=subprocess.PIPE, env=env)
    if result.returncode:
        states = re.findall(rb"ERROR:\s+([0-9A-Z]{5})", result.stderr or b"")
        raise RuntimeError("Comando fallito: " + Path(str(command[0])).name
                           + (" SQLSTATE=" + ",".join(s.decode() for s in states) if states else "")
                           + "".join(" [" + m.decode(errors="replace").strip()[:300] + "]"
                                     for m in re.findall(rb"^MOTIVO: .*$", result.stderr or b"", re.M))
                           + " exit=" + str(result.returncode)
                           + "; dettagli riservati omessi")
    return result.stdout


def literal(value):
    return "'" + value.replace("'", "''") + "'"


def identifier(value):
    if not re.fullmatch(r"[a-zA-Z_][a-zA-Z0-9_]{0,62}", value):
        raise ValueError("Nome database non supportato: " + value)
    return '"' + value + '"'


class Target:
    """Accesso ai database dell'istanza; parametrizzato per i test."""

    def __init__(self, *, prefix, connection, database, tenant, mongo_uri, modules, helper):
        self.prefix = [str(p) for p in prefix]
        self.connection = [str(c) for c in connection]
        self.database = database
        self.tenant = tenant
        self.mongo_uri = mongo_uri
        self.modules = str(modules)
        self.helper = str(helper)
        self.added_columns = set()  # "schema.tabella.colonna" aggiunte dalle correzioni di schema

    @classmethod
    def instance(cls, name, package):
        root, conf = updater.paths(name)
        c = json.loads((conf / "instance.json").read_text())
        if c.get("name") != name:
            raise ValueError("Configurazione di un'altra istanza")
        identifier(c["database"])
        tools = package / "tools"
        modules = tools if (tools / "node_modules/mongodb").is_dir() else root / "release/bin"
        return cls(
            prefix=["runuser", "-u", c["user"], "--"],
            connection=["-h", root / "data/socket", "-p", c["ports"]["postgres"], "-U", "postgres", "-w"],
            database=c["database"], tenant=c["tenant"],
            mongo_uri=(f"mongodb://installer:{quote(c['mongo_admin_password'], safe='')}"
                       f"@127.0.0.1:{c['ports']['mongo']}/"
                       "?authSource=admin&replicaSet=sinergia&directConnection=true"),
            modules=modules, helper=package / "bin/mongo-transfer.cjs")

    # PostgreSQL -------------------------------------------------------------
    def psql(self, sql, database="postgres"):
        return run(self.prefix + ["psql", *self.connection, "-X", "-qAt", "-v", "ON_ERROR_STOP=1",
                                  "-d", database], data=sql.encode()).decode()

    def psql_transaction(self, sql, database):
        run(self.prefix + ["psql", *self.connection, "-X", "-q", "-1", "-v", "ON_ERROR_STOP=1",
                           "-d", database], data=sql.encode())

    def databases(self):
        rows = self.psql("SELECT datname, datallowconn FROM pg_database "
                         "WHERE NOT datistemplate ORDER BY datname;").splitlines()
        result = []
        for row in rows:
            name, connectable = row.split("|")
            if connectable != "t":
                raise RuntimeError("Database non collegabile: backup non completo")
            identifier(name)
            if name in KIE_DATABASES:
                continue  # stato KIE: scritto da KIE anche durante l'aggiornamento
            result.append(name)
        if self.database not in result:
            raise RuntimeError("Database dell'istanza assente")
        return result

    def dump_globals(self, file):
        with file.open("wb") as stream:
            run(self.prefix + ["pg_dumpall", *self.connection, "--globals-only"], output=stream)

    def dump(self, database, file):
        with file.open("wb") as stream:
            run(self.prefix + ["pg_dump", *self.connection, "-d", database, "-Fc"], output=stream)
        run(["pg_restore", "--list", file])

    def restore_into(self, database, file):
        """Ripristino in un database nuovo e temporaneo (verifica del backup)."""
        self.psql(f"CREATE DATABASE {identifier(database)};")
        run(self.prefix + ["pg_restore", *self.connection, "-d", database, "--no-owner",
                           "--no-acl", "--exit-on-error", "--single-transaction"],
            data=file.read_bytes())

    def restore_create(self, file):
        """Ricrea il database con nome, proprietario e permessi originali."""
        run(self.prefix + ["pg_restore", *self.connection, "-d", "postgres", "--create",
                           "--exit-on-error"], data=file.read_bytes())

    def drop(self, database):
        self.psql(f"DROP DATABASE IF EXISTS {identifier(database)};")

    def exists(self, database):
        return self.psql(f"SELECT 1 FROM pg_database WHERE datname = {literal(database)};").strip() == "1"

    def fingerprint(self, database):
        """Righe e contenuto di ogni tabella, stato di ogni sequenza."""
        objects = self.psql(
            "SELECT quote_ident(n.nspname) || '.' || quote_ident(c.relname), c.relkind "
            "FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
            "WHERE c.relkind IN ('r', 'p', 'S') "
            "AND n.nspname NOT IN ('pg_catalog', 'information_schema') "
            "AND n.nspname NOT LIKE 'pg\\_toast%' AND n.nspname NOT LIKE 'pg\\_temp%' "
            "ORDER BY 1;", database).splitlines()
        if not objects:
            return {}
        statements = ["BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;"]
        for row in objects:
            name, kind = row.rsplit("|", 1)
            if kind == "S":
                statements.append(f"SELECT {literal(name)} || chr(9) || 'S' || chr(9) || "
                                  f"last_value || ':' || is_called FROM {name};")
            else:
                # Colonne aggiunte da una correzione di schema: escluse dall'impronta, cosi
                # restano confrontabili le righe prima e dopo l'aggiunta della colonna.
                added = sorted(c.rsplit(".", 1)[1] for c in self.added_columns
                               if c.rsplit(".", 1)[0] == name)
                row = ("(to_jsonb(t) - ARRAY[" + ", ".join(literal(c) for c in added) + "])::text"
                       if added else "t::text")
                statements.append(
                    f"SELECT {literal(name)} || chr(9) || count(*) || chr(9) || "
                    f"coalesce(md5(string_agg(h, '' ORDER BY h)), '') "
                    f"FROM (SELECT md5({row}) AS h FROM {name} t) s;")
        statements.append("COMMIT;")
        result = {}
        for line in self.psql("\n".join(statements), database).splitlines():
            name, count, value = line.split("\t")
            result[name] = ({"sequence": value} if count == "S"
                            else {"rows": int(count), "md5": value})
        if len(result) != len(objects):
            raise RuntimeError("Impronta PostgreSQL incompleta")
        return result

    # MongoDB ----------------------------------------------------------------
    def mongo(self, action, **options):
        payload = dict(action=action, uri=self.mongo_uri, modules=self.modules,
                       tenant=self.tenant, **options)
        return run(["node", self.helper], data=json.dumps(payload).encode())

    def mongo_databases(self):
        return sorted({self.tenant, *MONGO_DATABASES})


# Pacchetto e schema -----------------------------------------------------------
def load_schema(package):
    manifest = json.loads((package / "schema/migrations.json").read_text())
    if manifest.get("format") != SCHEMA_FORMAT or not isinstance(manifest.get("migrations"), list):
        raise ValueError("Manifest schema non supportato")
    for item in manifest["migrations"]:
        if (not re.fullmatch(r"[0-9]{8}-[a-z0-9-]+", item.get("id", ""))
                or item.get("database") != "instance"
                or not (package / "schema" / item["file"]).is_file()
                or not item.get("probe") or not item.get("pending") or not item.get("applied")
                or not all(isinstance(c, str) and re.fullmatch(r"[a-z0-9_]+\.[a-z0-9_]+\.[a-z0-9_]+", c)
                           for c in item.get("addedColumns", []))):
            raise ValueError("Correzione di schema non valida")
    return manifest["migrations"]


def verify_package(package):
    updater.verify(package)
    manifest = json.loads((package / "update.json").read_text())
    if manifest.get("format") != updater.FORMAT or manifest.get("services") != list(updater.SERVICES):
        raise ValueError("Formato aggiornamento non supportato")
    required = [f"jars/{s}.jar" for s in updater.SERVICES if not s.endswith("-ui")]
    required += ["bin/serve-ui.js", "bin/update-code.py", "bin/mongo-transfer.cjs",
                 "ui/admin/index.html", "ui/client/index.html", "ui/client-doc/index.html"]
    if not all((package / path).is_file() for path in required):
        raise ValueError("Pacchetto compilato incompleto")
    return manifest, load_schema(package)


def schema_plan(target, migrations):
    plan = []
    for item in migrations:
        state = target.psql(item["probe"], target.database).strip()
        if state in item["applied"]:
            plan.append((item, "gia-applicata"))
        elif state in item["pending"]:
            plan.append((item, "da-applicare"))
        else:
            raise RuntimeError("Schema non riconosciuto per " + item["id"]
                               + ": nessuna modifica, verificare la versione installata")
    return plan


def compare(before, after, label):
    differences = []
    for name in sorted(set(before) | set(after)):
        if before.get(name) != after.get(name):
            differences.append(name)
    if differences:
        raise RuntimeError(label + ": dati diversi in " + ", ".join(differences[:10])
                           + (" ..." if len(differences) > 10 else ""))


# Fasi ---------------------------------------------------------------------------
def backup(target, directory):
    data = directory / "data"
    (data / "postgres").mkdir(parents=True)
    target.dump_globals(data / "postgres/globals.sql")
    databases = target.databases()
    for name in databases:
        target.dump(name, data / "postgres" / (name + ".dump"))
    kie = [name for name in KIE_DATABASES if target.exists(name)]
    for name in kie:
        target.dump(name, data / "postgres" / (name + ".kie.dump"))
    target.mongo("export", directory=str(data / "mongo"), databases=target.mongo_databases())
    manifest = {"format": DATA_FORMAT, "postgres": databases, "kieDumps": kie,
                "mongo": target.mongo_databases(),
                "createdUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
                "warning": "Contiene dati personali e credenziali: non pubblicare."}
    (data / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n")
    (data / "SHA256SUMS").write_text(updater.checksums(data))
    updater.verify(data)
    return databases


def fingerprints(target, databases):
    return {name: target.fingerprint(name) for name in databases}


def verify_backup(target, directory, databases, before):
    data = directory / "data"
    mapping = {name: name for name in target.mongo_databases()}
    target.mongo("verify", directory=str(data / "mongo"), mapping=mapping)
    for name in databases:
        scratch = "sinergia_verifica_" + uuid.uuid4().hex[:12]
        try:
            target.restore_into(scratch, data / "postgres" / (name + ".dump"))
            compare(before[name], target.fingerprint(scratch), "Backup PostgreSQL " + name)
        finally:
            target.drop(scratch)


def apply_schema(target, package, plan):
    applied = []
    for item, state in plan:
        if state != "da-applicare":
            continue
        target.psql_transaction((package / "schema" / item["file"]).read_text(), target.database)
        if target.psql(item["probe"], target.database).strip() not in item["applied"]:
            raise RuntimeError("Correzione non confermata dalla sonda: " + item["id"])
        applied.append(item["id"])
        print("Schema: " + item["id"] + " applicata", flush=True)
    return applied


def save(directory, state):
    temporary = directory / "state.tmp"
    temporary.write_text(json.dumps(state, indent=2) + "\n")
    os.replace(temporary, directory / "state.json")


def code_update(package, instance):
    result = subprocess.run(
        [sys.executable, str(package / "bin/update-code.py"), "--package", str(package),
         "--instance", instance, "--maintenance", "--confirm-update", instance, "--leave-stopped"],
        stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    output = result.stdout.decode(errors="replace")
    sys.stdout.write(output)
    match = re.search(r"^BACKUP_CODICE=(.+)$", output, re.MULTILINE)
    return result.returncode == 0, Path(match[1].strip()) if match else None


def restart(instance, config, services, timeout):
    if services:
        for service in services:
            subprocess.run(["systemctl", "reset-failed", updater.unit(instance, service)],
                           stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        updater.start(instance, config, services, timeout)


def execute(args):
    package = args.package.resolve()
    manifest, migrations = verify_package(package)
    if args.check:
        print("Integrita pacchetto: OK. Build del " + manifest["builtUtc"]
              + "; correzioni di schema incluse: " + str(len(migrations)) + ".")
        return
    if os.geteuid() != 0:
        raise ValueError("Usare sudo")
    for binary in ("psql", "pg_dump", "pg_dumpall", "pg_restore", "runuser", "node", "systemctl"):
        if not shutil.which(binary):
            raise ValueError("Strumento mancante: " + binary)
    root, conf, config = updater.preflight(args.instance, recovering=bool(args.restore_db))
    for service in ("postgres", "mongo"):
        if not updater.active(args.instance, service):
            raise ValueError("Database non attivo: " + service + "; nessuna modifica")
    target = Target.instance(args.instance, package)
    target.added_columns = {column for item in migrations for column in item.get("addedColumns", [])}
    if int(target.psql("SHOW server_version_num;").strip()) // 10000 != 16:
        raise ValueError("Richiesto PostgreSQL 16")
    target.mongo("check")
    if args.restore_db:
        return restore(args, root, config, target)
    plan = schema_plan(target, migrations)
    sizes = int(target.psql("SELECT sum(pg_database_size(datname)) FROM pg_database;").strip())
    # Dump, database temporaneo di verifica e copia dei binari.
    if shutil.disk_usage(root).free < sizes * 3 + 1024 ** 3:
        raise ValueError("Spazio disco insufficiente per backup e verifica; nessuna modifica")
    for item, state in plan:
        print("Schema " + item["id"] + ": " + state)
    if args.preflight:
        print("Preflight completo: nessun servizio fermato, nessun dato modificato.")
        return
    if not args.maintenance or args.confirm_update != args.instance:
        raise ValueError("Richiesti --maintenance e --confirm-update NOME_ISTANZA")
    os.umask(0o077)
    backups = root / "backups"
    backups.mkdir(exist_ok=True)
    with (backups / ".schema-update.lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        for previous in backups.glob("code-update-*/state.json"):
            if json.loads(previous.read_text()).get("phase") not in (
                    "complete", "rolled-back", "preparing", "preparation-failed"):
                raise ValueError("Aggiornamento codice precedente incompleto: recuperarlo prima")
        active_before = [s for s in updater.SERVICES if updater.active(args.instance, s)]
        identifier_ = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%SZ") \
            + "-" + uuid.uuid4().hex[:8]
        directory = backups / ("aggiornamento-" + identifier_)
        directory.mkdir()
        state = {"format": DATA_FORMAT, "instance": args.instance, "activeBefore": active_before,
                 "build": manifest["builtUtc"], "phase": "stopping", "schemaApplied": []}
        save(directory, state)
        print("BACKUP_DATI=" + str(directory), flush=True)
        updater.stop(args.instance)
        print("Servizi applicativi fermati (KIE e Business Central non toccati).", flush=True)
        before = None
        try:
            state["phase"] = "backup"
            save(directory, state)
            databases = backup(target, directory)
            before = fingerprints(target, databases)
            (directory / "fingerprint-before.json").write_text(json.dumps(before, indent=2) + "\n")
            print("Backup creato.", flush=True)
            verify_backup(target, directory, databases, before)
            print("Backup verificato: MongoDB uguale al live, PostgreSQL ripristinato e confrontato.",
                  flush=True)
            state["phase"] = "schema"
            save(directory, state)
            state["schemaApplied"] = apply_schema(target, package, plan)
        except Exception:
            # Ogni correzione e transazionale: se i dati coincidono, nulla e cambiato.
            unchanged = False
            try:
                unchanged = before is not None and fingerprints(target, list(before)) == before
            except Exception:
                pass
            if before is None or unchanged:
                state["phase"] = "failed-no-data-change"
                save(directory, state)
                print("Nessun dato modificato: riavvio dei servizi precedenti con i vecchi build.",
                      file=sys.stderr)
                restart(args.instance, config, active_before, args.timeout)
            else:
                state["phase"] = "failed-data-check"
                save(directory, state)
                print("Servizi lasciati fermi. Ripristino: --restore-db " + str(directory),
                      file=sys.stderr)
            raise
        state["phase"] = "data-check"
        save(directory, state)
        after = fingerprints(target, list(before))
        (directory / "fingerprint-after.json").write_text(json.dumps(after, indent=2) + "\n")
        try:
            for name in before:
                compare(before[name], after[name], "Dopo la correzione di schema, " + name)
            target.mongo("verify", directory=str(directory / "data/mongo"),
                         mapping={n: n for n in target.mongo_databases()})
        except Exception:
            state["phase"] = "failed-data-check"
            save(directory, state)
            print("Servizi lasciati fermi. Ripristino: --restore-db " + str(directory),
                  file=sys.stderr)
            raise
        print("Verifica dati: righe, contenuti e sequenze PostgreSQL e documenti MongoDB "
              "identici a prima della correzione.", flush=True)
        state["phase"] = "code-update"
        save(directory, state)
        ok, code_backup = code_update(package, args.instance)
        state["codeBackup"] = str(code_backup) if code_backup else None
        if code_backup and (code_backup / "state.json").is_file():
            # I servizi erano fermi per il backup: il rollback del codice deve
            # riavviare quelli attivi prima dell'intera procedura.
            code_state = json.loads((code_backup / "state.json").read_text())
            code_state["activeBefore"] = active_before
            updater.save_state(code_backup, code_state)
            if not ok and code_state.get("phase") == "preparing":
                state["phase"] = "failed-code-preparation"
                save(directory, state)
                print("Build non sostituiti: riavvio dei servizi precedenti.", file=sys.stderr)
                restart(args.instance, config, active_before, args.timeout)
                raise RuntimeError("Aggiornamento dei build non preparato; schema gia corretto")
        if not ok:
            state["phase"] = "failed-code-update"
            save(directory, state)
            raise RuntimeError("Sostituzione dei build fallita: servizi fermi. Rollback codice: "
                               "update-code.py --rollback " + str(code_backup))
        if not args.leave_stopped:
            restart(args.instance, config,
                    list(updater.SERVICES) if args.start_all else active_before, args.timeout)
        state["phase"] = "complete"
        save(directory, state)
        print("Aggiornamento completato. BACKUP_DATI=" + str(directory)
              + (" BACKUP_CODICE=" + str(code_backup) if code_backup else ""))


def restore_databases(target, data, manifest, before):
    """Ripristina i database del backup; quelli correnti restano conservati rinominati."""
    suffix = "_pr_" + uuid.uuid4().hex[:8]
    kept = []
    for name in manifest["postgres"]:
        if name == "postgres":
            continue  # database di manutenzione: non viene sostituito
        renamed = name[:63 - len(suffix)] + suffix
        had = target.exists(name)
        if had:
            if target.psql("SELECT count(*) FROM pg_stat_activity WHERE datname = "
                           f"{literal(name)} AND pid <> pg_backend_pid();").strip() != "0":
                raise RuntimeError("Connessioni ancora aperte su " + name + "; nessun ripristino")
            target.psql(f"ALTER DATABASE {identifier(name)} RENAME TO {identifier(renamed)};")
            kept.append(renamed)
        try:
            target.restore_create(data / "postgres" / (name + ".dump"))
            compare(before[name], target.fingerprint(name), "Ripristino PostgreSQL " + name)
        except Exception:
            target.drop(name)
            if had:
                target.psql(f"ALTER DATABASE {identifier(renamed)} RENAME TO {identifier(name)};")
                kept.remove(renamed)
            raise
        print("PostgreSQL ripristinato e verificato: " + name, flush=True)
    target.mongo("restore", directory=str(data / "mongo"), allowLive=True,
                 mapping={n: n for n in manifest["mongo"]})
    print("MongoDB ripristinato e verificato.", flush=True)
    return kept


def restore(args, root, config, target):
    if not args.maintenance or args.confirm_restore != args.instance:
        raise ValueError("Richiesti --maintenance e --confirm-restore NOME_ISTANZA")
    directory = args.restore_db.resolve()
    if directory.parent != (root / "backups").resolve() or directory.is_symlink():
        raise ValueError("Usare un backup dati di questa istanza")
    state = json.loads((directory / "state.json").read_text())
    data = directory / "data"
    updater.verify(data)
    manifest = json.loads((data / "manifest.json").read_text())
    before = json.loads((directory / "fingerprint-before.json").read_text())
    if (state.get("instance") != args.instance or manifest.get("format") != DATA_FORMAT
            or set(manifest["postgres"]) != set(before)):
        raise ValueError("Backup di un'altra istanza o incompleto")
    os.umask(0o077)
    with (root / "backups/.schema-update.lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        updater.stop(args.instance)
        kept = restore_databases(target, data, manifest, before)
        state["restoredUtc"] = datetime.datetime.now(datetime.timezone.utc).isoformat()
        state["keptDatabases"] = kept
        save(directory, state)
        print("Database precedenti conservati con nome: " + ", ".join(kept)
              + ". Servizi applicativi lasciati fermi; il codice non e stato cambiato.")


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--package", type=Path, default=HERE.parent)
    parser.add_argument("--instance", default="test")
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--check", action="store_true")
    modes.add_argument("--preflight", action="store_true")
    modes.add_argument("--restore-db", type=Path)
    parser.add_argument("--maintenance", action="store_true")
    parser.add_argument("--confirm-update")
    parser.add_argument("--confirm-restore")
    restart_mode = parser.add_mutually_exclusive_group()
    restart_mode.add_argument("--leave-stopped", action="store_true")
    restart_mode.add_argument("--start-all", action="store_true")
    parser.add_argument("--timeout", type=int, default=240)
    args = parser.parse_args()
    if args.timeout < 1:
        parser.error("--timeout deve essere positivo")
    execute(args)


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print("Operazione non completata: " + str(error) if isinstance(error, (ValueError, RuntimeError))
              else "Operazione non completata: " + type(error).__name__
              + ". Consultare state.json nel backup e i log sul server.", file=sys.stderr)
        sys.exit(1)
