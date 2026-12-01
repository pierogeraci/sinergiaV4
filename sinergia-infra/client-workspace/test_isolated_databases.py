"""Integration tests use fresh temporary DB processes, never application DBs."""
import importlib.util
import json
import os
from pathlib import Path
import shutil
import signal
import socket
import subprocess
import tempfile
import time
import unittest

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]


def free_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def wait_port(port, process):
    end = time.monotonic() + 45
    while time.monotonic() < end:
        if process.poll() is not None:
            raise RuntimeError("Database di test terminato")
        with socket.socket() as s:
            if s.connect_ex(("127.0.0.1", port)) == 0:
                return
        time.sleep(0.2)
    raise RuntimeError("Database di test non disponibile")


def stop(process, postgres=False):
    if process.poll() is None:
        process.send_signal(signal.SIGINT if postgres else signal.SIGTERM)
        try:
            process.wait(timeout=20)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()


@unittest.skipUnless(shutil.which("mongod"), "Richiede MongoDB locale")
class MongoIsolatedTest(unittest.TestCase):
    def test_bson_snapshot_restore_and_refusal_of_nonempty_database(self):
        with tempfile.TemporaryDirectory(prefix="client-export-mongo-") as tmp:
            root = Path(tmp)
            processes, logs = [], []
            try:
                fixture = root / "workspace"
                (fixture / "tools").mkdir(parents=True)
                (fixture / "runtime").mkdir()
                (fixture / "runtime/node_modules").symlink_to(ROOT / "sinergia-infra/node_modules")
                helper = fixture / "tools/snapshot.cjs"
                shutil.copyfile(HERE / "template/tools/snapshot.cjs", helper)
                ports = [free_port(), free_port()]
                for i, port in enumerate(ports):
                    data = root / ("mongo-" + str(i))
                    data.mkdir()
                    log = (root / ("mongo-" + str(i) + ".log")).open("wb")
                    logs.append(log)
                    proc = subprocess.Popen(
                        ["mongod", "--dbpath", str(data), "--bind_ip", "127.0.0.1",
                         "--port", str(port), "--replSet", "rsSinergiaAcceptance",
                         "--wiredTigerCacheSizeGB", "0.25"],
                        stdout=log, stderr=log)
                    processes.append(proc)
                    wait_port(port, proc)
                    subprocess.run(["node", str(helper), "initialize", str(data), str(port)],
                                   check=True, capture_output=True)
                seed = """
const {MongoClient,Int32,Double,Long,Binary}=require(process.argv[1]);
(async()=>{const c=await MongoClient.connect('mongodb://127.0.0.1:'+process.argv[2]+'/?directConnection=true');
try {
 await c.db('master').collection('documents').insertMany([
  {_id:'b',i:new Int32(7),d:new Double(7),l:Long.fromString('9007199254740993'),
   bytes:new Binary(Buffer.from([0,255,3])),nested:{v:new Int32(2)}},
  {_id:'a',title:'synthetic test document'}
 ]);
 await c.db('master').collection('documents').createIndex({title:1},{name:'title_test'});
 await c.db('master').createCollection('empty');
 await c.db('SinergiaEngine').collection('KieServerConfig').insertOne({
  _id:'synthetic',tenantId:'master',username:'old-test-user',password:'synthetic-old-test-password'
 });
}finally{await c.close();}})().catch(()=>process.exit(1));
"""
                subprocess.run(["node", "-e", seed,
                                str(ROOT / "sinergia-infra/node_modules/mongodb"), str(ports[0])],
                               check=True, capture_output=True)
                snapshot = root / "snapshot"
                result = subprocess.run(["node", str(helper), "export", str(snapshot), str(ports[0])],
                                        capture_output=True, text=True)
                self.assertEqual(result.returncode, 0, result.stderr)
                inventory = json.loads((snapshot / "inventory.json").read_text())
                self.assertEqual(len(inventory), 2)
                result = subprocess.run(["node", str(helper), "restore", str(snapshot), str(ports[1])],
                                        capture_output=True, text=True)
                self.assertEqual(result.returncode, 0, result.stderr)
                # The helper verifies byte-for-byte hashes before credential
                # rotation. Successful restore proves typed BSON was preserved.
                self.assertTrue((fixture / ".state/kie-user.json").is_file())
                result = subprocess.run(["node", str(helper), "restore", str(snapshot), str(ports[1])],
                                        capture_output=True, text=True)
                self.assertNotEqual(result.returncode, 0)
            finally:
                for process in reversed(processes):
                    stop(process)
                for log in logs:
                    log.close()


@unittest.skipUnless(shutil.which("initdb"), "Richiede PostgreSQL locale")
class PostgresAuditTest(unittest.TestCase):
    def test_content_order_and_sequence_verification(self):
        spec = importlib.util.spec_from_file_location("fixture_audit", HERE / "template/tools/audit.py")
        audit = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(audit)
        with tempfile.TemporaryDirectory(prefix="client-export-postgres-") as tmp:
            root = Path(tmp)
            data, port = root / "data", free_port()
            subprocess.run(["initdb", "-D", str(data), "-U", "postgres",
                            "--no-locale", "--encoding=UTF8", "--auth=trust"],
                           check=True, capture_output=True)
            with (root / "postgres.log").open("wb") as log:
                process = subprocess.Popen(
                    ["postgres", "-D", str(data), "-h", "127.0.0.1", "-p", str(port),
                     "-k", str(root), "-c", "shared_buffers=16MB"],
                    stdout=log, stderr=log)
                try:
                    wait_port(port, process)
                    def sql(text):
                        subprocess.run(["psql", "-X", "-h", "127.0.0.1", "-p", str(port),
                                        "-U", "postgres", "-d", "postgres",
                                        "-v", "ON_ERROR_STOP=1", "-c", text],
                                       check=True, capture_output=True)
                    sql("CREATE TABLE fixture (i integer, t text); "
                        "INSERT INTO fixture VALUES (2,'b'),(1,'a'); CREATE SEQUENCE fixture_seq;")
                    first = audit.inventory("postgres", port)
                    sql("DELETE FROM fixture; INSERT INTO fixture VALUES (1,'a'),(2,'b');")
                    self.assertEqual(first, audit.inventory("postgres", port))
                    sql("UPDATE fixture SET t='changed' WHERE i=2;")
                    second = audit.inventory("postgres", port)
                    self.assertNotEqual(first["tables"], second["tables"])
                    sql("SELECT nextval('fixture_seq');")
                    self.assertNotEqual(second["sequences"],
                                        audit.inventory("postgres", port)["sequences"])
                finally:
                    stop(process, postgres=True)


if __name__ == "__main__":
    unittest.main()
