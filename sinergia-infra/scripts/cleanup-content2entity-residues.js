/**
 * cleanup-content2entity-residues.js
 *
 * Bonifica una tantum dei residui lasciati dal bug del task #100
 * (salvataggio permessi su entità usate come content/asset embedded).
 *
 * Cosa ripulisce:
 *   1. Content2Entity  — relazioni contenuto→entità che puntano a versioni non più
 *                        correnti del contenitore (childrenIds) o a una versione
 *                        superata dell'entità contenuta (referenceId).
 *                        Le relazioni che restano senza alcun contenitore vivo
 *                        vengono eliminate.
 *   2. Component2Permission — permessi mai completati (id non presente in nessuna
 *                        entità corrente) rimasti agganciati ai componenti.
 *   3. Permission2Entity — relazioni permesso→entità orfane dei tentativi falliti
 *                        (permissionId non presente in nessuna entità corrente) e
 *                        childrenIds che puntano a versioni non correnti.
 *
 * Esecuzione (dry-run, non modifica nulla):
 *   node sinergia-infra/scripts/cleanup-content2entity-residues.js
 * Esecuzione reale:
 *   node sinergia-infra/scripts/cleanup-content2entity-residues.js --apply
 *
 * Lo script è idempotente: rieseguirlo su un DB già pulito non produce modifiche.
 * Il driver mongodb viene preso da /tmp/mongonode (installato da
 * sinergia-infra/infrastructure/infrastructure-start.sh).
 */

const path = require('path');

let MongoClient;
try {
  ({ MongoClient } = require('mongodb'));
} catch (e) {
  ({ MongoClient } = require(path.join('/tmp/mongonode/node_modules/mongodb')));
}

const URI = process.env.MONGO_URI || 'mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=5000';
const DB_NAME = process.env.MONGO_DB || 'master';
const APPLY = process.argv.includes('--apply');

const s = (id) => (id ? id.toString() : null);

