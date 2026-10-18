#!/usr/bin/env python3
"""Controlled reverse import: stage first, preserve local technical settings."""
import argparse
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[2]
PG = ["-h", "127.0.0.1", "-p", "55433", "-U", "postgres", "--no-password"]
LIVE = "sinergia_acceptance"
STAGE = "sinergia_rocky_stage"
# Database SQL precedente conservato dopo lo scambio: un nome per giornata, mai riusato.
PREVIOUS = "sinergia_pre_rocky_" + __import__("datetime").date.today().strftime("%Y%m%d")
MAPPING = {"master": "sinergia_rocky_master_stage",
           "SinergiaEngine": "sinergia_rocky_engine_stage"}


def command(args, **kwargs):
    kwargs.setdefault("stdout", subprocess.PIPE)
    kwargs.setdefault("stderr", subprocess.PIPE)
    return subprocess.run(args, cwd=ROOT, check=True, **kwargs).stdout


def pg(sql, database=LIVE):
    return command(["psql", "-X", *PG, "-qAt", "-v", "ON_ERROR_STOP=1",
                    "-d", database], input=sql.encode()).decode()


def mongo(action, directory, mapping=None, **extra):
    settings = {"action": action, "uri": "mongodb://127.0.0.1:27029/?directConnection=true",
                "modules": str(ROOT / "sinergia-infra"), "tenant": "master",
                "directory": str(directory), **extra}
    if mapping:
        settings["mapping"] = mapping
    command(["node", "sinergia-infra/linux/mongo-transfer.cjs"],
            input=json.dumps(settings).encode())


def module():
    spec = importlib.util.spec_from_file_location(
        "migration", ROOT / "sinergia-infra/linux/migrate-replit-rocky.py")
    m = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m)
    return m


class Local:
    def __init__(self, database):
        self.c = {"database": database}

    def pg(self, sql, database="postgres"):
        return pg(sql, database)


ACCEPTED = {}


def audit(database, mongo_database, output):
    sql_users = json.loads(pg(
        "SELECT coalesce(json_agg(t),'[]') FROM "
        "(SELECT jcr_uuid FROM sinergia_user_manager.ana_utn_tab) t", database))
    sql_profiles = json.loads(pg(
        "SELECT coalesce(json_agg(t),'[]') FROM "
        "(SELECT jcr_uuid FROM sinergia_user_manager.ana_pfl_utn_tab) t", database))
    payload = {"database": mongo_database, "sqlUsers": sql_users,
               "sqlProfiles": sql_profiles, "output": str(output),
               "acceptedFailures": ACCEPTED}
    result = command(["node", "sinergia-infra/scripts/audit-rocky-replit-import.cjs"],
                     input=json.dumps(payload).encode())
    print(result.decode().strip())
    unvalidated = pg(
        "SELECT count(*) FROM pg_constraint WHERE contype='f' AND NOT convalidated", database)
    if unvalidated.strip() != "0":
        raise ValueError("Vincoli FK non validati")


def fix_client_links(database, source_origin, client_url):
    m = module()
    m.valid_url(source_origin.rstrip("/") + "/")
    m.valid_url(client_url.rstrip("/") + "/")
    # Change only the explicitly identified source Client origin, not other links.
    old = source_origin.rstrip("/").replace("'", "''")
    new = client_url.rstrip("/").replace("'", "''")
    pg("UPDATE sinergia_configurator.ana_tmt_tab SET tmt=replace(tmt,"
       f"'{old}','{new}');", database)


def align_local_ownership(database):
    # Source owners/ACLs are deliberately excluded; reinstate the local role.
    if pg("SELECT count(*) FROM pg_roles WHERE rolname='sinergia'", "postgres").strip() != "1":
        raise ValueError("Ruolo applicativo locale mancante")
    pg("""
    BEGIN;
    DO $ownership$
    DECLARE r record;
    BEGIN
      FOR r IN SELECT nspname FROM pg_namespace WHERE nspname IN
        ('communicator','log_manager','sinergia_configurator',
         'sinergia_entity','sinergia_user_manager')
      LOOP EXECUTE format('ALTER SCHEMA %I OWNER TO sinergia', r.nspname); END LOOP;
      FOR r IN SELECT n.nspname,c.relname,c.relkind FROM pg_class c
        JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname IN
        ('communicator','log_manager','sinergia_configurator',
         'sinergia_entity','sinergia_user_manager')
        AND c.relkind IN ('r','p','v','m','S')
        ORDER BY CASE WHEN c.relkind='S' THEN 1 ELSE 0 END
      LOOP EXECUTE format('ALTER %s %I.%I OWNER TO sinergia',
        CASE r.relkind WHEN 'S' THEN 'SEQUENCE' WHEN 'v' THEN 'VIEW'
          WHEN 'm' THEN 'MATERIALIZED VIEW' ELSE 'TABLE' END,r.nspname,r.relname);
      END LOOP;
    END $ownership$;
    COMMIT;
    """, database)


