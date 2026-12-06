'use strict';
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const { MongoClient, BSON } = require('../runtime/node_modules/mongodb');
const [action, directory, rawPort] = process.argv.slice(2);
const port = Number(rawPort);
const databases = ['master', 'SinergiaEngine'];
if (!Number.isInteger(port) || port < 1024 || port > 65535 ||
    !['export', 'restore', 'initialize'].includes(action) || !directory) {
  console.error('Argomenti snapshot non validi');
  process.exit(2);
}
const uri = `mongodb://127.0.0.1:${port}/?directConnection=true`;
const safeName = name => {
  if (!/^[A-Za-z0-9_.-]+$/.test(name) || name === '.' || name === '..') {
    throw Error('Nome collection non supportato');
  }
  return name;
};
function *readBson(file) {
  const fd = fs.openSync(file, 'r');
  try {
    const size = fs.statSync(file).size;
    let offset = 0;
    while (offset < size) {
      const header = Buffer.alloc(4);
      if (fs.readSync(fd, header, 0, 4, offset) !== 4) throw Error('BSON troncato');
      const length = header.readInt32LE(0);
      if (length < 5 || length > 16 * 1024 * 1024 || offset + length > size) {
        throw Error('Lunghezza BSON non valida');
      }
      const bytes = Buffer.alloc(length);
      if (fs.readSync(fd, bytes, 0, length, offset) !== length) throw Error('BSON troncato');
      yield BSON.deserialize(bytes, { promoteValues: false, promoteLongs: false });
      offset += length;
    }
  } finally { fs.closeSync(fd); }
}
function writeAll(fd, bytes) {
  let offset = 0;
  while (offset < bytes.length) offset += fs.writeSync(fd, bytes, offset);
}
async function main() {
  const client = await MongoClient.connect(uri, { serverSelectionTimeoutMS: 10000 });
  try {
    if (action === 'initialize') {
      try {
        const state = await client.db('admin').command({ replSetGetStatus: 1 });
        if (state.set !== 'rsSinergiaAcceptance') throw Error('Replica set inatteso');
      } catch (e) {
        if (e.code !== 94) throw e;
        await client.db('admin').command({ replSetInitiate: {
          _id: 'rsSinergiaAcceptance', members: [{ _id: 0, host: `127.0.0.1:${port}` }],
        } });
      }
      for (let n = 0; n < 90; n++) {
        if ((await client.db('admin').command({ hello: 1 })).isWritablePrimary) return;
        await new Promise(r => setTimeout(r, 1000));
      }
      throw Error('MongoDB primary non disponibile');
    }
    if (action === 'export') {
      fs.mkdirSync(directory, { recursive: false, mode: 0o700 });
      const inventory = [];
      const session = client.startSession({ snapshot: true });
      try {
        // Writers must already be stopped. Snapshot read concern also protects
        // against background TTL deletion while the raw BSON is being captured.
        for (const name of databases) {
          const db = client.db(name);
          const collections = await db.listCollections().toArray();
          if (!collections.length) throw Error('Database sorgente assente');
          const row = { database: name, collections: [] };
          const dir = path.join(directory, name);
          fs.mkdirSync(dir, { mode: 0o700 });
          for (const col of collections) {
            safeName(col.name);
            if (col.type !== 'collection' || col.options?.timeseries) {
              throw Error('Tipo collection non supportato');
            }
            const base = path.join(dir, col.name);
            const fd = fs.openSync(base + '.bson', 'wx', 0o600);
            let count = 0;
            const hash = crypto.createHash('sha256');
            try {
              const cursor = db.collection(col.name).find({}, { raw: true, session }).sort({ _id: 1 });
              for await (const bytes of cursor) {
                if (!Buffer.isBuffer(bytes)) throw Error('BSON grezzo non disponibile');
                writeAll(fd, bytes);
                hash.update(bytes);
                count++;
              }
            } finally { fs.closeSync(fd); }
            const metadata = { options: col.options,
              indexes: await db.collection(col.name).listIndexes().toArray() };
            fs.writeFileSync(base + '.metadata.json',
              BSON.EJSON.stringify(metadata, { relaxed: false }), { flag: 'wx', mode: 0o600 });
            row.collections.push({ name: col.name, documents: count, sha256: hash.digest('hex') });
          }
          inventory.push(row);
        }
      } finally { await session.endSession(); }
      fs.writeFileSync(path.join(directory, 'inventory.json'),
        JSON.stringify(inventory), { flag: 'wx', mode: 0o600 });
      console.log('Copia MongoDB completata');
      return;
    }
    const inventory = JSON.parse(fs.readFileSync(path.join(directory, 'inventory.json')));
    if (!Array.isArray(inventory) || inventory.length !== 2 ||
        !databases.every(n => inventory.filter(r => r.database === n).length === 1)) {
      throw Error('Inventario MongoDB non valido');
    }
    for (const row of inventory) {
      if ((await client.db(row.database).listCollections().toArray()).length) {
        throw Error('Database di destinazione non vuoto: ripristino rifiutato');
      }
      for (const col of row.collections) {
        safeName(col.name);
        const base = path.join(directory, row.database, col.name);
        let count = 0;
        for (const ignored of readBson(base + '.bson')) count++;
        if (count !== col.documents) throw Error('Conteggio BSON non valido');
        const metadata = BSON.EJSON.parse(fs.readFileSync(base + '.metadata.json', 'utf8'));
        if (!Array.isArray(metadata.indexes)) throw Error('Metadati indici assenti');
      }
    }
    for (const row of inventory) {
      const db = client.db(row.database);
      for (const col of row.collections) {
        const base = path.join(directory, row.database, col.name);
        const metadata = BSON.EJSON.parse(fs.readFileSync(base + '.metadata.json', 'utf8'));
        const collection = await db.createCollection(col.name, metadata.options);
        let batch = [];
        let bytes = 0;
        const flush = async () => {
          if (batch.length) await collection.insertMany(batch, { bypassDocumentValidation: true });
          batch = []; bytes = 0;
        };
        for (const doc of readBson(base + '.bson')) {
          batch.push(doc); bytes += BSON.calculateObjectSize(doc);
          if (batch.length >= 250 || bytes >= 8 * 1024 * 1024) await flush();
        }
        await flush();
        for (const index of metadata.indexes.filter(i => i.name !== '_id_')) {
          const { key, v, ns, ...options } = index;
          await collection.createIndex(key, options);
        }
        if (await collection.countDocuments({}) !== col.documents) {
          throw Error('Conteggio dopo il ripristino non corrispondente');
        }
        const hash = crypto.createHash('sha256');
        for await (const bytes of collection.find({}, { raw: true }).sort({ _id: 1 })) {
          hash.update(bytes);
        }
        if (hash.digest('hex') !== col.sha256) throw Error('Contenuto BSON non corrispondente');
      }
    }
    // Technical credentials are newly generated for this installation. User
    // accounts/password hashes remain part of the explicitly requested data copy.
    const user = 'sinergia';
    const password = crypto.randomBytes(32).toString('base64url');
    const db = client.db('SinergiaEngine');
    await db.collection('KieServerConfig').updateMany({}, { $set: {
      url: 'http://127.0.0.1:18180/kie-server/services/rest/server', username: user, password,
    } });
    await db.collection('BusinessCentralServerConfig').updateMany({}, { $set: {
      url: 'http://127.0.0.1:8081/business-central', username: user, password,
    } });
    const configDir = path.resolve(__dirname, '../.state');
    fs.mkdirSync(configDir, { recursive: true, mode: 0o700 });
    fs.writeFileSync(path.join(configDir, 'kie-user.json'),
      JSON.stringify({ username: user, password }), { flag: 'wx', mode: 0o600 });
    console.log('Ripristino MongoDB completato; credenziali tecniche rigenerate');
  } finally { await client.close(); }
}
if (require.main === module) main().catch(() => {
  console.error('Operazione MongoDB non completata; nessuna cancellazione automatica.');
  process.exitCode = 1;
});
