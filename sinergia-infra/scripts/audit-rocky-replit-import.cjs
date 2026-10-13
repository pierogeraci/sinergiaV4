/* Read-only integrity audit; reports counts, never users or credential values. */
'use strict';
const fs = require('fs');
const path = require('path');
const { MongoClient, BSON } = require('../node_modules/mongodb');
const settings = JSON.parse(fs.readFileSync(0, 'utf8'));
const stable = v => Array.isArray(v) ? v.map(stable) : v && typeof v === 'object'
  ? Object.fromEntries(Object.keys(v).sort().map(k => [k, stable(v[k])])) : v;
function id(v) {
  if (v == null) return '';
  if (v._bsontype === 'ObjectId') return v.toHexString();
  if (typeof v !== 'object') return String(v);
  if (['i0', 'i1', 'i2', 'i3'].every(k => k in v)) {
    const b = Buffer.alloc(16);
    for (let i = 0; i < 4; i++) b.writeUInt32BE(Number(v['i' + i]) >>> 0, i * 4);
    const h = b.toString('hex');
    return `${h.slice(0,8)}-${h.slice(8,12)}-${h.slice(12,16)}-${h.slice(16,20)}-${h.slice(20)}`;
  }
  return JSON.stringify(stable(BSON.EJSON.serialize(v, {relaxed: false})));
}
async function main() {
  const c = new MongoClient('mongodb://127.0.0.1:27029/?directConnection=true',
    {promoteValues: false});
  const report = {checks: {}, warnings: {}, failures: {}};
  const record = (name, n, hard = true) => {
    report.checks[name] = n;
    // Operator-approved known defect: tolerated only for this exact count.
    const known = (settings.acceptedFailures || {})[name] === n;
    if (n) (hard && !known ? report.failures : report.warnings)[name] = n;
  };
  try {
    await c.connect();
    const db = c.db(settings.database);
    const inventory = await db.listCollections().toArray();
    const all = {};
    for (const {name} of inventory) all[name] = await db.collection(name).find({}).toArray();
    const docs = name => all[name] || [];
    const ids = name => new Set(docs(name).map(d => id(d._id)));
    const users = docs('UserCollection'), profiles = docs('ProfileCollection');
    const userIds = ids('UserCollection'), profileIds = ids('ProfileCollection'), roleIds = ids('RoleCollection');
    record('profiles_without_user', profiles.filter(p => !userIds.has(id(p.userId))).length);
    record('profiles_without_role', profiles.filter(p => !roleIds.has(id(p.roleId))).length);
    record('embedded_profiles_missing', users.flatMap(u => u.profileList || [])
      .filter(p => !profileIds.has(id(p._id))).length);
    record('default_profiles_missing', users.filter(u => u.defaultProfile &&
      !profileIds.has(id(u.defaultProfile._id))).length);
    record('sql_users_missing_in_mongo', settings.sqlUsers.filter(u => u.jcr_uuid &&
      !users.some(m => id(m._id) === u.jcr_uuid || String(m.keycloakId) === u.jcr_uuid)).length);
    record('sql_profiles_missing_in_mongo', settings.sqlProfiles.filter(p => p.jcr_uuid &&
      !profileIds.has(p.jcr_uuid)).length);
    const userNames = users.map(u => u.username);
    record('duplicate_mongo_usernames', userNames.length - new Set(userNames).size);
    const entities = docs('SinergiaEntityModel'), entityIds = ids('SinergiaEntityModel');
    const items = Object.entries(all).filter(([n]) => n.endsWith('Instances')).flatMap(([n,ds]) =>
      ds.map(d => ({...d, collection: n})));
    const itemIds = new Set(items.map(d => id(d._id)));
    record('items_with_missing_entity_definition', items.filter(d => d.sinergiaEntityModelId &&
      !entityIds.has(id(d.sinergiaEntityModelId))).length, false);
    record('items_with_missing_parent', items.filter(d => d.sinergiaParentId &&
      !itemIds.has(id(d.sinergiaParentId))).length);
    record('items_with_missing_ancestors', items.filter(d => (d.sinergiaAncestors || [])
      .some(a => !itemIds.has(id(a)))).length);
    record('items_with_wrong_tenant', items.filter(d => d.tenantId && d.tenantId !== 'master').length);
    const byItem = new Map(items.map(d => [id(d._id), d]));
    let cycles = 0, ancestryMismatch = 0;
    for (const d of items) {
      let p = d, seen = new Set([id(d._id)]), ancestors = [];
      while (p.sinergiaParentId && byItem.has(id(p.sinergiaParentId))) {
        const parent = id(p.sinergiaParentId);
        if (seen.has(parent)) {cycles++; break;}
        seen.add(parent); ancestors.unshift(parent); p = byItem.get(parent);
      }
      if (JSON.stringify(ancestors) !== JSON.stringify((d.sinergiaAncestors || []).map(id))) ancestryMismatch++;
    }
    record('hierarchy_cycles', cycles); record('hierarchy_ancestry_mismatch', ancestryMismatch);
    const files = docs('fs.files'), chunks = docs('fs.chunks'), fileIds = ids('fs.files');
    record('orphan_gridfs_chunks', chunks.filter(ch => !fileIds.has(id(ch.files_id))).length);
    let badFiles = 0;
    for (const f of files) {
      const cs = chunks.filter(ch => id(ch.files_id) === id(f._id))
        .sort((a,b) => Number(a.n) - Number(b.n));
      const length = cs.reduce((n,ch) => n + (ch.data?.buffer?.length || 0), 0);
      if (length !== Number(f.length) ||
          cs.length !== Math.ceil(Number(f.length) / Number(f.chunkSize)) ||
          cs.some((ch,i) => Number(ch.n) !== i)) badFiles++;
    }
    record('incomplete_gridfs_files', badFiles);
    report.totals = {collections: inventory.length, users: users.length,
      profiles: profiles.length, entityDefinitions: entities.length,
      currentEntities: entities.filter(e => e.latestVersion === true).length,
      items: items.length, gridfsFiles: files.length, gridfsChunks: chunks.length};
    fs.writeFileSync(settings.output, JSON.stringify(report, null, 2) + '\n', {mode:0o600});
    console.log(JSON.stringify(report));
    if (Object.keys(report.failures).length) process.exitCode = 2;
  } finally {await c.close();}
}
main().catch(e => {console.error('Audit fallito: ' + e.name); process.exitCode = 1;});
