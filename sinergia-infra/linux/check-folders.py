#!/usr/bin/env python3
"""Diagnostica cartelle Rocky, sola lettura. Nessuna credenziale nel report."""
import argparse
import datetime
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
from urllib.parse import quote


MONGO_JS = r"""
const fs = require('fs'), path = require('path');
const {createRequire} = require('module');
(async () => {
  const s = JSON.parse(fs.readFileSync(0, 'utf8'));
  const {MongoClient, ObjectId} = createRequire(path.resolve(s.modules, 'package.json'))('mongodb');
  const client = new MongoClient(s.uri, {serverSelectionTimeoutMS: 15000, socketTimeoutMS: 60000});
  const result = [];
  const hex = id => id == null ? null : String(id);
  const options = {maxTimeMS: 60000};
  try {
    await client.connect();
    const names = s.databases.length ? s.databases :
      (await client.db('admin').admin().listDatabases({nameOnly: true})).databases
        .map(d => d.name).filter(n => !['admin','local','config'].includes(n));
    for (const name of names) {
      const db = client.db(name);
      const collections = (await db.listCollections({}, {nameOnly:true}).toArray()).map(c => c.name);
      // Nome reale della collection delle definizioni; nessuna euristica basata sui titoli.
      const modelName = 'SinergiaEntityModel';
      const models = collections.includes(modelName) ? await db.collection(modelName).find({}, {
        projection: {_id:1, entityName:1, latestVersion:1, endDate:1, sinergiaFolder:1,
          systemEntity:1, showInClientCatalog:1, status:1, labelMultiIT:1, labelMultiEN:1},
        ...options
      }).toArray() : [];
      const folders = new Set([...s.entities, ...models.filter(m => m.sinergiaFolder === true)
        .map(m => m.entityName).filter(Boolean)]);
      const instances = collections.filter(c => c.endsWith('Instances'));
      if (!models.length && !instances.length) continue;
      const report = {database:name, expectedTenant:name === s.tenant,
        definitionsCollectionPresent:collections.includes(modelName), entities:[], instanceCollections:[]};
      for (const col of instances) {
        const entityName = col.slice(0, -'Instances'.length);
        const count = await db.collection(col).countDocuments({}, options);
        const current = models.filter(m => m.entityName === entityName && m.latestVersion === true && m.endDate == null);
        report.instanceCollections.push({collection:col, count, folder:folders.has(entityName),
          currentDefinition:current.length > 0});
      }
      const parentCache = new Map();
      async function resolveParent(id) {
        const key = hex(id);
        if (parentCache.has(key)) return parentCache.get(key);
        // Non convertire stringhe in ObjectId: una stringa nel campo padre non corrisponde
        // alla ricerca dell'applicazione, che usa un ObjectId BSON.
        if (!(id instanceof ObjectId)) return {state:'invalid_parent_type'};
        for (const col of instances) {
          const p = await db.collection(col).findOne({_id:id}, {
            projection:{_id:1,endDate:1}, ...options});
          if (p) {
            const defs = models.filter(m => m.entityName === col.slice(0,-9)
              && m.latestVersion === true && m.endDate == null);
            const value = {state:p.endDate != null ? 'retired_parent' :
              defs.some(m => m.sinergiaFolder === true) ? 'active_folder' : 'parent_not_current_folder',
              collection:col};
            parentCache.set(key,value);
            return value;
          }
        }
        const value = {state:'missing_parent'};
        parentCache.set(key,value);
        return value;
      }
      for (const entityName of [...folders].sort()) {
        const col = entityName + 'Instances', collection = db.collection(col);
        const definitions = models.filter(m => m.entityName === entityName);
        const current = definitions.filter(m => m.latestVersion === true && m.endDate == null);
        const r = {entityName, collection:col, collectionPresent:collections.includes(col),
          definitions:definitions.map(m => ({id:hex(m._id),current:m.latestVersion === true && m.endDate == null,
            folder:m.sinergiaFolder === true, status:m.status ?? null,
            showInClientCatalog:m.showInClientCatalog ?? null, systemEntity:m.systemEntity === true,
            labelIT:m.labelMultiIT ?? null,labelEN:m.labelMultiEN ?? null})),
          currentFolder:current.some(m => m.sinergiaFolder === true),
          total:0, active:0, retired:0, roots:0, withParent:0,
          parentGroups:[], hierarchyIssues:{invalidAncestorsType:0,lastAncestorMismatch:0},
          samples:[]};
        if (!r.collectionPresent) {report.entities.push(r); continue;}
        r.total = await collection.countDocuments({}, options);
        r.active = await collection.countDocuments({endDate:null}, options);
        r.retired = r.total-r.active;
        r.roots = await collection.countDocuments({endDate:null,sinergiaParentId:null}, options);
        r.withParent = r.active-r.roots;
        const parents = await collection.aggregate([
          {$match:{endDate:null,sinergiaParentId:{$ne:null}}},
          {$group:{_id:'$sinergiaParentId',count:{$sum:1}}}
        ],options).toArray();
        for (const group of parents) r.parentGroups.push({
          parentId:hex(group._id), count:group.count, ...await resolveParent(group._id)});
        // Scansione con proiezione: nessun contenuto, allegato, password o ACE esportato.
        const cursor = collection.find({endDate:null}, {projection:{
          _id:1,sinergiaParentId:1,sinergiaAncestors:1,creationDate:1,'data.title':1}, ...options});
        try {
          for await (const doc of cursor) {
            const ancestors = doc.sinergiaAncestors;
            if (!Array.isArray(ancestors)) r.hierarchyIssues.invalidAncestorsType++;
            else if ((hex(ancestors[ancestors.length-1]) ?? null) !== hex(doc.sinergiaParentId))
              r.hierarchyIssues.lastAncestorMismatch++;
            if (r.samples.length < s.limit) r.samples.push({
              id:hex(doc._id), title:doc.data?.title ?? null,
              parentId:hex(doc.sinergiaParentId), creationDate:doc.creationDate ?? null});
          }
        } finally {await cursor.close();}
        report.entities.push(r);
      }
      result.push(report);
    }
    console.log(JSON.stringify(result));
  } finally {await client.close();}
})().catch(() => {console.error('Lettura MongoDB fallita; dettagli riservati omessi.');process.exit(1);});
"""


