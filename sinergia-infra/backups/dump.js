// Esporta tutte le collezioni di tutti i DB non-system in EJSON
const { MongoClient } = require('mongodb');
const { EJSON } = require('bson');
const fs = require('fs'), path = require('path');
const OUT = process.argv[2] || '/home/runner/workspace/sinergia-infra/backups/mongo';
(async () => {
  const c = await MongoClient.connect('mongodb://localhost:27017/?directConnection=true');
  const dbs = (await c.db().admin().listDatabases()).databases
    .map(d => d.name).filter(n => !['admin','local','config'].includes(n));
  for (const dbName of dbs) {
    const db = c.db(dbName);
    const colls = await db.listCollections().toArray();
    for (const { name } of colls) {
      const docs = await db.collection(name).find({}).toArray();
      const dir = path.join(OUT, dbName);
      fs.mkdirSync(dir, { recursive: true });
      fs.writeFileSync(path.join(dir, name + '.ejson'), EJSON.stringify(docs, { relaxed: false }));
      console.log(dbName + '.' + name + ': ' + docs.length + ' docs');
    }
  }
  await c.close();
})();
