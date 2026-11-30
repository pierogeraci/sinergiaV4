/* BSON-preserving migration helper. No credential or document values in output. */
'use strict';
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');
const crypto = require('crypto');
const {once} = require('events');
const {createRequire} = require('module');

function digest(value) {
  return crypto.createHash('sha256').update(value).digest('hex');
}
function sort(value) {
  if (Array.isArray(value)) return value.map(sort);
  if (value && typeof value === 'object')
    return Object.fromEntries(Object.keys(value).sort().map(k => [k, sort(value[k])]));
  return value;
}
class SafeError extends Error {}  // solo messaggi nostri: nomi di collection, mai valori o URI
function fail(message) { throw new SafeError(message); }

async function main() {
  const settings = JSON.parse(fs.readFileSync(0, 'utf8'));
  const loader = createRequire(path.resolve(settings.modules, 'package.json'));
  const {MongoClient, BSON} = loader('mongodb');
  const {EJSON} = BSON;
  const canonical = value => JSON.stringify(sort(EJSON.serialize(value, {relaxed: false})));
  const client = new MongoClient(settings.uri, {
    promoteValues: false, serverSelectionTimeoutMS: 15000,
    connectTimeoutMS: 15000, socketTimeoutMS: 120000
  });
  function documents(file) {
    const data = zlib.gunzipSync(fs.readFileSync(file));
    const result = [];
    for (let offset = 0; offset < data.length;) {
      const size = data.readInt32LE(offset);
      if (size < 5 || offset + size > data.length) fail('BSON non valido');
      result.push(BSON.deserialize(data.subarray(offset, offset + size), {promoteValues: false}));
      offset += size;
    }
    return result;
  }
  // Streaming: le collection con file binari (GridFS) non entrano in memoria se caricate intere.
  async function* docStream(file) {
    let buffer = Buffer.alloc(0);
    const input = fs.createReadStream(file).pipe(zlib.createGunzip({chunkSize: 1 << 20}));
    for await (const chunk of input) {
      buffer = buffer.length ? Buffer.concat([buffer, chunk]) : chunk;
      let offset = 0;
      while (buffer.length - offset >= 4) {
        const size = buffer.readInt32LE(offset);
        if (size < 5) fail('BSON non valido');
        if (offset + size > buffer.length) break;
        yield BSON.deserialize(buffer.subarray(offset, offset + size), {promoteValues: false});
        offset += size;
      }
      buffer = buffer.subarray(offset);
    }
    if (buffer.length) fail('BSON non valido');
  }
  async function signature(iterable) {
    // Un digest per documento: restano in memoria solo i digest, non i documenti.
    const digests = [];
    for await (const doc of iterable) digests.push(digest(canonical(doc)));
    return digest(digests.sort().join('\n'));
  }
  async function writeStream(directory, name, iterable) {
    const output = fs.createWriteStream(path.join(directory, name + '.bson.gz'));
    const gzip = zlib.createGzip();
    gzip.pipe(output);
    for await (const doc of iterable)
      if (!gzip.write(BSON.serialize(doc))) await once(gzip, 'drain');
    gzip.end();
    await once(output, 'finish');
  }
  function indexes(list) {
    // v/ns are server-generated; preserve compound key order explicitly.
    return list.map(({v, ns, ...index}) => ({
      ...sort(EJSON.serialize({...index, key: undefined}, {relaxed: false})),
      key: Object.entries(index.key).map(([key, value]) =>
        [key, EJSON.serialize(value, {relaxed: false})])
    })).sort((a, b) => a.name.localeCompare(b.name));
  }
  function metadata(directory, name) {
    const value = EJSON.parse(zlib.gunzipSync(fs.readFileSync(
      path.join(directory, name + '.metadata.json.gz'))).toString(), {relaxed: false});
    // Official mongodump omits options when empty; absence means {}, not undefined.
    return {...value, options: value.options || {}};
  }
  function writeDocs(directory, name, docs) {
    fs.writeFileSync(path.join(directory, name + '.bson.gz'),
      zlib.gzipSync(Buffer.concat(docs.map(doc => BSON.serialize(doc)))));
  }
  await client.connect();
  try {
    if (settings.action === 'check') {
      const build = await client.db('admin').command({buildInfo: 1});
      if (Number(build.version.split('.')[0]) !== (settings.expectedMajor || 8))
        fail('Versione MongoDB non supportata');
    } else if (settings.action === 'workflow-state') {
      const configs = await client.db('SinergiaEngine').collection('KieServerConfig')
        .find({tenantId: settings.tenant, type: 'KIE_SERVER'}).toArray();
      if (configs.length !== 1) fail('Configurazione KIE assente o ambigua');
      const entities = await client.db(settings.tenant).collection('SinergiaEntityModel')
        .find({latestVersion: {$ne: false}})
        .project({workflows: 1, _id: 0}).toArray();
      const requirements = new Map();
      for (const entity of entities)
        for (const workflow of entity.workflows || []) {
          if (!workflow.process) continue; // unconfigured draft, no deployment requirement
          const {container, jbpmId} = workflow.process;
          if (typeof container !== 'string' || !container ||
              typeof jbpmId !== 'string' || !jbpmId) fail('Workflow incompleto');
          requirements.set(JSON.stringify([container, jbpmId]), {container, process: jbpmId});
        }
      // Private pipe to Python only, NEVER rendered by the CLI.
      process.stdout.write(JSON.stringify({config: configs[0],
        requirements: [...requirements.values()]}));
    } else if (settings.action === 'export') {
      for (const name of settings.databases) {
        const directory = path.join(settings.directory, name);
        fs.mkdirSync(directory, {recursive: true, mode: 0o700});
        const database = client.db(name);
        const info = await database.listCollections({}, {nameOnly: false}).toArray();
        for (const entry of info) {
          if (entry.type !== 'collection' || entry.name.startsWith('system.'))
            fail('Collection speciale non supportata: ' + name + '.' + entry.name);
          // Il nome diventa un nome di file: vietati separatori di percorso, '$', controlli, '..'.
          if (!entry.name || /[\/\\$\u0000-\u001f]/.test(entry.name) || entry.name.includes('..'))
            fail('Nome collection non supportato: ' + name + '.' + entry.name);
          await writeStream(directory, entry.name, database.collection(entry.name).find({}));
          const meta = {options: entry.options, indexes: await database.collection(entry.name).indexes()};
          fs.writeFileSync(path.join(directory, entry.name + '.metadata.json.gz'),
            zlib.gzipSync(EJSON.stringify(meta, {relaxed: false})));
        }
      }
    } else if (settings.action === 'overlay') {
      const directory = path.join(settings.directory, 'SinergiaEngine');
      const target = client.db(settings.targetDatabase || 'SinergiaEngine');
      for (const name of ['KieServerConfig', 'BusinessCentralServerConfig']) {
        const sourceFile = path.join(directory, name + '.bson.gz');
        const source = documents(sourceFile);
        const destination = await target.collection(name).find({}).toArray();
        const identity = doc => String(doc.tenantId) + ':' + String(doc.type);
        const byIdentity = new Map(destination.map(doc => [identity(doc), doc]));
        if (byIdentity.size !== destination.length) fail('Configurazioni tecniche duplicate');
        if (new Set(source.map(identity)).size !== source.length)
          fail('Configurazioni tecniche sorgente duplicate');
        if (source.some(doc => !byIdentity.has(identity(doc))))
          fail('Configurazione tecnica destinazione assente per un tenant sorgente');
        if (name === 'KieServerConfig' && !source.length)
          fail('Configurazione KIE sorgente assente');
        for (const doc of source) {
          const live = byIdentity.get(identity(doc));
          for (const field of ['url', 'username', 'password']) {
            if (typeof live[field] !== 'string' || !live[field])
              fail('Configurazione tecnica destinazione incompleta');
          }
          const identityFields = {_id: doc._id, tenantId: doc.tenantId, type: doc.type};
          for (const field of Object.keys(doc)) delete doc[field];
          Object.assign(doc, live, identityFields);
        }
        if (name === 'BusinessCentralServerConfig') {
          const known = new Set(source.map(identity));
          for (const doc of destination)
            if (!known.has(identity(doc))) {
              if (String(doc.tenantId) !== settings.tenant)
                fail('Business Central di un tenant non trasferito');
              source.push(doc);
            }
        }
        writeDocs(directory, name, source);
        const info = await target.listCollections({name}).next();
        if (!info) fail('Collection tecnica destinazione assente');
        fs.writeFileSync(path.join(directory, name + '.metadata.json.gz'),
          zlib.gzipSync(EJSON.stringify({options: info.options || {},
            indexes: await target.collection(name).indexes()}, {relaxed: false})));
      }
    } else if (['restore', 'verify'].includes(settings.action)) {
      for (const [source, target] of Object.entries(settings.mapping)) {
        if (['admin', 'local', 'config'].includes(target)) fail('Database tecnico vietato');
        if (settings.action === 'restore' && !settings.allowLive &&
            ['master', 'SinergiaEngine'].includes(target)) fail('Ripristino live non autorizzato');
        const directory = path.join(settings.directory, source);
        const names = fs.readdirSync(directory).filter(n => n.endsWith('.bson.gz'))
          .map(n => n.slice(0, -8)).sort();
        const database = client.db(target);
        if (settings.action === 'restore') await database.dropDatabase();
        const actualNames = settings.action === 'verify'
          ? (await database.listCollections({}, {nameOnly: true}).toArray()).map(c => c.name).sort()
          : names;
        if (JSON.stringify(actualNames) !== JSON.stringify(names)) fail('Elenco collection diverso');
        for (const name of names) {
          const meta = metadata(directory, name);
          const file = path.join(directory, name + '.bson.gz');
          if (settings.action === 'restore') {
            await database.createCollection(name, meta.options);
            let batch = [];
            for await (const doc of docStream(file)) {
              batch.push(doc);
              if (batch.length >= 100) {
                await database.collection(name).insertMany(batch, {ordered: true});
                batch = [];
              }
            }
            if (batch.length) await database.collection(name).insertMany(batch, {ordered: true});
            for (const index of meta.indexes) {
              if (index.name === '_id_') continue;
              const {v, ns, key, ...options} = index;
              await database.collection(name).createIndex(key, options);
            }
          }
          const info = await database.listCollections({name}).next();
          if (await signature(database.collection(name).find({})) !== await signature(docStream(file)) ||
              canonical(info.options) !== canonical(meta.options) ||
              JSON.stringify(indexes(await database.collection(name).indexes())) !==
              JSON.stringify(indexes(meta.indexes)))
            fail('Verifica contenuti/indici/opzioni fallita: ' + source + '.' + name);
        }
      }
    } else if (settings.action === 'drop-stage') {
      for (const name of settings.databases) {
        if (!/^sinergia_mig_[a-f0-9]+_(master|engine)$/.test(name)) fail('Nome temporaneo non valido');
        await client.db(name).dropDatabase();
      }
    } else fail('Operazione sconosciuta');
  } finally { await client.close(); }
}
main().catch(error => {
  // Driver errors can contain passwords/URIs/document values: solo i nostri messaggi sono mostrati.
  if (error instanceof SafeError) process.stderr.write('MOTIVO: ' + error.message + '\n');
  else process.stderr.write('MOTIVO: errore del driver o di memoria (' +
    String((error && error.name) || 'Error').replace(/[^A-Za-z0-9_]/g, '') + '); dettagli omessi\n');
  process.exitCode = 1;
});