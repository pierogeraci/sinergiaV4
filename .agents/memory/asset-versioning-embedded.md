---
name: Versionamento asset embedded
description: Compatibilità del versionamento GridFS con gli asset embedded creati prima dei metadata moderni.
---

**Due bug distinti, entrambi risolti:**

1. **GridFS lookup**: cercare prima tramite `metadata.itemId`; se non restituisce risultati, usare l'ObjectId GridFS direttamente (gli asset embedded legacy usano il `jcrUUID` come ID GridFS e non hanno `metadata.itemId`).

2. **Aggiornamento MongoDB embedded**: `replaceFieldValue` opera sul documento top-level; per asset embedded dentro `data.zoonFileAsset.<entityName>.assetList[]` ritorna sempre `modifiedCount=0`. Il fallback usa `$objectToArray` + aggregazione per trovare `entityName`, poi `arrayFilters` sul driver raw per aggiornare solo l'elemento giusto (`MongoDbAdapter.updateEmbeddedAssetResources()`).

**Why:** senza il secondo fallback l'endpoint ritorna `data: true` (GridFS aggiornato) ma MongoDB non viene toccato; il tab Asset continua a mostrare nome/dimensione/versione vecchi.

**How to apply:** mantenere entrambi i fallback in ogni percorso di versionamento; inizializzare la versione a `1.0` alla prima sostituzione di un file non versionato.