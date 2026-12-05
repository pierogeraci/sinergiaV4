/*
 * Sola lettura: riferimenti alle policy salvati sugli item di un'entità e loro risoluzione
 * con le stesse regole dell'engine corretto (id corrente, chiave stabile, nome, storico).
 * Non stampa titoli né contenuti degli item, solo identificativi tecnici e conteggi.
 */
'use strict';
const fs = require('fs');
const path = require('path');
const {createRequire} = require('module');

async function main() {
  const s = JSON.parse(fs.readFileSync(0, 'utf8'));
  const {MongoClient, ObjectId} = createRequire(path.resolve(s.modules, 'package.json'))('mongodb');
  const client = new MongoClient(s.uri, {serverSelectionTimeoutMS: 15000, socketTimeoutMS: 60000});
  const hex = v => (v == null ? null : String(v));
  const blank = v => v == null || String(v).trim() === '';
  const options = {maxTimeMS: 60000};
  let unresolved = 0;
  try {
    await client.connect();
    const db = client.db(s.database);
    const versions = await db.collection('SinergiaEntityModel').find({entityName: s.entity}, {
      projection: {_id: 1, version: 1, endDate: 1, latestVersion: 1, status: 1, modificationDate: 1,
        'policies._id': 1, 'policies.name': 1, 'policies.key': 1}, ...options
    }).toArray();
    if (!versions.length) {
      console.log("Entità '" + s.entity + "' non trovata nel database " + s.database);
      process.exitCode = 2;
      return;
    }
    const open = versions.filter(v => v.endDate == null);
    // Stessa scelta dell'engine: versione più alta fra quelle aperte, preferendo latestVersion,
    // poi la modifica più recente e l'id maggiore.
    const top = Math.max(...open.map(v => v.version || 0));
    const time = v => (v.modificationDate ? new Date(v.modificationDate).getTime() : -Infinity);
    const order = (a, b) => (time(b) - time(a)) || (hex(b._id) > hex(a._id) ? 1 : -1);
    const highest = open.filter(v => (v.version || 0) === top);
    const current = (highest.some(v => v.latestVersion === true)
      ? highest.filter(v => v.latestVersion === true) : highest).sort(order)[0];
    console.log("Entità '" + s.entity + "': versioni totali=" + versions.length + ", chiuse=" +
      (versions.length - open.length) + ", corrente=" + (current ? ('v' + current.version + ' ' + current.status) : 'NESSUNA'));
    const policies = (current && current.policies) || [];
    const effectiveKey = p => blank(p.key) ? hex(p._id) : String(p.key);
    console.log('Policy correnti:');
    for (const p of policies)
      console.log('  - ' + p.name + ' id=' + hex(p._id) + ' chiave=' + (blank(p.key) ? '(assente, vale l\'id)' : p.key));

    const history = id => {
      const identities = new Map();
      let open = 0, closed = 0;
      for (const v of versions) for (const p of (v.policies || [])) {
        if (hex(p._id) !== id || blank(p.name)) continue;
        identities.set(p.name + '|' + (blank(p.key) ? '' : p.key), {name: p.name, key: blank(p.key) ? null : String(p.key)});
        if (v.endDate == null) open++; else closed++;
      }
      const names = [...identities.values()].map(i => "'" + i.name + "'" + (i.key ? ' chiave=' + i.key : ''));
      const where = open + closed ? [closed + ' versioni chiuse e ' + open + ' aperte, nome ' + names.join(' / ')] : [];
      // Come l'engine: le copie senza chiave sono la stessa policy; conflitto solo con nomi
      // diversi o più chiavi valorizzate diverse.
      const distinctNames = new Set([...identities.values()].map(i => i.name));
      const distinctKeys = new Set([...identities.values()].filter(i => i.key).map(i => i.key));
      const consolidated = distinctNames.size === 1 && distinctKeys.size <= 1
        ? {name: [...distinctNames][0], key: distinctKeys.size ? [...distinctKeys][0] : null} : null;
      return {identities: [...identities.values()], consolidated, where};
    };
    const among = (id, key, name) => {
      if (id) { const m = policies.filter(p => hex(p._id) === id); if (m.length === 1) return {policy: m[0], via: 'id corrente'}; }
      if (!blank(key)) { const m = policies.filter(p => effectiveKey(p) === key); return m.length === 1 ? {policy: m[0], via: 'chiave'} : null; }
      if (!blank(name)) { const m = policies.filter(p => p.name === name); return m.length === 1 ? {policy: m[0], via: 'nome'} : null; }
      return null;
    };
    const resolve = (id, key, name) => {
      const direct = among(id, key, name);
      if (direct || !id || !blank(key) || !blank(name)) return direct;
      const byOriginalId = policies.filter(p => !blank(p.key) && String(p.key) === id);
      if (byOriginalId.length === 1) return {policy: byOriginalId[0], via: 'id originale = chiave corrente'};
      const h = history(id);
      if (!h.consolidated) return null;
      const r = among(null, h.consolidated.key, h.consolidated.name);
      return r ? {policy: r.policy, via: 'storico (' + h.where.join(', ') + ') -> ' + r.via} : null;
    };

    for (const raw of s.policyIds) {
      const h = history(raw);
      console.log('\nPolicy richiesta ' + raw + ': ' + (h.where.length
        ? 'presente in ' + h.where.join(', ')
        : 'NON presente in nessuna versione di ' + s.entity));
      const r = resolve(raw, null, null);
      console.log('  Risoluzione per un item con il solo id: ' + (r ? "policy corrente '" + r.policy.name + "' via " + r.via : 'NON RISOLVIBILE (accesso negato)'));
    }

    const collection = s.entity + 'Instances';
    const exists = (await db.listCollections({name: collection}, {nameOnly: true}).toArray()).length > 0;
    if (!exists) {
      console.log('\nCollection ' + collection + ' assente.');
      return;
    }
    const groups = await db.collection(collection).aggregate([
      {$match: {endDate: null}},
      {$group: {_id: {
        workflowFree: {$eq: [{$ifNull: ['$taskSummary', null]}, null]},
        policyId: {$ifNull: ['$taskSummary.zoonWorkflowNode.policyId', null]},
        policyName: {$ifNull: ['$taskSummary.zoonWorkflowNode.policyName', null]},
        policyKey: {$ifNull: ['$taskSummary.zoonWorkflowNode.policyKey', null]},
        nodeName: {$ifNull: ['$taskSummary.zoonWorkflowNode.name', null]}},
        count: {$sum: 1}}},
      {$sort: {count: -1}}
    ], {allowDiskUse: true, ...options}).toArray();
    console.log('\nItem attivi in ' + collection + ' per riferimento di policy:');
    for (const g of groups) {
      const k = g._id;
      let outcome;
      if (k.workflowFree) outcome = 'senza workflow: visibile senza policy';
      else if (!k.policyId && blank(k.policyName) && blank(k.policyKey)) { outcome = 'nodo senza policy: NEGATO'; unresolved += g.count; }
      else {
        const r = resolve(hex(k.policyId), k.policyKey, k.policyName);
        if (r) outcome = "policy corrente '" + r.policy.name + "' via " + r.via;
        else { outcome = 'NON RISOLVIBILE: NEGATO'; unresolved += g.count; }
      }
      console.log('  ' + g.count + ' item | nodo=' + (k.nodeName || '-') + ' id=' + (hex(k.policyId) || '-') +
        ' nome=' + (k.policyName || '-') + ' chiave=' + (k.policyKey || '-') + ' => ' + outcome);
    }
    console.log('\nItem attivi con policy non risolvibile: ' + unresolved);
    console.log('Nota: risolvere la policy non basta per vederli: servono anche ACE della policy per il profilo dell\'utente.');
  } finally {
    await client.close();
  }
  process.exitCode = process.exitCode || (unresolved ? 1 : 0);
}

main().catch(e => { console.error('ERRORE: ' + e.message.replace(/mongodb:\/\/[^@\s]*@/g, 'mongodb://***@')); process.exit(2); });
