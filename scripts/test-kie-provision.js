'use strict';
const assert = require('node:assert/strict');
const http = require('node:http');
const { MongoClient } = require('../sinergia-infra/node_modules/mongodb');
const { provision, CONTAINER, PROCESS } = require('../sinergia-infra/scripts/provision-sinergia-kie');
async function main() {
  const mongoUri = 'mongodb://127.0.0.1:27028/?directConnection=true';
  const client = new MongoClient(mongoUri);
  let server;
  try {
    await client.connect();
    assert.equal((await client.db('admin').command({ hello: 1 })).setName, 'rsSinergiaStep8');
    const configs = client.db('SinergiaEngine').collection('KieServerConfig');
    const master = await configs.findOne({ tenantId: 'master' });
    assert(master);
    const options = { mongoUri, tenant: 'verificationStep8', url: master.url,
      user: master.username, password: master.password, verifyStart: true };
    const result = await provision(options);
    assert.equal(result.container, CONTAINER);
    assert.equal(result.process, PROCESS);
    assert.equal(result.status, 'STARTED');
    assert(result.instanceId > 0);
    assert.equal((await configs.findOne({ tenantId: options.tenant })).type, 'KIE_SERVER');
    await assert.rejects(() => provision(options), /already exists/);
    assert.equal(await configs.countDocuments({ tenantId: options.tenant }), 1);
    // An HTTP 200 with a KIE failure body must not write any configuration.
    server = http.createServer((req, res) => {
      res.setHeader('Content-Type', 'application/json');
      res.end(JSON.stringify({ type: 'FAILURE', msg: 'deliberate test failure' }));
    });
    await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
    await assert.rejects(() => provision({ ...options, tenant: 'rejectedStep8',
      url: `http://127.0.0.1:${server.address().port}` }), /failed operation/);
    assert.equal(await configs.countDocuments({ tenantId: 'rejectedStep8' }), 0);
    assert.equal(await configs.countDocuments({ tenantId: 'SinergiaEngine' }), 0);
    assert.deepEqual(await configs.findOne({ tenantId: 'master' }), master);
    console.log(JSON.stringify({ passed: true, instanceId: result.instanceId,
      checks: ['live process', 'transactional config', 'repeat refusal', 'HTTP-200 failure rejection', 'tenant isolation'] }));
  } finally {
    if (server) await new Promise(resolve => server.close(resolve));
    await client.close();
  }
}
main().catch(() => { console.error('KIE provisioning regression failed'); process.exitCode = 1; });