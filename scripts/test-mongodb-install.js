'use strict';
const assert = require('node:assert/strict');
const { MongoClient } = require('mongodb');
const { initialize, validate, technicalCollections, tenantCollections } =
  require('../sinergia-infra/db/mongodb/init-sinergia-engine');
async function main() {
  // This test deliberately targets ONLY the isolated step-7 replica set.
  const client = new MongoClient('mongodb://127.0.0.1:27028/?directConnection=true');
  try {
    await client.connect();
    assert.equal((await client.db('admin').command({ hello: 1 })).setName, 'rsSinergiaStep7');
    assert.throws(() => validate('SinergiaEngine', []));
    assert.throws(() => validate('master', [{ entityName: 'zoonDoc' }]));
    assert.throws(() => validate('master', [{ entityName: 'doc', _id: 'old-export' }]));
    assert.throws(() => validate('master', [{ entityName: 'doc', properties: [{ _id: 'old-field' }] }]));
    assert.throws(() => validate('master', [{ entityName: 'doc' }, { entityName: 'doc' }]));
    await initialize(client, 'master', [
      { entityName: 'documento', labelSingleIT: 'Documento', sinergiaDoc: true },
      { entityName: 'cartella', labelSingleIT: 'Cartella', sinergiaFolder: true }
    ]);
    const technical = client.db('SinergiaEngine'), tenant = client.db('master');
    const list = async db => (await db.listCollections().toArray()).map(c => c.name).sort();
    assert.deepEqual(await list(technical), [...technicalCollections].sort());
    assert.deepEqual(await list(tenant), [...tenantCollections, 'documentoInstances', 'cartellaInstances'].sort());
    const doc = await tenant.collection('SinergiaEntityModel').findOne({ entityName: 'documento' });
    assert.equal(doc.tenantId, 'master');
    assert.equal(doc.status, 'DRAFT');
    assert.equal(doc.sinergiaDoc, true);
    assert.match(doc._class, /^it\.csa\.sinergia\.engine\./);
    for (const name of ['documentoInstances', 'cartellaInstances', 'sinergiaNoteInstances', 'sinergiaAttachmentInstances']) {
      const keys = (await tenant.collection(name).indexes()).map(i => JSON.stringify(i.key));
      assert(keys.includes('{"sinergiaParentId":1}'));
      assert(keys.includes('{"sinergiaAncestors":1}'));
    }
    assert((await tenant.collection('fs.chunks').indexes()).some(i => i.unique && i.key.files_id && i.key.n));
    await assert.rejects(() => initialize(client, 'master', []), /not empty/);
    assert.equal(await tenant.collection('SinergiaEntityModel').countDocuments(), 2);
    await assert.rejects(() => initialize(client, 'secondTenant', []), /not empty/);
    assert.deepEqual(await list(client.db('secondTenant')), []);
    console.log('PASS: database separation, fresh definitions, indexes, GridFS, export rejection, repeat refusal and untouched second tenant');
  } finally { await client.close(); }
}
main().catch(e => { console.error(e); process.exitCode = 1; });