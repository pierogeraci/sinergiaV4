#!/usr/bin/env python3
"""Prove di kie-persistence.py su PostgreSQL e MongoDB temporanei.

Il cluster PostgreSQL imita Rocky: socket locale in trust, TCP con SCRAM.
Nessun database o servizio esistente viene toccato.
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
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]


def load(name, file):
    spec = importlib.util.spec_from_file_location(name, HERE / file)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


k = load("kie_persistence", "kie-persistence.py")
u = load("update_with_schema", "update-with-schema.py")
CACHE = ROOT / "sinergia-infra/linux/cache"
WILDFLY_XML = CACHE / "wildfly-26.1.3.Final/standalone/configuration/standalone-full.xml"
DRIVER = CACHE / "kie-persistence/postgresql-42.7.14.jar"
DDL = CACHE / "kie-persistence/jbpm-db-scripts-7.74.1.Final.jar"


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


@unittest.skipUnless(shutil.which("initdb") and shutil.which("mongod") and DDL.is_file()
                     and DRIVER.is_file(), "PostgreSQL/MongoDB/artefatti assenti")
class KiePersistence(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.work = Path(tempfile.mkdtemp(prefix="kie-persistence-test-"))
        cls.pg_port, cls.mongo_port = free_port(), free_port()
        sock = cls.work / "sock"
        sock.mkdir()
        (cls.work / "pw").write_text("admin-test\n")
        subprocess.run(["initdb", "-D", cls.work / "pg", "-U", "postgres", "--auth-local=trust",
                        "--auth-host=scram-sha-256", f"--pwfile={cls.work / 'pw'}",
                        "--encoding=UTF8", "--locale=C"], check=True, capture_output=True)
        subprocess.run(["pg_ctl", "-D", cls.work / "pg", "-l", cls.work / "pg.log", "-w", "start",
                        "-o", f"-p {cls.pg_port} -k {sock} -c listen_addresses=127.0.0.1 "
                              "-c password_encryption=scram-sha-256"],
                       check=True, capture_output=True)
        (cls.work / "mongo").mkdir()
        cls.mongod = subprocess.Popen(
            ["mongod", "--dbpath", cls.work / "mongo", "--port", str(cls.mongo_port),
             "--bind_ip", "127.0.0.1", "--quiet", "--logpath", cls.work / "mongo.log"],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        wait(cls.mongo_port)
        subprocess.run(["node", "-e", f"""
          const {{MongoClient}} = require('{ROOT}/sinergia-infra/node_modules/mongodb');
          (async () => {{
            const c = new MongoClient('mongodb://127.0.0.1:{cls.mongo_port}/?directConnection=true');
            await c.connect();
            await c.db('prova').collection('Item').insertMany([
              {{taskSummary: {{processInstanceId: 41, taskId: 17}}}},
              {{processInstanceId: 7}}, {{jbpmId: 90}}]);
            await c.db('SinergiaEngine').collection('X').insertOne({{processInstanceId: 12}});
            await c.close();
          }})().catch(e => {{ console.error(e); process.exit(1); }});"""], check=True)
        cls.db = k.Db([], ["-h", sock, "-p", cls.pg_port, "-U", "postgres", "-w"])
        cls.package = cls.work / "package"
        (cls.package / "kie").mkdir(parents=True)
        with zipfile.ZipFile(DDL) as archive:
            (cls.package / "kie/schema.sql").write_bytes(archive.read(
                "db/ddl-scripts/postgresql/postgresql-bytea-jbpm-schema.sql"))
        (cls.package / "kie/artifacts.json").write_text(json.dumps({
            "format": k.FORMAT, "driver": {"file": DRIVER.name, "version": "x", "sha256": "0"},
            "schema": {"file": "schema.sql", "version": "x", "sha256": "0"}}))
        cls.config = {"ports": {"postgres": cls.pg_port}}

    @classmethod
    def tearDownClass(cls):
        cls.mongod.terminate()
        cls.mongod.wait(30)
        subprocess.run(["pg_ctl", "-D", cls.work / "pg", "-m", "fast", "-w", "stop"],
                       capture_output=True)
        shutil.rmtree(cls.work, ignore_errors=True)

    def test_01_max_ids_from_mongo(self):
        maxima = k.mongo_max_ids(f"mongodb://127.0.0.1:{self.mongo_port}/?directConnection=true",
                                 ROOT / "sinergia-infra", ["prova", "SinergiaEngine"])
        self.assertEqual(maxima, {"processInstance": 41, "task": 90})
        type(self).maxima = maxima

    def test_02_create_database(self):
        self.assertEqual(self.db.state(), ("absent", None))
        password = "p" * 48
        created, install_id = k.create_database(self.db, self.package, password, self.maxima)
        self.assertTrue(created)
        self.assertEqual(self.db.state(), ("installed", install_id))
        # login SCRAM sul TCP, lettura consentita, DDL negato
        k.runtime_check(self.config, password)
        # sequenze oltre gli id gia citati: il prossimo valore e 42 / 91
        owner = k.OWNER
        self.assertEqual(self.db.psql("select nextval('process_instance_info_id_seq');",
                                      k.DATABASE), "42")
        self.assertEqual(self.db.psql("select nextval('task_id_seq');", k.DATABASE), "91")
        # un secondo --create-db non cambia nulla
        again, same = k.create_database(self.db, self.package, password, self.maxima)
        self.assertFalse(again)
        self.assertEqual(same, install_id)
        self.assertEqual(self.db.psql(
            f"select rolcanlogin from pg_roles where rolname = '{owner}';"), "f")

    def test_03_runtime_role_cannot_ddl_or_login_with_wrong_password(self):
        with self.assertRaises(RuntimeError):
            k.runtime_check(self.config, "sbagliata")

    def test_04_partial_database_is_refused(self):
        self.db.psql("create database sinergia_jbpm_x;")
        original = k.DATABASE
        try:
            k.DATABASE = "sinergia_jbpm_x"
            self.db.psql("create table public.altro(id int);", "sinergia_jbpm_x")
            with self.assertRaises(RuntimeError):
                k.create_database(self.db, self.package, "x", {})
        finally:
            k.DATABASE = original

    def test_05_schema_is_the_official_one(self):
        tables = self.db.psql("select count(*) from pg_tables where schemaname = 'public';",
                              k.DATABASE)
        self.assertGreater(int(tables), 30)

    def test_06_update_excludes_kie_database_and_dumps_it(self):
        target = u.Target(prefix=[], connection=self.db.connection, database="postgres",
                          tenant="prova", mongo_uri="x", modules=ROOT, helper=HERE / "x")
        self.assertNotIn("sinergia_jbpm", target.databases())
        self.assertTrue(target.exists("sinergia_jbpm"))
        directory = self.work / "dump"
        directory.mkdir()
        original = target.mongo
        target.mongo = lambda *a, **kw: b""
        try:
            u.backup(target, directory)
        finally:
            target.mongo = original
        self.assertTrue((directory / "data/postgres/sinergia_jbpm.kie.dump").is_file())
        manifest = json.loads((directory / "data/manifest.json").read_text())
        self.assertEqual(manifest["kieDumps"], ["sinergia_jbpm"])
        self.assertNotIn("sinergia_jbpm", manifest["postgres"])


class Configuration(unittest.TestCase):
    @unittest.skipUnless(WILDFLY_XML.is_file(), "WildFly non in cache")
    def test_datasource_is_idempotent_and_uses_env_password(self):
        original = WILDFLY_XML.read_text()
        once = k.configure_datasource(original, 15432)
        self.assertIn("${env.KIE_DB_PASSWORD}", once)
        self.assertIn("jdbc:postgresql://127.0.0.1:15432/sinergia_jbpm", once)
        self.assertEqual(k.configure_datasource(once, 15432), once)
        self.assertIn("jdbc:postgresql://127.0.0.1:16000/", k.configure_datasource(once, 16000))
        self.assertEqual(once.count('<driver name="postgresql"'), 1)
        self.assertEqual(once.count('jndi-name="java:jboss/datasources/SinergiaJbpmDS"'), 1)
        self.assertIn("ExampleDS", once)

    def test_env_merge_preserves_and_replaces(self):
        lines = ['JAVA_HOME="/opt/x"', 'JAVA_OPTS="-Xmx1g -Dorg.kie.server.id=a '
                 '-Dorg.kie.server.persistence.dialect=old"']
        merged = k.configure_env(lines, "pw")
        opts = k.env_value(merged, "JAVA_OPTS").split()
        self.assertIn("-Xmx1g", opts)
        self.assertIn("-Dorg.kie.server.id=a", opts)
        self.assertNotIn("-Dorg.kie.server.persistence.dialect=old", opts)
        for managed in k.MANAGED_OPTS:
            self.assertEqual(opts.count(managed), 1)
        self.assertEqual(k.env_value(merged, "KIE_DB_PASSWORD"), "pw")
        self.assertEqual(k.configure_env(merged, "pw"), merged)
        self.assertTrue(k.persistence_active(merged, "jndi-name=\"" + k.DS_JNDI + "\""))
        self.assertFalse(k.persistence_active(lines, ""))
        with self.assertRaises(ValueError):
            k.configure_env(['JAVA_HOME="x"'], "pw")

    def test_apply_configuration_and_quarantine(self):
        if not WILDFLY_XML.is_file() or not DRIVER.is_file():
            self.skipTest("artefatti assenti")
        with tempfile.TemporaryDirectory() as temp:
            home = Path(temp) / "kie"
            (home / "standalone/configuration").mkdir(parents=True)
            shutil.copy2(WILDFLY_XML, home / "standalone/configuration")
            data = home / "standalone/data"
            (data / "timer-service-data/kie-server.kie-server.EJBTimerScheduler").mkdir(parents=True)
            (data / "sinergia-workflows-jbpmSessionId.ser").write_text("1")
            env = Path(temp) / "kie.env"
            env.write_text('JAVA_HOME="/x"\nJAVA_OPTS="-Xmx1g"\n')
            env.chmod(0o640)
            module, moved = k.apply_configuration(home, env, 15432, "pw", "abc", DRIVER, "T1")
            self.assertTrue((module / DRIVER.name).is_file())
            self.assertIn("org.postgresql", (module / "module.xml").read_text())
            self.assertIsNotNone(moved)
            self.assertEqual(sorted(p.name for p in moved.iterdir()),
                             ["kie-server.kie-server.EJBTimerScheduler",
                              "sinergia-workflows-jbpmSessionId.ser"])
            self.assertEqual(oct(env.stat().st_mode & 0o777), "0o640")
            # stesso database: nessuna nuova quarantena
            (data / "sinergia-workflows-jbpmSessionId.ser").write_text("2")
            _, again = k.apply_configuration(home, env, 15432, "pw", "abc", DRIVER, "T2")
            self.assertIsNone(again)
            self.assertTrue((data / "sinergia-workflows-jbpmSessionId.ser").is_file())
            # database diverso: quarantena
            _, other = k.apply_configuration(home, env, 15432, "pw", "xyz", DRIVER, "T3")
            self.assertIsNotNone(other)
            # rollback: sposta sempre e cancella il marcatore
            (data / "sinergia-workflows-jbpmSessionId.ser").write_text("3")
            forced = k.quarantine_foreign_state(data, None, "T4", force=True)
            self.assertIsNotNone(forced)
            self.assertFalse((data / k.MARKER).exists())


if __name__ == "__main__":
    os.umask(0o077)
    unittest.main()
