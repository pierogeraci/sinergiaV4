/* Sola lettura: entità il cui nodo Start ha una policy non collegata a nessuna entità. */
'use strict';
const fs = require('fs');
const path = require('path');
const {createRequire} = require('module');

async function main() {
  const s = JSON.parse(fs.readFileSync(0, 'utf8'));
  const {MongoClient} = createRequire(path.resolve(s.modules, 'package.json'))('mongodb');
  const client = new MongoClient(s.uri, {serverSelectionTimeoutMS: 15000});
  const hex = v => (v == null ? null : String(v));
  let bad = 0, checked = 0;
  try {
    await client.connect();
    const db = client.db(s.database);
    const rel = new Map();
    for await (const r of db.collection('Policy2Entity').find({}))
      rel.set(hex(r.policyId), r);
    const entities = new Map();
    // Tutte le versioni, anche chiuse: la relazione può puntare a una versione precedente.
    const every = await db.collection('SinergiaEntityModel').find({}).toArray();
    for (const e of every) entities.set(hex(e._id), e);
    const all = every.filter(e => e.endDate == null);
    // Come l'engine: solo l'ultima versione di ogni nome.
    const latest = new Map();
    for (const e of all) {
      const cur = latest.get(e.entityName);
      if (!cur || (e.version || 0) > (cur.version || 0)) latest.set(e.entityName, e);
    }
    for (const e of latest.values()) {
      const wf = (e.workflows || []).find(w => hex(w._id) === hex(e.defaultWorkflowId));
      if (!wf) continue;
      const start = ((wf.process || {}).nodes || []).find(n => n.type === 'StartNode');
      if (!start) continue;
      checked++;
      const pid = hex(start.policyId);
      const r = rel.get(pid);
      let problem = null;
      if (!pid) problem = 'il nodo Start non ha policy';
      else if (!r) problem = 'nessuna relazione Policy2Entity per la policy ' + pid;
      else if (!(r.childrenIds || []).length) problem = 'relazione Policy2Entity con childrenIds vuoto (policy ' + pid + ')';
      else {
        const missing = r.childrenIds.filter(id => {
          const ent = entities.get(hex(id));
          return !ent || !(ent.policies || []).some(p => hex(p._id) === pid);
        });
        if (missing.length) problem = 'la relazione punta a entità senza quella policy (policy ' + pid + ')';
      }
      if (problem) { bad++; console.log("PROBLEMA entità '" + e.entityName + "' v" + e.version + " " + e.status + " (workflow '" + wf.name + "'): " + problem); }
    }
  } finally { await client.close(); }
  console.log('Entità controllate: ' + checked + ' - con problema: ' + bad);
  process.exitCode = bad ? 1 : 0;
}
main().catch(e => { console.error('ERRORE: ' + e.message); process.exit(2); });
