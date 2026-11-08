#!/usr/bin/env node
/**
 * mongo-import.js — ripristina tutte le collection MongoDB da file JSON (EJSON)
 * Uso: node mongo-import.js <input-dir>
 *
 * ATTENZIONE: ogni collection viene SVUOTATA prima dell'import.
 * Le associazioni con PostgreSQL (jcr_uuid ↔ _id) vengono mantenute
 * perché si ripristinano i _id originali.
 */
const { MongoClient } = require('/tmp/mongonode/node_modules/mongodb');
const { EJSON }       = require('/tmp/mongonode/node_modules/bson');
const fs   = require('fs');
const path = require('path');

const MONGO_URI = 'mongodb://localhost:27017/?directConnection=true';
const DB_NAME   = 'master';
const inDir     = process.argv[2] || '/tmp/mongo-backup';

// Ordine di import rispetta dipendenze tra collection
const IMPORT_ORDER = [
  'GroupCollection',
  'RoleCollection',
  'ZoonApplicationRoleModel',
  'ProfileCollection',
  'UserCollection',
  'ZoonEntityModel',
  'ZoonEntityHierarchy',
  'Property2Entity',
  'Property2Structured',
  'Layout2Entity',
  'Component2Layout',
  'Component2Permission',
  'Permission2Entity',
  'Permission2Job',
  'Action2Entity',
  'Action2Job',
  'Job2Entity',
  'Job2ApplicationRole',
  'Job2Policy',
  'Policy2Entity',
  'Policy2Workflow',
  'Workflow2Entity',
  'Action2Entity',
  'Events',
];

(async () => {
  if (!fs.existsSync(inDir)) {
    console.error(`[mongo-import] Directory non trovata: ${inDir}`);
    process.exit(1);
  }

  const client = new MongoClient(MONGO_URI);
  await client.connect();
  const db = client.db(DB_NAME);

  // Leggi tutti i file .json disponibili nella dir
  const files = fs.readdirSync(inDir).filter(f => f.endsWith('.json'));
  const available = new Set(files.map(f => path.basename(f, '.json')));

  // Prima importa nell'ordine specificato, poi le eventuali rimanenti
  const ordered   = IMPORT_ORDER.filter(c => available.has(c));
  const remaining = [...available].filter(c => !IMPORT_ORDER.includes(c));
  const toImport  = [...ordered, ...remaining];

  // Deduplica (Action2Entity appare due volte nell'ordine per errore storico)
  const seen = new Set();
  const deduped = toImport.filter(c => { if (seen.has(c)) return false; seen.add(c); return true; });

  console.log(`[mongo-import] DB: ${DB_NAME}  file trovati: ${files.length}`);

  for (const name of deduped) {
    const inFile = path.join(inDir, `${name}.json`);
    if (!fs.existsSync(inFile)) { console.log(`[mongo-import]   ${name}: file mancante, salto`); continue; }

    const raw  = fs.readFileSync(inFile, 'utf8');
    const docs = EJSON.parse(raw);

    if (!Array.isArray(docs) || docs.length === 0) {
      console.log(`[mongo-import]   ${name}: vuoto, salto`);
      continue;
    }

    const col = db.collection(name);
    await col.deleteMany({});                  // svuota
    await col.insertMany(docs, { ordered: false });
    console.log(`[mongo-import]   ${name}: ${docs.length} documenti inseriti`);
  }

  await client.close();
  console.log('[mongo-import] completato');
})().catch(e => { console.error('[mongo-import] ERRORE:', e.message); process.exit(1); });
