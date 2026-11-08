// Ripristina i dump EJSON creati da dump.js (drop + insert)
const { MongoClient } = require('mongodb');
const { EJSON } = require('bson');
const fs = require('fs'), path = require('path');
const IN = process.argv[2] || '/home/runner/workspace/sinergia-infra/backups/mongo';
(async () => {
  const c = await MongoClient.connect('mongodb://localhost:27017/?directConnection=true');
  for (const dbName of fs.readdirSync(IN)) {
    const dir = path.join(IN, dbName);
    if (!fs.statSync(dir).isDirectory()) continue;
    const db = c.db(dbName);
    for (const f of fs.readdirSync(dir).filter(f => f.endsWith('.ejson'))) {
      const coll = f.replace(/\.ejson$/, '');
      const docs = EJSON.parse(fs.readFileSync(path.join(dir, f), 'utf8'), { relaxed: false });
      await db.collection(coll).drop().catch(() => {});
      if (docs.length) await db.collection(coll).insertMany(docs);
      console.log(dbName + '.' + coll + ': ' + docs.length + ' docs ripristinati');
    }
  }
  await c.close();
})();
