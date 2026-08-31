---
name: Versionamento asset embedded
description: Compatibilità del versionamento GridFS con gli asset embedded creati prima dei metadata moderni.
---

**Due bug distinti, entrambi risolti:**

1. **GridFS lookup**: cercare prima tramite `metadata.itemId`; se non restituisce risultati, usare l'ObjectId GridFS direttamente (gli asset embedded legacy usano il `jcrUUID` come ID GridFS e non hanno `metadata.itemId`).

2. **Aggiornamento MongoDB embedded**: `replaceFieldValue` opera sul documento top-level; per asset embedded dentro `data.zoonFileAsset.<entityName>.assetList[]` ritorna sempre `modifiedCount=0`. Il fallback usa `$objectToArray` + aggregazione per trovare `entityName`, poi `arrayFilters` sul driver raw per aggiornare solo l'elemento giusto (`MongoDbAdapter.updateEmbeddedAssetResources()`).

**Why:** senza il secondo fallback l'endpoint ritorna `data: true` (GridFS aggiornato) ma MongoDB non viene toccato; il tab Asset continua a mostrare nome/dimensione/versione vecchi.

**How to apply:** mantenere entrambi i fallback in ogni percorso di versionamento; inizializzare la versione a `1.0` alla prima sostituzione di un file non versionato.

**Corollario sul download per versione:** anche il recupero del contenuto *per versione* deve avere lo stesso fallback per ObjectId, altrimenti l'elenco versioni mostra una versione che poi non è scaricabile (404). Il fallback deve però confrontare la versione memorizzata con quella richiesta e restituire il file solo se coincide (o se il file è pre-versionamento), per non servire un contenuto diverso da quello selezionato.

**Dettagli accessori mai fatali:** la thumbnail è un accessorio della versione, non la versione. Se manca o non è più recuperabile, la voce va comunque restituita senza preview: far fallire l'intera lista rende la cronologia vuota e la pagina di anteprima inutilizzabile. Stessa regola per la data di modifica assente.