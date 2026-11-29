#!/usr/bin/env node
'use strict';
// New installation only. No URI fallback, restore, drop, or existing DB updates.
const fs = require('node:fs');
const path = require('node:path');
const { MongoClient } = require('mongodb');
const TECHNICAL = 'SinergiaEngine';
const technicalCollections = ['AssociationConfig', 'BusinessCentralServerConfig',
  'KieServerConfig', 'RuleConfigurationDocument'];
const tenantCollections = ['SinergiaEntityModel', 'SinergiaEntityHierarchy',
  'SinergiaApplicationRoleModel', 'SinergiaApplicationRoleHierarchy',
  'GroupCollection', 'RoleCollection', 'UserCollection', 'ProfileCollection',
  'TaskSummaryDocument', 'Events', 'RuleModel', 'Action2Job', 'Permission2Entity',
  'Action2Entity', 'Content2Entity', 'Layout2Entity', 'Component2Layout',
  'Property2Structured', 'Job2Entity', 'Property2Entity', 'Job2Policy',
  'Workflow2Entity', 'Component2Permission', 'Permission2Job', 'Policy2Workflow',
  'Job2ApplicationRole', 'Policy2Entity', 'sinergiaNoteInstances',
  'sinergiaAttachmentInstances', 'fs.files', 'fs.chunks'];

function validate(tenant, definitions) {
  if (!/^[a-zA-Z][a-zA-Z0-9_-]{0,62}$/.test(tenant || '') ||
      /^(admin|local|config|ZoonEngine|SinergiaEngine)$/i.test(tenant) ||
      /zoon|hndigee/i.test(tenant)) throw Error('Invalid or reserved tenant database');
  if (!Array.isArray(definitions)) throw Error('Definitions must be a fresh JSON array');
  const names = new Set();
  const strings = new Set(['entityName', 'labelSingleIT', 'labelSingleEN',
    'labelMultiIT', 'labelMultiEN', 'icon', 'color', 'status']);
  const booleans = new Set(['custom', 'searchable', 'creatable', 'sinergiaEntity',
    'sinergiaDoc', 'sinergiaNote', 'sinergiaAttachment', 'sinergiaTag',
    'sinergiaFolder', 'systemEntity']);
  for (const d of definitions) {
    if (!d || typeof d !== 'object' || Array.isArray(d) ||
        !/^[a-zA-Z][a-zA-Z0-9_]{0,80}$/.test(d.entityName || '') ||
        names.has(d.entityName)) throw Error('Invalid or duplicate entityName');
    if (/"(?:_id|_class|tenantId|creationDate|modificationDate)"\s*:/.test(JSON.stringify(d)) ||
        /zoon|hndigee|\$oid|\$date/i.test(JSON.stringify(d))) {
      throw Error('Exports, persisted metadata and old identifiers are forbidden');
    }
    if (d.status && d.status !== 'DRAFT') throw Error('Seed entities must be DRAFT');
    for (const [key, value] of Object.entries(d)) {
      if (!(strings.has(key) && typeof value === 'string') &&
          !(booleans.has(key) && typeof value === 'boolean')) {
        throw Error('Only typed draft labels and flags are supported; configure components through Admin');
      }
    }
    names.add(d.entityName);
  }
}

async function initialize(client, tenant, definitions = []) {
  validate(tenant, definitions);
  const hello = await client.db('admin').command({ hello: 1 });
  if (!hello.setName || !hello.isWritablePrimary) throw Error('A writable replica set is required');
  // Check BOTH databases before creating anything; never silently reuse one.
  for (const name of [TECHNICAL, tenant]) {
    if ((await client.db(name).listCollections({}, { nameOnly: true }).toArray()).length) {
      throw Error(`Database ${name} is not empty; no migration or reset is supported`);
    }
  }
  const technical = client.db(TECHNICAL), data = client.db(tenant);
  for (const name of technicalCollections) await technical.createCollection(name);
  for (const name of ['BusinessCentralServerConfig', 'KieServerConfig']) {
    await technical.collection(name).createIndex({ tenantId: 1 }, { unique: true });
  }
  // AssociationConfig and RuleConfigurationDocument are global, not tenant data.
  await technical.collection('AssociationConfig').createIndex({ type: 1 });
  await technical.collection('RuleConfigurationDocument').createIndex({ ruleType: 1 });
  const collections = new Set([...tenantCollections, ...definitions.map(d => d.entityName + 'Instances')]);
  for (const name of collections) await data.createCollection(name);
  for (const name of collections) {
    if (name.endsWith('Instances')) {
      await data.collection(name).createIndex({ sinergiaParentId: 1 });
      await data.collection(name).createIndex({ sinergiaAncestors: 1 });
    }
  }
  await data.collection('fs.files').createIndex({ filename: 1, uploadDate: 1 });
  await data.collection('fs.chunks').createIndex({ files_id: 1, n: 1 }, { unique: true });
  await data.collection('SinergiaEntityModel').createIndex({ entityName: 1, latestVersion: 1 });
  await data.collection('SinergiaEntityModel').createIndex({ latestVersion: 1, endDate: 1 }, { name: 'latestVersion_endDate_idx' });
  await data.collection('Events').createIndex({ type: 1 });
  for (const definition of definitions) {
    await data.collection('SinergiaEntityModel').insertOne({
      properties: [], structuredProperties: [], jobs: [], contents: [], permissions: [],
      actions: [], tasks: [], policies: [], workflows: [], layouts: [],
      searchable: false, creatable: false, sinergiaEntity: true,
      sinergiaDoc: false, sinergiaNote: false, sinergiaAttachment: false,
      sinergiaTag: false, sinergiaFolder: false, systemEntity: false,
      labelSingleIT: definition.entityName, labelMultiIT: definition.entityName,
      labelSingleEN: definition.entityName, labelMultiEN: definition.entityName,
      ...definition, tenantId: tenant, version: 1, latestVersion: true,
      status: 'DRAFT', showInClientCatalog: false,
      _class: 'it.csa.sinergia.engine.infrastructure.persistence.entity.SinergiaEntityDocument'
    });
  }
  return { technicalDatabase: TECHNICAL, tenantDatabase: tenant, entityCount: definitions.length };
}

async function main() {
  const [tenant, definitionFile, ...extra] = process.argv.slice(2);
  if (!process.env.MONGODB_URI || !tenant || extra.length ||
      process.argv.some(a => a.startsWith('--'))) {
    throw Error('Usage: MONGODB_URI=<explicit new instance> node init-sinergia-engine.js TENANT [fresh-definitions.json]');
  }
  const definitions = definitionFile ? JSON.parse(fs.readFileSync(path.resolve(definitionFile), 'utf8')) : [];
  validate(tenant, definitions);
  const client = new MongoClient(process.env.MONGODB_URI, { serverSelectionTimeoutMS: 5000 });
  try {
    await client.connect();
    console.log(JSON.stringify(await initialize(client, tenant, definitions)));
  } finally { await client.close(); }
}
module.exports = { initialize, validate, technicalCollections, tenantCollections };
if (require.main === module) main().catch(() => {
  // Connection errors may contain credentials: do not print driver messages or URI.
  console.error('MongoDB initialization failed. Check explicit URI, replica-set readiness, empty databases and fresh definitions. No automatic cleanup is performed.');
  process.exitCode = 1;
});