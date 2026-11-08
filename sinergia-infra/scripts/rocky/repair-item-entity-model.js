// Ripara gli item creati senza sinergiaEntityModelId/type (vedi documentazione in sinergia-wiki).
// Uso (sul server, a cura dell'operatore):
//   mongosh "<uri>/master" --file repair-item-entity-model.js                 -> solo verifica, nessuna scrittura
//   mongosh "<uri>/master" --eval 'var APPLY=true' --file repair-item-entity-model.js   -> applica
// Note e allegati tecnici (sinergiaNote, sinergiaAttachment) sono esclusi di proposito.
const apply = typeof APPLY !== 'undefined' && APPLY === true;
const skip = ['sinergiaNote', 'sinergiaAttachment'];
const plan = [];
db.getCollectionNames().filter(n => n.endsWith('Instances')).forEach(name => {
  const entityName = name.slice(0, -'Instances'.length);
  if (skip.includes(entityName)) return;
  db.getCollection(name).find({ sinergiaEntityModelId: { $exists: false } }).forEach(d => {
    if (!d.data || d.data.entityName !== entityName) { print('SALTATO (entityName incoerente) ' + name + ' ' + d._id); return; }
    // Versione in vigore alla creazione: l'ultima pubblicata prima della creazione e non ancora chiusa.
    const v = db.SinergiaEntityModel.find({ entityName: entityName, status: 'PUBLISHED' })
      .sort({ _id: -1 }).toArray().filter(x => x._id.getTimestamp() <= d.creationDate)[0];
    if (!v || (v.endDate && v.endDate <= d.creationDate)) { print('SALTATO (versione non determinabile) ' + name + ' ' + d._id); return; }
    plan.push({ c: name, id: d._id, model: v._id, title: d.data.title });
  });
});
plan.forEach(p => print(p.c + ' ' + p.id + ' "' + p.title + '" -> ' + p.model));
print('Item da riparare: ' + plan.length + (apply ? '' : ' (solo verifica)'));
if (apply) {
  plan.forEach(p => {
    const r = db.getCollection(p.c).updateOne({ _id: p.id, sinergiaEntityModelId: { $exists: false } },
      { $set: { sinergiaEntityModelId: p.model, type: 'entity' } });
    print((r.modifiedCount === 1 ? 'OK ' : 'NON MODIFICATO ') + p.c + ' ' + p.id);
  });
}