def prepare(source, client_url, source_client_origin=None):
    work = source / "adapted"
    if work.exists():
        raise ValueError("Preparazione gia presente")
    work.mkdir(mode=0o700)
    shutil.copytree(source / "mongo", work / "mongo")
    # Exclude source Mongo accounts and historical SQL databases.
    shutil.rmtree(work / "mongo/admin")
    m = module()
    technical = m.technical_rows(Local(LIVE))
    m.corrections(Local(STAGE), STAGE, technical, client_url)
    if source_client_origin:
        fix_client_links(STAGE, source_client_origin, client_url)
    align_local_ownership(STAGE)
    command(["node", "-e", r"""
const fs=require('fs'),z=require('zlib');
const {MongoClient,BSON}=require('./sinergia-infra/node_modules/mongodb');
const base=process.argv[1];
function read(n) {const b=z.gunzipSync(fs.readFileSync(base+'/'+n+'.bson.gz'));
 const a=[];for(let o=0;o<b.length;){const s=b.readInt32LE(o);
 if(s<5||o+s>b.length)throw Error('BSON non valido');
 a.push(BSON.deserialize(b.subarray(o,o+s),{promoteValues:false}));o+=s;}return a;}
(async()=>{const c=await MongoClient.connect('mongodb://127.0.0.1:27029/?directConnection=true',
 {promoteValues:false});try {for(const n of ['KieServerConfig','BusinessCentralServerConfig']){
 const incoming=read(n),live=await c.db('SinergiaEngine').collection(n).find({}).toArray();
 const key=d=>String(d.tenantId)+':'+String(d.type);
 if(new Set(incoming.map(key)).size!==incoming.length||new Set(live.map(key)).size!==live.length)
   throw Error('Configurazione ambigua');
 if(n==='KieServerConfig'&&(!incoming.length||incoming.some(d=>!live.some(l=>key(d)===key(l)))))
   throw Error('Configurazione locale KIE assente');
 const adjusted=incoming.filter(d=>live.some(l=>key(d)===key(l))).map(d=>{
   const l=live.find(l=>key(d)===key(l));
   return {...l,_id:d._id,tenantId:d.tenantId,type:d.type};});
 fs.writeFileSync(base+'/'+n+'.bson.gz',z.gzipSync(Buffer.concat(adjusted.map(d=>BSON.serialize(d)))));
 } }finally{await c.close();}})().catch(()=>process.exitCode=1);
""", str(work / "mongo/SinergiaEngine")])
    mongo("restore", work / "mongo", MAPPING)
    mongo("verify", work / "mongo", MAPPING)
    audit(STAGE, MAPPING["master"], work / "integrity-stage.json")
    # Prove a second SQL restore, including data, schema, indexes and sequences.
    dump = work / "corrected.dump"
    command(["pg_dump", *PG, "-d", STAGE, "-Fc", "-f", str(dump)])
    pg("CREATE DATABASE sinergia_rocky_roundtrip TEMPLATE template0", "postgres")
    command(["pg_restore", *PG, "-d", "sinergia_rocky_roundtrip", "--no-owner",
             "--no-acl", "--exit-on-error", "--single-transaction", str(dump)])
    before = m.audit_pg(Local(STAGE), STAGE)
    after = m.audit_pg(Local("sinergia_rocky_roundtrip"), "sinergia_rocky_roundtrip")
    if before != after:
        raise ValueError("Confronto SQL round-trip non riuscito")
    (work / "prepared.json").write_text(json.dumps({
        "stage": STAGE, "mongoMapping": MAPPING, "sqlRoundTrip": True,
        "mongoCanonicalComparison": True,
        "localTechnicalConfigurationPreserved": True,
        "smtpDisabled": True, "businessCentralDisabled": True}, indent=2) + "\n")
    print("Staging e round-trip PostgreSQL/Mongo verificati")


def apply(source):
    work = source / "adapted"
    if not (work / "prepared.json").is_file():
        raise ValueError("Staging non verificato")
    # Never import over live application connections.
    import socket
    for port in [8080, 8099, 8087, 8084, 8083, 8088, 8090, 8082, 8085, 18180]:
        with socket.socket() as s:
            s.settimeout(.3)
            if s.connect_ex(("127.0.0.1", port)) == 0:
                raise ValueError("Servizio attivo; importazione rifiutata")
    m = module()
    # The previous SQL database is retained as an extra recovery route.
    m.switch_pg(Local(LIVE), STAGE, PREVIOUS)
    (work / "switch-state.json").write_text('{"postgresSwitched":true,"mongoSwitched":false}\n')
    mongo("restore", work / "mongo", {"master": "master", "SinergiaEngine": "SinergiaEngine"},
          allowLive=True)
    (work / "switch-state.json").write_text('{"postgresSwitched":true,"mongoSwitched":true}\n')
    mongo("verify", work / "mongo", {"master": "master", "SinergiaEngine": "SinergiaEngine"})
    if m.audit_pg(Local(LIVE), LIVE) != m.audit_pg(Local("sinergia_rocky_roundtrip"), "sinergia_rocky_roundtrip"):
        raise ValueError("Confronto SQL finale non riuscito")
    audit(LIVE, "master", work / "integrity-live.json")
    print("Importazione completata e confronto finale verificato")


if __name__ == "__main__":
    os.umask(0o077)
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=["prepare", "apply", "audit"])
    parser.add_argument("source", type=Path)
    parser.add_argument("--client-url")
    parser.add_argument("--source-client-origin")
    parser.add_argument("--accept-known", action="append", default=[],
                        help="NOME=N: difetto noto dei dati sorgente, tollerato solo con questo conteggio esatto")
    args = parser.parse_args()
    ACCEPTED.update({k: int(v) for k, v in (a.split("=", 1) for a in args.accept_known)})
    try:
        if args.action == "prepare":
            if not args.client_url:
                raise ValueError("URL Client esplicito richiesto")
            prepare(args.source, args.client_url, args.source_client_origin)
        elif args.action == "apply":
            apply(args.source)
        else:
            audit(LIVE, "master", args.source / "adapted/integrity-live.json")
    except Exception as e:
        print("Operazione bloccata: " + type(e).__name__)
        # Subprocess diagnostics can contain row values and credentials.
        if isinstance(e, ValueError):
            print(str(e))
        raise SystemExit(1)