async function main() {
  const client = new MongoClient(URI);
  await client.connect();
  const db = client.db(DB_NAME);

  console.log('=== CLEANUP RESIDUI CONTENT2ENTITY / PERMESSI ===');
  console.log(`DB: ${DB_NAME} — modalità: ${APPLY ? 'APPLY (scrive)' : 'DRY-RUN (nessuna modifica)'}`);
  console.log('');

  const entities = await db.collection('SinergiaEntityModel').find({}).toArray();
  const entityById = new Map(entities.map((e) => [s(e._id), e]));

  const isCurrent = (e) => !!e && !e.endDate && e.latestVersion === true;
  const currentEntityIds = new Set(entities.filter(isCurrent).map((e) => s(e._id)));

  const currentIdByName = new Map();
  entities.filter(isCurrent).forEach((e) => currentIdByName.set(e.entityName, s(e._id)));

  const currentPermissionIds = new Set();
  entities.filter(isCurrent).forEach((e) => (e.permissions || []).forEach((p) => p && p._id && currentPermissionIds.add(s(p._id))));

  console.log(`Entità totali: ${entities.length} — correnti: ${currentEntityIds.size} — permessi nelle entità correnti: ${currentPermissionIds.size}`);
  console.log('');

  // ------------------------------------------------------------------ 1. Content2Entity
  const relations = await db.collection('Content2Entity').find({}).toArray();
  let relDeleted = 0;
  let relChildrenPruned = 0;
  let relReferenceRepointed = 0;

  console.log(`--- Content2Entity (${relations.length} relazioni) ---`);
  for (const rel of relations) {
    const children = (rel.childrenIds || []).map(s);
    const keptChildren = children.filter((id) => currentEntityIds.has(id));
    const droppedChildren = children.filter((id) => !currentEntityIds.has(id));

    const refId = s(rel.referenceId);
    const refEntity = entityById.get(refId);
    let newRefId = refId;
    if (refId && !currentEntityIds.has(refId) && refEntity && currentIdByName.has(refEntity.entityName)) {
      newRefId = currentIdByName.get(refEntity.entityName);
    }

    if (keptChildren.length === 0) {
      const refName = refEntity ? refEntity.entityName : '?';
      console.log(`  [DELETE] relazione ${s(rel._id)} (content ${s(rel.contentId)} → ${refName}): nessun contenitore corrente, children obsoleti ${droppedChildren.length}`);
      if (APPLY) await db.collection('Content2Entity').deleteOne({ _id: rel._id });
      relDeleted++;
      continue;
    }

    if (droppedChildren.length > 0) {
      console.log(`  [PRUNE ] relazione ${s(rel._id)}: rimossi ${droppedChildren.length} contenitori non correnti`);
      if (APPLY) {
        await db.collection('Content2Entity').updateOne(
          { _id: rel._id },
          { $set: { childrenIds: (rel.childrenIds || []).filter((id) => currentEntityIds.has(s(id))) } }
        );
      }
      relChildrenPruned++;
    }

    if (newRefId !== refId) {
      console.log(`  [REPOINT] relazione ${s(rel._id)}: referenceId ${refId} → ${newRefId} (${refEntity.entityName})`);
      if (APPLY) {
        const target = entities.find((e) => s(e._id) === newRefId);
        await db.collection('Content2Entity').updateOne({ _id: rel._id }, { $set: { referenceId: target._id } });
      }
      relReferenceRepointed++;
    }
  }
  console.log(`  Totale: eliminate ${relDeleted}, ripulite ${relChildrenPruned}, ri-puntate ${relReferenceRepointed}`);
  console.log('');

  // ------------------------------------------------- 2. Component2Permission (permessi mai completati)
  const comp2perm = await db.collection('Component2Permission').find({}).toArray();
  let compPruned = 0;
  console.log(`--- Component2Permission (${comp2perm.length} relazioni) ---`);
  for (const rel of comp2perm) {
    const children = rel.childrenIds || [];
    const kept = children.filter((id) => currentPermissionIds.has(s(id)));
    if (kept.length !== children.length) {
      console.log(`  [PRUNE ] componente ${s(rel.componentId)}: rimossi ${children.length - kept.length} permessi inesistenti`);
      if (APPLY) await db.collection('Component2Permission').updateOne({ _id: rel._id }, { $set: { childrenIds: kept } });
      compPruned++;
    }
  }
  console.log(`  Totale relazioni ripulite: ${compPruned}`);
  console.log('');

  // ------------------------------------------------- 3. Permission2Entity (relazioni orfane)
  const perm2entity = await db.collection('Permission2Entity').find({}).toArray();
  let permDeleted = 0;
  let permPruned = 0;
  console.log(`--- Permission2Entity (${perm2entity.length} relazioni) ---`);
  for (const rel of perm2entity) {
    if (!currentPermissionIds.has(s(rel.permissionId))) {
      console.log(`  [DELETE] relazione ${s(rel._id)}: permesso ${s(rel.permissionId)} non presente in nessuna entità corrente`);
      if (APPLY) await db.collection('Permission2Entity').deleteOne({ _id: rel._id });
      permDeleted++;
      continue;
    }
    const children = rel.childrenIds || [];
    const kept = children.filter((id) => currentEntityIds.has(s(id)));
    if (kept.length !== children.length) {
      console.log(`  [PRUNE ] relazione ${s(rel._id)}: rimosse ${children.length - kept.length} entità non correnti`);
      if (APPLY) await db.collection('Permission2Entity').updateOne({ _id: rel._id }, { $set: { childrenIds: kept } });
      permPruned++;
    }
  }
  console.log(`  Totale: eliminate ${permDeleted}, ripulite ${permPruned}`);
  console.log('');

  console.log('=== FINE ===');
  if (!APPLY) {
    console.log('Nessuna modifica applicata. Rilanciare con --apply per eseguire la bonifica.');
  }

  await client.close();
}

main().catch((err) => {
  console.error('Errore durante la bonifica:', err);
  process.exit(1);
});