SQL = """
BEGIN TRANSACTION READ ONLY;
SET LOCAL statement_timeout = '60s';
SELECT coalesce(json_agg(t), '[]'::json) FROM (
 SELECT jcr_nom_ent AS "entityName", jcr_uuid_ent AS "definitionId",
        lbl_ent_mul_lng AS label, sti_ent_mul_lng AS subtitle
 FROM sinergia_entity.ana_ent_tab ORDER BY jcr_nom_ent, jcr_uuid_ent
) t;
COMMIT;
"""


def run(command, *, data="", env=None):
    result = subprocess.run([str(c) for c in command], input=data, text=True,
                            stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                            env=env, timeout=900)
    if result.returncode:
        raise RuntimeError(f"{Path(command[0]).name}: lettura fallita; dettagli riservati omessi")
    return result.stdout.strip()


def compare(mongo, sql):
    rows = []
    for database in mongo:
        for entity in database["entities"]:
            matches = [r for r in sql if r["entityName"] == entity["entityName"]]
            current_ids = {d["id"] for d in entity["definitions"] if d["current"]}
            rows.append({
                "database": database["database"], "entityName": entity["entityName"],
                "mongoInstances": entity["total"], "mongoActiveInstances": entity["active"],
                "sqlDefinitionRows": len(matches),
                "sqlMatchingCurrentDefinition": any(r.get("definitionId") in current_ids for r in matches)
            })
    return rows


