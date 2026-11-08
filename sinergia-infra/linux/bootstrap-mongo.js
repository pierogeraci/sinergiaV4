'use strict';
const { MongoClient } = require('mongodb');
const fs = require('node:fs');
const config = JSON.parse(fs.readFileSync(0, 'utf8'));
async function main() {
  const client = new MongoClient(`mongodb://127.0.0.1:${config.ports.mongo}/?directConnection=true`);
  try {
    await client.connect();
    const admin = client.db('admin');
    await admin.command({ replSetInitiate: { _id: 'sinergia', members: [
      { _id: 0, host: `127.0.0.1:${config.ports.mongo}` }
    ] } });
    let primary = false;
    for (let i = 0; i < 90; i++) {
      if ((await admin.command({ hello: 1 })).isWritablePrimary) { primary = true; break; }
      await new Promise(r => setTimeout(r, 1000));
    }
    if (!primary) throw Error('Replica set not writable');
    await admin.command({ createUser: 'installer', pwd: config.mongo_admin_password,
      roles: [{ role: 'root', db: 'admin' }] });
  } finally { await client.close(); }
  const authenticated = new MongoClient(config.mongo_admin_uri);
  try {
    await authenticated.connect();
    await authenticated.db('admin').command({ createUser: 'sinergia', pwd: config.mongo_password,
      roles: [
        { role: 'readWrite', db: config.tenant }, { role: 'dbAdmin', db: config.tenant },
        { role: 'readWrite', db: 'SinergiaEngine' }, { role: 'dbAdmin', db: 'SinergiaEngine' }
      ] });
  } finally { await authenticated.close(); }
}
main().catch(() => { console.error('MongoDB bootstrap failed; preserve the partial instance and inspect it.'); process.exitCode = 1; });