// Ripristina il dump EJSON creato da mongo-dump.js.
// Uso: node zoon-infra/db-dumps/mongo-restore.js   (richiede npm i mongodb)
// Sovrascrive (drop) le collection esistenti con lo stesso nome.
const { MongoClient } = require("mongodb");
const { EJSON } = require("bson");
const fs = require("fs");
const path = require("path");

const URI = "mongodb://localhost:27017/?directConnection=true";
const IN = path.join(__dirname, "mongo");

(async () => {
  const client = await MongoClient.connect(URI);
  for (const dbName of fs.readdirSync(IN)) {
    const dbDir = path.join(IN, dbName);
    if (!fs.statSync(dbDir).isDirectory()) continue;
    const db = client.db(dbName);
    for (const file of fs.readdirSync(dbDir)) {
      if (!file.endsWith(".json")) continue;
      const collName = file.replace(/\.json$/, "");
      const docs = EJSON.parse(fs.readFileSync(path.join(dbDir, file), "utf8"), { relaxed: false });
      await db.collection(collName).drop().catch(() => {});
      if (docs.length > 0) await db.collection(collName).insertMany(docs);
      console.log(`${dbName}.${collName}: ripristinati ${docs.length} documenti`);
    }
  }
  await client.close();
})().catch((e) => { console.error(e); process.exit(1); });
