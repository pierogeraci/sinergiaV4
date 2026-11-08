'use strict';
const { MongoClient } = require('mongodb');
const CONTAINER = 'sinergia-workflows_1.0.0';
const PROCESS = 'sinergia.ApprovalProcess';
const RELEASE = { 'group-id': 'it.csa.sinergia', 'artifact-id': 'sinergia-workflows', version: '1.0.0' };
async function provision({ url, user, password, mongoUri, tenant, businessCentralUrl, verifyStart = false }) {
  if (!url || !user || !password || !mongoUri || !/^[a-zA-Z][\w-]*$/.test(tenant || '') ||
      /^(SinergiaEngine|SinergiaEngine|admin|local|config)$/i.test(tenant)) throw Error('Explicit KIE connection, Mongo connection and real tenant required');
  const client = new MongoClient(mongoUri);
  async function api(route, method = 'GET', body) {
    const res = await fetch(url.replace(/\/$/, '') + route, {
      method, headers: { Authorization: 'Basic ' + Buffer.from(user + ':' + password).toString('base64'),
        Accept: 'application/json', 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body), signal: AbortSignal.timeout(60000)
    });
    if (!res.ok) {
      const error = Error(`KIE ${method} failed: HTTP ${res.status}`);
      error.httpStatus = res.status;
      throw error;
    }
    const value = await res.json();
    if (value.type && value.type !== 'SUCCESS') throw Error('KIE reported a failed operation');
    return value;
  }
  try {
    await client.connect();
    const db = client.db('SinergiaEngine');
    const names = (await db.listCollections().toArray()).map(c => c.name);
    if (!names.includes('KieServerConfig') || !names.includes('BusinessCentralServerConfig')) {
      throw Error('Run the new MongoDB initializer first');
    }
    // Existing tenant records must never be silently overwritten.
    if (await db.collection('KieServerConfig').findOne({ tenantId: tenant })) {
      throw Error('Tenant KIE configuration already exists; explicit updates required');
    }
    if (businessCentralUrl && await db.collection('BusinessCentralServerConfig').findOne({ tenantId: tenant })) {
      throw Error('Tenant Business Central configuration already exists; explicit updates required');
    }
    for (let attempt = 0; ; attempt++) {
      try { await api(''); break; }
      catch (error) {
        if (attempt >= 23 || !(error instanceof TypeError || [404, 503].includes(error.httpStatus))) throw error;
        await new Promise(resolve => setTimeout(resolve, 2500));
      }
    }
    // KIE 7 can return HTTP 200 / FAILURE for a missing individual container.
    // Use the successful catalog response to decide absence, never swallow FAILURE.
    const containers = (await api('/containers')).result?.['kie-containers']?.['kie-container'];
    if (!Array.isArray(containers)) throw Error('Invalid KIE container catalog');
    if (!containers.some(c => c['container-id'] === CONTAINER)) {
      await api('/containers/' + CONTAINER, 'PUT', { 'container-id': CONTAINER, 'release-id': RELEASE });
    }
    const container = (await api('/containers/' + CONTAINER)).result['kie-container'];
    if (container.status !== 'STARTED' ||
        Object.entries(RELEASE).some(([k, v]) => container['release-id'][k] !== v) ||
        (container.messages || []).some(m => m.severity === 'ERROR')) {
      throw Error('Container is not STARTED with the expected Maven release');
    }
    const definition = await api(`/containers/${CONTAINER}/processes/definitions/${PROCESS}`);
    if (definition['process-id'] !== PROCESS) throw Error('Wrong or missing process definition');
    let instanceId;
    if (verifyStart) {
      instanceId = await api(`/containers/${CONTAINER}/processes/${PROCESS}/instances`, 'POST', {});
      if (!Number.isSafeInteger(instanceId) || instanceId <= 0) throw Error('Missing process instance ID');
      const instance = await api(`/containers/${CONTAINER}/processes/instances/${instanceId}`);
      if (instance['process-id'] !== PROCESS || instance['container-id'] !== CONTAINER ||
          instance['process-instance-id'] !== instanceId || ![1, 2].includes(instance['process-instance-state'])) {
        throw Error('Started instance does not match the requested process/container');
      }
    }
    const config = { tenantId: tenant, type: 'KIE_SERVER', url, username: user, password,
      _class: 'it.csa.sinergia.engine.infrastructure.persistence.entity.JbpmServerConfigDocument' };
    const session = client.startSession();
    try {
      await session.withTransaction(async () => {
        await db.collection('KieServerConfig').insertOne({ ...config }, { session });
        if (businessCentralUrl) {
          await db.collection('BusinessCentralServerConfig').insertOne({
            ...config, type: 'BUSINESS_CENTRAL', url: businessCentralUrl
          }, { session });
        }
      });
    } finally { await session.endSession(); }
    return { container: CONTAINER, process: PROCESS, instanceId, tenant, status: container.status };
  } finally { await client.close(); }
}
module.exports = { provision, CONTAINER, PROCESS, RELEASE };
if (require.main === module) provision({
  url: process.env.KIE_URL, user: process.env.KIE_SERVER_USER, password: process.env.KIE_SERVER_PASSWORD,
  mongoUri: process.env.MONGODB_URI, tenant: process.env.KIE_TENANT_ID,
  businessCentralUrl: process.env.BUSINESS_CENTRAL_URL,
  verifyStart: process.argv.includes('--verify-start')
}).then(r => console.log(JSON.stringify(r))).catch(e => {
  // Do not leak credentials or Mongo connection strings from driver errors.
  console.error(e.name?.startsWith('Mongo') ? 'MongoDB provisioning failed' : e.message);
  process.exitCode = 1;
});