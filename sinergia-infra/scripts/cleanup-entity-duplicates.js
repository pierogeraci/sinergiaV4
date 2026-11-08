/**
 * cleanup-entity-duplicates.js
 *
 * Rimuove i documenti duplicati in SinergiaEntityModel (MongoDB).
 *
 * Un duplicato è un documento che ha endDate=null ma latestVersion=false:
 * questi si accumulano perché prepareNewVersionDocument() non impostava
 * endDate sulle versioni precedenti.
 *
 * Esecuzione:
 *   mongo master cleanup-entity-duplicates.js
 *   oppure (con directConnection per RS):
 *   mongo "mongodb://localhost:27017/master?directConnection=true" cleanup-entity-duplicates.js
 *
 * Lo script è idempotente: può essere eseguito più volte senza danni.
 *
 * Strategia:
 *   Per ogni entityName che ha più di 1 doc con endDate=null:
 *     - Recupera il documento "attivo" corretto:
 *         1. Quello referenziato da SinergiaEntityHierarchy (priorità massima)
 *         2. In alternativa: latestVersion=true
 *         3. In alternativa: version massima
 *     - Sui restanti (non attivi) imposta endDate=now e latestVersion=false
 *     - Aggiorna SinergiaEntityHierarchy se puntava a un documento non attivo
 *
 * Report finale: conta documenti prima/dopo la pulizia per ogni entityName.
 */

var now = new Date();
var db = db.getSiblingDB("master");

print("=== CLEANUP ENTITY DUPLICATES ===");
print("Data esecuzione: " + now.toISOString());
print("");

// 1. Trova tutti gli entityName che hanno più di 1 doc con endDate=null
var pipeline = [
    { $match: { endDate: null } },
    { $group: { _id: "$entityName", count: { $sum: 1 }, ids: { $push: "$_id" } } },
    { $match: { count: { $gt: 1 } } },
    { $sort: { count: -1 } }
];

var duplicateGroups = db.SinergiaEntityModel.aggregate(pipeline).toArray();
print("EntityName con duplicati (endDate=null): " + duplicateGroups.length);
duplicateGroups.forEach(function(g) {
    print("  " + g._id + ": " + g.count + " docs");
});
print("");

if (duplicateGroups.length === 0) {
    print("Nessun duplicato trovato. Database già pulito.");
} else {
    var totalFixed = 0;
    var totalHierarchyFixed = 0;

    duplicateGroups.forEach(function(group) {
        var entityName = group._id;
        print("--- Pulizia: " + entityName + " ---");

        // Recupera tutti i doc con endDate=null per questo entityName
        var activeDocs = db.SinergiaEntityModel.find(
            { entityName: entityName, endDate: null },
            { _id: 1, entityName: 1, version: 1, latestVersion: 1 }
        ).sort({ version: -1 }).toArray();

        // Recupera il riferimento da SinergiaEntityHierarchy
        var hierEntry = db.SinergiaEntityHierarchy.findOne({ entityName: entityName });
        var hierarchyEntityId = hierEntry ? hierEntry.entityId : null;

        // Determina il documento "attivo corretto":
        // priorità 1: quello puntato dalla hierarchy
        // priorità 2: latestVersion=true
        // priorità 3: versione massima (già ordinato per version desc)
        var activeDoc = null;

        if (hierarchyEntityId) {
            activeDoc = activeDocs.find(function(d) {
                return d._id.toString() === hierarchyEntityId.toString();
            });
            if (activeDoc) {
                print("  Attivo da Hierarchy: " + activeDoc._id + " (v" + activeDoc.version + ")");
            } else {
                print("  WARN: Hierarchy punta a " + hierarchyEntityId + " ma non trovato tra i doc con endDate=null");
            }
        }

        if (!activeDoc) {
            activeDoc = activeDocs.find(function(d) { return d.latestVersion === true; });
            if (activeDoc) {
                print("  Attivo da latestVersion=true: " + activeDoc._id + " (v" + activeDoc.version + ")");
            }
        }

        if (!activeDoc) {
            activeDoc = activeDocs[0]; // versione massima
            print("  Attivo da versione max: " + activeDoc._id + " (v" + activeDoc.version + ")");
        }

        // Documenti da chiudere: tutti tranne quello attivo
        var toClose = activeDocs.filter(function(d) {
            return d._id.toString() !== activeDoc._id.toString();
        });

        print("  Documenti da chiudere: " + toClose.length);

        toClose.forEach(function(d) {
            var res = db.SinergiaEntityModel.updateOne(
                { _id: d._id },
                { $set: { endDate: now, latestVersion: false } }
            );
            print("    Chiuso: " + d._id + " (v" + d.version + ") -> modified=" + res.modifiedCount);
            totalFixed++;
        });

        // Assicura che il documento attivo abbia latestVersion=true
        var activeCurrentDoc = db.SinergiaEntityModel.findOne({ _id: activeDoc._id });
        if (!activeCurrentDoc.latestVersion) {
            db.SinergiaEntityModel.updateOne(
                { _id: activeDoc._id },
                { $set: { latestVersion: true } }
            );
            print("  Corretto latestVersion=true su: " + activeDoc._id);
        }

        // Aggiorna SinergiaEntityHierarchy se puntava a un documento ora chiuso
        if (hierarchyEntityId) {
            var hierIdStr = hierarchyEntityId.toString();
            var activeIdStr = activeDoc._id.toString();
            if (hierIdStr !== activeIdStr) {
                var wasClosedDoc = toClose.find(function(d) {
                    return d._id.toString() === hierIdStr;
                });
                if (wasClosedDoc) {
                    var hierRes = db.SinergiaEntityHierarchy.updateMany(
                        { entityName: entityName },
                        { $set: { entityId: activeDoc._id } }
                    );
                    print("  WARN: Hierarchy aggiornata da " + hierIdStr + " -> " + activeIdStr + " (modified=" + hierRes.modifiedCount + ")");
                    totalHierarchyFixed++;
                }
            }
        }

        print("");
    });

    print("=== RIEPILOGO ===");
    print("Documenti chiusi (endDate impostata): " + totalFixed);
    print("Hierarchy corrette: " + totalHierarchyFixed);
}

// 2. Verifica post-cleanup
print("");
print("=== VERIFICA POST-CLEANUP ===");
var remainingDuplicates = db.SinergiaEntityModel.aggregate([
    { $match: { endDate: null } },
    { $group: { _id: "$entityName", count: { $sum: 1 } } },
    { $match: { count: { $gt: 1 } } }
]).toArray();

if (remainingDuplicates.length === 0) {
    print("OK: Nessun duplicato con endDate=null rimanente.");
} else {
    print("WARN: Duplicati ancora presenti:");
    remainingDuplicates.forEach(function(g) {
        print("  " + g._id + ": " + g.count);
    });
}

// 3. Stato finale SinergiaEntityHierarchy
print("");
print("=== STATO HIERARCHY (tutte le entità) ===");
var allHier = db.SinergiaEntityHierarchy.find().toArray();
print("Totale entry: " + allHier.length);
allHier.forEach(function(h) {
    var activeDoc = db.SinergiaEntityModel.findOne({ _id: h.entityId, endDate: null });
    var status = activeDoc ? "OK" : "BROKEN (entityId non trovato o chiuso)";
    print("  " + h.entityName + " -> " + h.entityId + " [" + status + "]");
});

print("");
print("=== DONE ===");
