// Dump di tutte le collection MongoDB in JSON EJSON (canonical) per il ripristino post-reset.
// Uso: node zoon-infra/db-dumps/mongo-dump.js   (richiede npm i mongodb, es. in /tmp/mongonode)
const { MongoClient } = require("mongodb");
const { EJSON } = require("bson");
const fs = require("fs");
const path = require("path");

const URI = "mongodb://localhost:27017/?directConnection=true";
const OUT = path.join(__dirname, "mongo");

(async () => {
  const client = await MongoClient.connect(URI);
  const admin = client.db().admin();
  const { databases } = await admin.listDatabases();
  for (const { name: dbName } of databases) {
    if (["admin", "local", "config"].includes(dbName)) continue;
    const db = client.db(dbName);
    const collections = await db.listCollections().toArray();
    for (const { name: collName } of collections) {
      if (collName.startsWith("system.")) continue;
      const docs = await db.collection(collName).find({}).toArray();
      const dir = path.join(OUT, dbName);
      fs.mkdirSync(dir, { recursive: true });
      fs.writeFileSync(
        path.join(dir, `${collName}.json`),
        EJSON.stringify(docs, { relaxed: false })
      );
      console.log(`${dbName}.${collName}: ${docs.length} documenti`);
    }
  }
  await client.close();
})().catch((e) => { console.error(e); process.exit(1); });
