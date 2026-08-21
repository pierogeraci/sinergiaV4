---
name: Asset HTTP header mismatches
description: Pattern sistematico di nomi header sbagliati tra il service Angular e il controller Java per gli endpoint asset
---

# Asset HTTP header mismatches

## La regola
Tutti gli endpoint asset nel controller `ItemManagerController` (zoon-client) usano nomi di parametro Java standard (`itemId`, `assetId`, `assetIdList`, `itemIdList`, `collectionName`). Il service Angular `ZoonAssetHttpService` usava invece nomi "legacy" diversi.

## Correzioni applicate
| Metodo Angular | Header sbagliato → corretto |
|---|---|
| `getDownloadAssets` | `itemJCRUUID` → `itemId` |
| `getDownloadAssetsMulti` | `itemJCRUUIDList` → `itemIdList` |
| `getRemoveAssets` | `assetJcrUUID` → `assetId`, `itemJCRUUID` → `itemId`, aggiunto `collectionName` |
| `getRemoveAssetsMulti` | `assetJcrUUIDList` → `assetIdList`, `itemJCRUUID` → `itemId`, aggiunto `collectionName` |
| `getRemoveItemAssetVersions` | `assetJcrUUID` → `assetId`, aggiunto `collectionName` |
| `getRestoreVersion` | `assetJcrUUID` → `assetId`, aggiunto `collectionName` |
| `getUpdateVersionAsset` | `assetJcrUUID` → `assetId`, aggiunto `collectionName` |
| `getItemAssetVersions` | `itemJcrUUID` → `itemId`, aggiunto `collectionName` |

## collectionName
Quasi tutti gli endpoint richiedono `collectionName` (nome collection MongoDB dell'item padre, es. `DocumentoInstances`). Va sempre derivato come `entityJcrName + 'Instances'` e propagato nello `IAssetState` (campo opzionale aggiunto).

**Why:** Il backend usa `collectionName` per risolvere l'item nel MongoDB giusto. Senza di esso il backend risponde 400 (header mancante).

## Endpoint da controllare ancora
- `getAssetLock` / `getAssetUnlock` — non ancora verificati (potrebbero avere `assetJcrUUID` invece di `assetId`).

## File chiave
- `zoon-client-ui/src/.../zoon-asset-http.service.ts`
- `zoon-client/src/.../ItemManagerController.java`
