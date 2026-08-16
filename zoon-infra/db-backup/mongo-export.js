#!/usr/bin/env node
/**
 * mongo-export.js — esporta tutte le collection del tenant MongoDB in JSON (EJSON)
 * Uso: node mongo-export.js <output-dir>
 */
const { MongoClient } = require('/tmp/mongonode/node_modules/mongodb');
const { EJSON }       = require('/tmp/mongonode/node_modules/bson');
const fs = require('fs');
const path = require('path');

const MONGO_URI = 'mongodb://localhost:27017/?directConnection=true';
const DB_NAME   = 'master';
const outDir    = process.argv[2] || '/tmp/mongo-backup';

(async () => {
  fs.mkdirSync(outDir, { recursive: true });
  const client = new MongoClient(MONGO_URI);
  await client.connect();
  const db = client.db(DB_NAME);

  const collections = await db.listCollections().toArray();
  console.log(`[mongo-export] DB: ${DB_NAME}  collections: ${collections.length}`);

  for (const col of collections) {
    const name = col.name;
    const docs = await db.collection(name).find({}).toArray();
    const outFile = path.join(outDir, `${name}.json`);
    fs.writeFileSync(outFile, EJSON.stringify(docs, { relaxed: false }, 2));
    console.log(`[mongo-export]   ${name}: ${docs.length} documenti → ${outFile}`);
  }

  await client.close();
  console.log('[mongo-export] completato');
})().catch(e => { console.error('[mongo-export] ERRORE:', e.message); process.exit(1); });