def private_report(path, report):
    # Non sovrascrivere file esistenti o seguire link simbolici.
    fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    with os.fdopen(fd, "w") as stream:
        json.dump(report, stream, ensure_ascii=False, indent=2)
        stream.write("\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance", required=True, help="Nome breve istanza Rocky, ad esempio test")
    parser.add_argument("--database", action="append", default=[], help="Mongo DB da esaminare; ripetibile. Default: tutti i DB applicativi")
    parser.add_argument("--entity", action="append", default=[], help="Nome tecnico aggiuntivo da contare anche senza flag cartella")
    parser.add_argument("--limit", type=int, default=5, help="Campioni per entità (0 per non includere titoli)")
    parser.add_argument("--out", type=Path, help="Report JSON nuovo, permessi 600")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-z][a-z0-9-]{0,19}", args.instance) or not 0 <= args.limit <= 100:
        parser.error("Istanza non valida o limite fuori intervallo 0..100")
    if os.geteuid() != 0:
        parser.error("Eseguire con sudo python3 check-folders.py --instance test")
    for tool in ("node", "psql", "runuser"):
        if not shutil.which(tool):
            parser.error("Strumento mancante: " + tool)
    config = json.loads((Path("/etc/sinergia") / args.instance / "instance.json").read_text())
    root = Path("/opt") / ("sinergia-" + args.instance)
    modules = root / "release/bin"
    if not (modules / "node_modules/mongodb").is_dir():
        raise RuntimeError("Driver MongoDB assente da release/bin/node_modules/mongodb")
    uri = (f"mongodb://installer:{quote(config['mongo_admin_password'], safe='')}"
           f"@127.0.0.1:{config['ports']['mongo']}/"
           "?authSource=admin&replicaSet=sinergia&directConnection=true")
    settings = {"uri":uri, "modules":str(modules), "tenant":config["tenant"],
                "entities":args.entity, "databases":args.database, "limit":args.limit}
    # Segreti solo su stdin verso il driver, mai negli argomenti del processo o nel report.
    mongo = json.loads(run(["node", "-e", MONGO_JS], data=json.dumps(settings)))
    report = {"timestamp":datetime.datetime.now(datetime.timezone.utc).isoformat(),
              "instance":args.instance, "expectedMongoDatabase":config["tenant"],
              "sqlDatabase":config["database"], "mongo":mongo,
              "notes":["Istanze archiviate in MongoDB; SQL contiene definizioni, non copie delle istanze.",
                       "Conteggi fisici senza filtro permessi/ACE e senza limitazioni della UI.",
                       "Nessuna scrittura sui database. Nessuna verifica completa delle autorizzazioni.",
                       "Letture successive non atomiche: eseguire senza creazioni/spostamenti concorrenti.",
                       "Definizioni cartella anche storiche; usare --entity folder per il tipo letterale folder."]}
    sql_error = None
    try:
        env = {k:v for k,v in os.environ.items() if not k.startswith("PG")}
        sql = json.loads(run(["runuser", "-u", config["user"], "--", "psql",
            "-h", root / "data/socket", "-p", config["ports"]["postgres"],
            "-U", "postgres", "-w", "-d", config["database"], "-X", "-qAt",
            "-v", "ON_ERROR_STOP=1"], data=SQL, env=env))
        report["sqlDefinitions"] = sql
        report["comparison"] = compare(mongo, sql)
    except (RuntimeError, ValueError, subprocess.TimeoutExpired):
        sql_error = "Verifica SQL fallita; non interpretare l'assenza di dati SQL come zero."
        report["sqlError"] = sql_error
    for db in mongo:
        db["folderTotals"] = {
            field: sum(entity[field] for entity in db["entities"])
            for field in ("total", "active", "retired", "roots", "withParent")
        }
    if args.out:
        private_report(args.out, report)
    print("Diagnostica SOLA LETTURA - istanza", args.instance)
    print("MongoDB atteso:", config["tenant"], "| DB SQL:", config["database"])
    print("SQL: configurazioni delle entita, NON copie delle istanze.")
    for db in mongo:
        print("\nMongoDB:", db["database"], "(tenant atteso)" if db["expectedTenant"] else "(ALTRO DB)")
        for e in db["entities"]:
            bad = sum(p["count"] for p in e["parentGroups"] if p["state"] != "active_folder")
            print(f"  {e['entityName']}: totali={e['total']} attive={e['active']} "
                  f"ritirate={e['retired']} radici={e['roots']} con_padre={e['withParent']} "
                  f"problemi_padre={bad} cartella_corrente={e['currentFolder']}")
        print("  TOTALE tipi cartella (comprese definizioni storiche e --entity):",
              json.dumps(db["folderTotals"], ensure_ascii=False))
        for c in db["instanceCollections"]:
            if c["count"] and not c["currentDefinition"]:
                print(f"  ATTENZIONE: {c['collection']} contiene {c['count']} istanze senza definizione corrente")
    for row in report.get("comparison", []):
        print(f"SQL [{row['database']}/{row['entityName']}]: definizioni={row['sqlDefinitionRows']} "
              f"riferimento_corrente_coincide={row['sqlMatchingCurrentDefinition']}")
    if sql_error:
        print(sql_error)
    if args.out:
        print("Report:", args.out)
    else:
        print("\nJSON dettagliato:\n" + json.dumps(report, ensure_ascii=False, indent=2))
    return 2 if sql_error else 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (Exception, KeyboardInterrupt):
        # Driver e strumenti possono includere URI/password nei messaggi: non esporli.
        print("Diagnostica interrotta: verificare configurazione, strumenti, accesso e percorso report. "
              "Dettagli riservati omessi; nessuna riparazione effettuata.", file=sys.stderr)
        sys.exit(1)
