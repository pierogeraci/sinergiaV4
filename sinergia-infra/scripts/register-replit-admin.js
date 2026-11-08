'use strict';

// Explicit, one-time registration of the existing fresh-runtime login identity.
// No password writes, historical restores, startup hook or second SQL account.
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');
const { randomUUID } = require('node:crypto');
const { MongoClient, ObjectId } = require('mongodb');

async function main() {
  const root = path.resolve(__dirname, '..', '..');
  const runtime = path.join(root, 'sinergia-infra/local/replit-runtime');
  for (const marker of ['INITIALIZATION_APPROVED', 'postgresql/PG_VERSION', 'mongodb/WiredTiger']) {
    if (!fs.existsSync(path.join(runtime, marker))) throw Error('Approved Replit runtime required');
  }
  const ids = execFileSync('psql', [
    '-X', '-h', '127.0.0.1', '-p', '55433', '-U', 'postgres',
    '-d', 'sinergia_acceptance', '-At', '-v', 'ON_ERROR_STOP=1', '-c',
    "SELECT jcr_uuid FROM sinergia_user_manager.ana_utn_tab WHERE usd_utn='admin'"
  ], { encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] }).trim().split('\n');
  if (ids.length !== 1 || !/^[0-9a-f-]{36}$/i.test(ids[0])) {
    throw Error('Exactly one existing SQL admin identity required');
  }
  const keycloakId = ids[0];
  const tenantId = 'master';
  const client = new MongoClient('mongodb://127.0.0.1:27029/?directConnection=true');
  try {
    await client.connect();
    const session = client.startSession();
    try {
      await session.withTransaction(async () => {
        const db = client.db(tenantId);
        const users = db.collection('UserCollection');
        const matches = await users.find({ $or: [{ username: 'admin' }, { keycloakId }] }, { session }).toArray();
        if (matches.length) {
          if (matches.length !== 1 || matches[0].username !== 'admin' || matches[0].keycloakId !== keycloakId) {
            throw Error('Conflicting admin identities: registration stopped without changes');
          }
          if (!matches[0].profileList?.length || !matches[0].defaultProfile) {
            throw Error('Existing admin has incomplete profiles: registration stopped without changes');
          }
          console.log('Existing admin identity already registered; no changes');
          return;
        }
        // This helper is only for the empty, explicitly approved installation.
        for (const collection of ['UserCollection', 'GroupCollection', 'RoleCollection',
          'ProfileCollection', 'SinergiaApplicationRoleModel']) {
          if (await db.collection(collection).countDocuments({}, { session })) {
            throw Error('Application identity catalog is not empty: registration stopped without changes');
          }
        }
        const audit = { tenantId, creationUser: 'admin', creationDate: new Date() };
        const userId = new ObjectId();
        const profileId = new ObjectId();
        const roleId = new ObjectId();
        const groupId = new ObjectId();
        const applicationRoleId = new ObjectId();
        const role = {
          ...audit, _id: roleId, keycloakId: randomUUID(),
          name: 'ADMIN', label: 'Amministratore', enabled: true, searchable: true,
          associatedGroupId: groupId.toHexString(), associatedGroupName: 'ADMINISTRATORS',
          applicationRoleKey: applicationRoleId.toHexString(), applicationRoleName: 'ADMIN',
          users: []
        };
        const profile = {
          ...audit, _id: profileId, userId, roleId, roleName: 'ADMIN',
          name: 'ADMIN', label: 'Amministratore', userFullName: 'Amministratore',
          email: 'admin@localhost', enabled: true, searchable: true
        };
        await db.collection('SinergiaApplicationRoleModel').insertOne({
          ...audit, _id: applicationRoleId, parentId: null, roleName: 'ADMIN',
          description: 'Amministratore iniziale', sinergiaJobs: [], version: 1, latestVersion: true
        }, { session });
        await db.collection('GroupCollection').insertOne({
          ...audit, _id: groupId, keycloakId: randomUUID(), groupName: 'ADMINISTRATORS',
          label: 'Amministrazione', enabled: true, searchable: true,
          containerGroup: null, parentId: null, childrenGroups: [],
          childrenRoles: [role], flatChildrenIds: []
        }, { session });
        await db.collection('RoleCollection').insertOne(role, { session });
        await db.collection('ProfileCollection').insertOne(profile, { session });
        await users.insertOne({
          ...audit, _id: userId, keycloakId, username: 'admin',
          firstName: 'Amministratore', lastName: '', email: 'admin@localhost',
          enabled: true, searchable: true, roleList: [roleId],
          profileList: [profile], defaultProfile: profile
        }, { session });
      });
    } finally {
      await session.endSession();
    }
    console.log('Admin registration verified; SQL login identity and password unchanged');
  } finally {
    await client.close();
  }
}

main().catch(() => {
  console.error('Admin registration failed; confidential details suppressed; inspect before retrying');
  process.exitCode = 1;
});