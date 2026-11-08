#!/usr/bin/env node
'use strict';
// Workspace-root invocation. No temporary dependencies or legacy endpoints.
const fs = require('node:fs');
const path = require('node:path');
const { MongoClient, BSON } = require(path.resolve('sinergia-infra/node_modules/mongodb'));
const [action, output, confirmation] = process.argv.slice(2);
const databases = ['master', 'SinergiaEngine'];
const uri = 'mongodb://127.0.0.1:27029/?directConnection=true';
const safeName = name => {
  if (!/^[A-Za-z0-9_.-]+$/.test(name) || name === '.' || name === '..') {
    throw new Error('Nome collection non supportato');
  }
  return name;
};
function documents(file) {
  const data = fs.readFileSync(file);
  const docs = [];
  for (let offset = 0; offset < data.length;) {
    if (offset + 4 > data.length) throw new Error('BSON troncato');
    const size = data.readInt32LE(offset);
    if (size < 5 || offset + size > data.length) throw new Error('Lunghezza BSON non valida');
    docs.push(BSON.deserialize(data.subarray(offset, offset + size),
      { promoteValues: false, promoteLongs: false }));
    offset += size;
  }
  return docs;
}
function inventory() {
  const rows = JSON.parse(fs.readFileSync(path.join(output, 'mongo-inventory.json'), 'utf8'));
  if (!Array.isArray(rows) || rows.length !== databases.length ||
      !databases.every(name => rows.some(row => row.database === name))) {
    throw new Error('Inventario Mongo incompleto');
  }
  for (const row of rows) {
    if (!databases.includes(row.database)) throw new Error('Database non autorizzato');
    for (const collection of row.collections) {
      safeName(collection.name);
      const base = path.join(output, 'mongo', row.database, collection.name);
      const metadata = BSON.EJSON.parse(fs.readFileSync(base + '.metadata.json', 'utf8'));
      if (!Array.isArray(metadata.indexes)) throw new Error('Metadati indici assenti');
      if (documents(base + '.bson').length !== collection.documents) {
        throw new Error('Conteggio BSON non corrispondente');
      }
    }
  }
  return rows;
}
async function main() {
  if (!output || !['backup', 'verify', 'restore'].includes(action)) {
    throw new Error('Uso: node replit-mongo-snapshot.cjs backup|verify|restore SNAPSHOT [--confirm-overwrite]');
  }
  if (action === 'verify') {
    for (const row of inventory()) {
      console.log(`${row.database}: ${row.collections.length} collection verificate`);
    }
    return;
  }
  // Validate all files BEFORE any destructive restore operation.
  const rows = action === 'restore' ? inventory() : [];
  if (action === 'restore' && confirmation !== '--confirm-overwrite') {
    throw new Error('Il ripristino cancella master e SinergiaEngine: serve --confirm-overwrite');
  }
  const client = new MongoClient(uri);
  try {
    await client.connect();
    if (action === 'backup') {
      const available = (await client.db('admin').admin().listDatabases()).databases.map(db => db.name);
      if (!databases.every(name => available.includes(name))) throw new Error('Database sorgente mancante');
      for (const name of databases) {
        const db = client.db(name);
        const dir = path.join(output, 'mongo', name);
        fs.mkdirSync(dir, { recursive: true, mode: 0o700 });
        const row = { database: name, collections: [] };
        for (const collection of await db.listCollections().toArray()) {
          safeName(collection.name);
          if (collection.type !== 'collection' || collection.options?.timeseries) {
            throw new Error('Tipo collection non supportato');
          }
          const base = path.join(dir, collection.name);
          const fd = fs.openSync(base + '.bson', 'wx', 0o600);
          let count = 0;
          try {
            // Raw wire BSON preserves Int32/Double/Long, binary and ObjectId exactly.
            for await (const doc of db.collection(collection.name).find({}, { raw: true })) {
              if (!Buffer.isBuffer(doc)) throw new Error('Il driver non restituisce BSON originale');
              let offset = 0;
              while (offset < doc.length) offset += fs.writeSync(fd, doc, offset, doc.length - offset);
              count++;
            }
          } finally { fs.closeSync(fd); }
          const metadata = { options: collection.options,
            indexes: await db.collection(collection.name).listIndexes().toArray() };
          fs.writeFileSync(base + '.metadata.json',
            BSON.EJSON.stringify(metadata, { relaxed: false }, 2), { mode: 0o600, flag: 'wx' });
          row.collections.push({ name: collection.name, documents: count });
        }
        rows.push(row);
        console.log(`${name}: ${row.collections.length} collection salvate`);
      }
      fs.writeFileSync(path.join(output, 'mongo-inventory.json'),
        JSON.stringify(rows, null, 2) + '\n', { mode: 0o600, flag: 'wx' });
    } else {
      for (const row of rows) {
        const db = client.db(row.database);
        await db.dropDatabase();
        for (const collection of row.collections) {
          const base = path.join(output, 'mongo', row.database, collection.name);
          const metadata = BSON.EJSON.parse(fs.readFileSync(base + '.metadata.json', 'utf8'));
          await db.createCollection(collection.name, metadata.options);
          const coll = db.collection(collection.name);
          const docs = documents(base + '.bson');
          for (let offset = 0; offset < docs.length; offset += 500) {
            await coll.insertMany(docs.slice(offset, offset + 500), { bypassDocumentValidation: true });
          }
          for (const index of metadata.indexes.filter(index => index.name !== '_id_')) {
            const { key, v, ns, ...options } = index;
            await coll.createIndex(key, options);
          }
          if (await coll.countDocuments({}) !== collection.documents) {
            throw new Error('Conteggio dopo il ripristino non corrispondente');
          }
        }
        console.log(`${row.database}: ripristino completato`);
      }
    }
  } finally { await client.close(); }
}
main().catch(error => { console.error(error.message); process.exitCode = 1; });