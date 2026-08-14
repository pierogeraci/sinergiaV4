/**
 * init-zoongine.js — Inizializzazione MongoDB per ZoonEngine
 *
 * Crea il database ZoonEngine con tutte le collection necessarie e i loro indici.
 * Le migrazioni dati (AssociationConfig, KieServerConfig, ecc.) sono applicate
 * automaticamente da Mongock al primo avvio di zoon-engine.
 *
 * Questo script serve per:
 *   - Creare le collection in anticipo (con validatori/indici)
 *   - Verificare che il Replica Set sia attivo
 *   - Setup iniziale prima del primo avvio di zoon-engine
 *
 * Uso: node init-zoongine.js [--drop]
 *      --drop: elimina e ricrea le collection (DISTRUTTIVO)
 *
 * Richiede: npm install mongodb (o /tmp/mongonode/node_modules)
 */

const { MongoClient } = require('mongodb');

const URI = process.env.MONGODB_URI || 'mongodb://localhost:27017/?replicaSet=rs0&serverSelectionTimeoutMS=5000';
const DB_NAME = process.env.MONGODB_DB || 'ZoonEngine';
const DROP_MODE = process.argv.includes('--drop');

// Collection con i loro indici
// Fonte: @Document entities in zoon-engine/src/main/java/.../persistence/entity/
const COLLECTIONS = [
  {
    name: 'AssociationConfig',
    indexes: [
      { key: { tenantId: 1 }, name: 'idx_tenant' },
      { key: { tenantId: 1, type: 1 }, name: 'idx_tenant_type' },
    ]
  },
  {
    name: 'BusinessCentralServerConfig',
    indexes: [
      { key: { tenantId: 1 }, name: 'idx_tenant', unique: true },
    ]
  },
  {
    name: 'KieServerConfig',
    indexes: [
      { key: { tenantId: 1 }, name: 'idx_tenant', unique: true },
    ]
  },
  {
    name: 'RuleConfigurationDocument',
    indexes: [
      { key: { tenantId: 1 }, name: 'idx_tenant' },
      { key: { tenantId: 1, type: 1 }, name: 'idx_tenant_type' },
    ]
  },
  {
    // Collection dati entity (dinamiche per tenant — namespace per jcr_nom_ent)
    name: 'Action2EntityDocument',
    indexes: [
      { key: { tenantId: 1 }, name: 'idx_tenant' },
      { key: { itemId: 1 }, name: 'idx_itemId' },
    ]
  },
  {
    name: 'Action2JobDocument',
    indexes: [
      { key: { tenantId: 1 }, name: 'idx_tenant' },
      { key: { processInstanceId: 1 }, name: 'idx_processInstance' },
    ]
  },
  {
    name: 'Component2LayoutDocument',
    indexes: [
      { key: { tenantId: 1 }, name: 'idx_tenant' },
      { key: { collectionName: 1 }, name: 'idx_collectionName' },
    ]
  },
  {
    name: 'Component2PermissionDocument',
    indexes: [
      { key: { tenantId: 1 }, name: 'idx_tenant' },
      { key: { collectionName: 1, roleId: 1 }, name: 'idx_collection_role' },
    ]
  },
  {
    // GridFS per attachment/asset
    name: 'fs.files',
    indexes: [
      { key: { filename: 1 }, name: 'idx_filename' },
      { key: { uploadDate: 1 }, name: 'idx_uploadDate' },
    ]
  },
  {
    name: 'fs.chunks',
    indexes: [
      { key: { files_id: 1, n: 1 }, name: 'idx_files_n', unique: true },
    ]
  },
  // Mongock internal collections (create automaticamente, ma le pre-creiamo)
  {
    name: 'mongockChangeLog',
    indexes: [
      { key: { executionId: 1, author: 1, changeId: 1 }, name: 'idx_exec_author_change' },
    ]
  },
  {
    name: 'mongockLock',
    indexes: [
      { key: { key: 1 }, name: 'idx_key', unique: true },
    ]
  },
];

async function main() {
  console.log(`[mongo-init] Connessione a: ${URI}`);
  const client = new MongoClient(URI);

  try {
    await client.connect();
    console.log('[mongo-init] Connesso');

    // Verifica RS
    try {
      const status = await client.db('admin').command({ replSetGetStatus: 1 });
      console.log(`[mongo-init] RS: ${status.set} → stato ${status.myState} (1=PRIMARY)`);
      if (status.myState !== 1) {
        console.error('[mongo-init] ERRORE: nodo non PRIMARY — inizializzare prima il Replica Set');
        process.exit(1);
      }
    } catch (e) {
      console.error('[mongo-init] Replica Set non inizializzato:', e.message);
      process.exit(1);
    }

    const db = client.db(DB_NAME);
    console.log(`[mongo-init] Database: ${DB_NAME}`);

    // Lista collection esistenti
    const existing = new Set(
      (await db.listCollections().toArray()).map(c => c.name)
    );
    console.log(`[mongo-init] Collection esistenti: ${existing.size}`);

    for (const coll of COLLECTIONS) {
      if (existing.has(coll.name)) {
        if (DROP_MODE) {
          console.log(`  [DROP]   ${coll.name}`);
          await db.dropCollection(coll.name);
        } else {
          console.log(`  [SKIP]   ${coll.name} (già esistente)`);
          continue;
        }
      }

      // Crea collection
      await db.createCollection(coll.name);
      console.log(`  [CREATE] ${coll.name}`);

      // Crea indici
      if (coll.indexes && coll.indexes.length > 0) {
        const collection = db.collection(coll.name);
        for (const idx of coll.indexes) {
          const opts = { name: idx.name };
          if (idx.unique) opts.unique = true;
          await collection.createIndex(idx.key, opts);
          console.log(`    [IDX]  ${idx.name}`);
        }
      }
    }

    // Report finale
    const finalCollections = await db.listCollections().toArray();
    console.log(`\n[mongo-init] Completato: ${finalCollections.length} collection in ${DB_NAME}`);
    finalCollections.forEach(c => console.log(`  - ${c.name}`));

  } finally {
    await client.close();
  }
}

main().catch(err => {
  console.error('[mongo-init] Errore fatale:', err.message);
  process.exit(1);
});
