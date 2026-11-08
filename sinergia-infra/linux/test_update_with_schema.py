#!/usr/bin/env python3
"""Integrazione di update-with-schema.py su PostgreSQL 16 e MongoDB temporanei.

Avvia cluster privati in una directory temporanea: nessun database esistente
viene letto o modificato.
"""
import importlib.util
import json
import os
from pathlib import Path
import shutil
import socket
import subprocess
import tempfile
import time
import unittest

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
spec = importlib.util.spec_from_file_location("update_with_schema", HERE / "update-with-schema.py")
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)

MIGRATIONS = json.loads((HERE / "schema-updates/migrations.json").read_text())["migrations"]
MIGRATIONS_DIR = ROOT / "sinergia-infra/db/postgres/migrations"


def write_migrations(package):
    for item in MIGRATIONS:
        (package / "schema" / item["file"]).write_text((MIGRATIONS_DIR / item["file"]).read_text())


def free_port():
    with socket.socket() as probe:
        probe.bind(("127.0.0.1", 0))
        return probe.getsockname()[1]


def wait(port):
    for _ in range(120):
        try:
            with socket.create_connection(("127.0.0.1", port), timeout=1):
                return
        except OSError:
            time.sleep(0.5)
    raise RuntimeError("porta non aperta")


@unittest.skipUnless(shutil.which("initdb") and shutil.which("mongod"), "PostgreSQL/MongoDB assenti")
class SchemaUpdateIntegration(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.work = Path(tempfile.mkdtemp(prefix="schema-update-test-"))
        cls.pg_port, cls.mongo_port = free_port(), free_port()
        socket_dir = cls.work / "sock"
        socket_dir.mkdir()
        subprocess.run(["initdb", "-D", cls.work / "pg", "-U", "postgres", "-A", "trust",
                        "--encoding=UTF8", "--locale=C"], check=True, capture_output=True)
        subprocess.run(["pg_ctl", "-D", cls.work / "pg", "-l", cls.work / "pg.log", "-w", "start",
                        "-o", f"-p {cls.pg_port} -k {socket_dir} -c listen_addresses=''"],
                       check=True, capture_output=True)
        (cls.work / "mongo").mkdir()
        cls.mongod = subprocess.Popen(
            ["mongod", "--dbpath", cls.work / "mongo", "--port", str(cls.mongo_port),
             "--bind_ip", "127.0.0.1", "--quiet", "--logpath", cls.work / "mongo.log"],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        wait(cls.mongo_port)
        cls.target = m.Target(
            prefix=[], connection=["-h", socket_dir, "-p", cls.pg_port, "-U", "postgres", "-w"],
            database="sinergia_prova", tenant="prova",
            mongo_uri=f"mongodb://127.0.0.1:{cls.mongo_port}/?directConnection=true",
            modules=ROOT / "sinergia-infra", helper=HERE / "mongo-transfer.cjs")
        cls.target.psql("CREATE ROLE sinergia LOGIN; CREATE DATABASE sinergia_prova OWNER sinergia;"
                        "REVOKE CREATE ON DATABASE sinergia_prova FROM PUBLIC;")
        cls.target.psql("""
            CREATE SCHEMA sinergia_entity AUTHORIZATION sinergia;
            CREATE TABLE sinergia_entity.wid_cpt_ent_tab (
              id serial PRIMARY KEY, nome text, dat_ptn varchar(10), valore numeric, extra jsonb);
            ALTER TABLE sinergia_entity.wid_cpt_ent_tab OWNER TO sinergia;
            INSERT INTO sinergia_entity.wid_cpt_ent_tab (nome, dat_ptn, valore, extra) VALUES
              ('data', 'dd/MM/yyyy', 1.5, '{"a": [1, 2]}'),
              ('vuoto', NULL, NULL, NULL),
              ('accenti è "virgolette"', 'HH:mm', 0.1, '{"t": "x\\ny"}');
            CREATE TABLE sinergia_entity.ana_ent_tab (id serial PRIMARY KEY, nome text);
            ALTER TABLE sinergia_entity.ana_ent_tab OWNER TO sinergia;
            INSERT INTO sinergia_entity.ana_ent_tab (nome) VALUES ('documento');
            CREATE TABLE public.vuota (id int);
            CREATE SEQUENCE public.contatore; SELECT nextval('public.contatore');
        """, "sinergia_prova")
        node = ["node", "-e", f"""
          const {{MongoClient}} = require('{ROOT}/sinergia-infra/node_modules/mongodb');
          (async () => {{
            const c = new MongoClient('mongodb://127.0.0.1:{cls.mongo_port}/?directConnection=true');
            await c.connect();
            await c.db('prova').collection('Item').insertMany([{{n: 1, d: new Date(0)}}, {{n: 2.5}}]);
            await c.db('prova').collection('Item').createIndex({{n: 1, d: -1}}, {{name: 'n_d'}});
            await c.db('SinergiaEngine').collection('KieServerConfig').insertOne({{tenantId: 'prova'}});
            await c.close();
          }})().catch(e => {{ console.error(e); process.exit(1); }});"""]
        subprocess.run(node, check=True)
        cls.target.added_columns = {c for item in MIGRATIONS for c in item.get("addedColumns", [])}
        cls.package = cls.work / "package"
        (cls.package / "schema").mkdir(parents=True)
        write_migrations(cls.package)

    @classmethod
    def tearDownClass(cls):
        cls.mongod.terminate()
        cls.mongod.wait(30)
        subprocess.run(["pg_ctl", "-D", cls.work / "pg", "-m", "fast", "-w", "stop"],
                       capture_output=True)
        shutil.rmtree(cls.work, ignore_errors=True)

    def width(self):
        return self.target.psql(MIGRATIONS[0]["probe"], "sinergia_prova").strip()

    def test_full_cycle(self):
        t = self.target
        self.assertEqual([state for _, state in m.schema_plan(t, MIGRATIONS)],
                         ["da-applicare"] * len(MIGRATIONS))
        directory = self.work / "backup-ciclo"
        directory.mkdir()
        databases = m.backup(t, directory)
        self.assertIn("sinergia_prova", databases)
        before = m.fingerprints(t, databases)
        self.assertEqual(before["sinergia_prova"]["sinergia_entity.wid_cpt_ent_tab"]["rows"], 3)
        self.assertIn("sequence", before["sinergia_prova"]["public.contatore"])
        m.verify_backup(t, directory, databases, before)
        self.assertEqual(m.apply_schema(t, self.package, m.schema_plan(t, MIGRATIONS)),
                         [item["id"] for item in MIGRATIONS])
        self.assertEqual(self.width(), "50")
        self.assertEqual(t.psql(MIGRATIONS[1]["probe"], "sinergia_prova").strip(), "presente")
        self.assertEqual(m.fingerprints(t, databases), before)
        t.mongo("verify", directory=str(directory / "data/mongo"),
                mapping={n: n for n in t.mongo_databases()})
        # Idempotente: seconda esecuzione non applica nulla.
        self.assertEqual([state for _, state in m.schema_plan(t, MIGRATIONS)],
                         ["gia-applicata"] * len(MIGRATIONS))
        self.assertEqual(m.apply_schema(t, self.package, m.schema_plan(t, MIGRATIONS)), [])
        # Una perdita di dati viene rilevata.
        t.psql("DELETE FROM sinergia_entity.wid_cpt_ent_tab WHERE nome = 'vuoto';", "sinergia_prova")
        with self.assertRaises(RuntimeError):
            m.compare(before["sinergia_prova"], t.fingerprint("sinergia_prova"), "prova")
        # Ripristino: contenuto e schema tornano quelli del backup.
        manifest = json.loads((directory / "data/manifest.json").read_text())
        kept = m.restore_databases(t, directory / "data", manifest, before)
        self.assertEqual(len(kept), 1)
        self.assertTrue(t.exists(kept[0]))
        self.assertEqual(self.width(), "10")
        self.assertEqual(m.fingerprints(t, databases), before)
        self.assertEqual(t.psql("SELECT pg_get_userbyid(datdba) FROM pg_database "
                                "WHERE datname = 'sinergia_prova';").strip(), "sinergia")
        t.drop(kept[0])

    def test_failed_transaction_changes_nothing(self):
        t = self.target
        databases = t.databases()
        before = m.fingerprints(t, databases)
        width = self.width()
        broken = self.work / "rotto"
        (broken / "schema").mkdir(parents=True)
        (broken / "schema/x.sql").write_text(
            "ALTER TABLE sinergia_entity.wid_cpt_ent_tab ALTER COLUMN dat_ptn TYPE varchar(50);\n"
            "DELETE FROM sinergia_entity.wid_cpt_ent_tab;\nSELECT colonna_inesistente;\n")
        item = dict(MIGRATIONS[0], file="x.sql")
        with self.assertRaises(RuntimeError):
            m.apply_schema(t, broken, [(item, "da-applicare")])
        self.assertEqual(self.width(), width)
        self.assertEqual(m.fingerprints(t, databases), before)

    def test_unknown_schema_is_refused(self):
        item = dict(MIGRATIONS[0], pending=["7"], applied=["8"])
        with self.assertRaises(RuntimeError):
            m.schema_plan(self.target, [item])


class PackageChecks(unittest.TestCase):
    def test_manifest_is_valid(self):
        with tempfile.TemporaryDirectory() as temp:
            package = Path(temp)
            (package / "schema").mkdir()
            shutil.copy2(HERE / "schema-updates/migrations.json", package / "schema/migrations.json")
            with self.assertRaises(ValueError):
                m.load_schema(package)  # file SQL assente
            write_migrations(package)
            self.assertEqual(len(m.load_schema(package)), len(MIGRATIONS))

    def test_compare_reports_missing_tables(self):
        with self.assertRaises(RuntimeError):
            m.compare({"a": {"rows": 1}}, {}, "prova")
        m.compare({"a": {"rows": 1}}, {"a": {"rows": 1}}, "prova")


if __name__ == "__main__":
    os.umask(0o077)
    unittest.main()
