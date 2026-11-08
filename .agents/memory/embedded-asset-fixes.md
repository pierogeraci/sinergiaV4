---
name: Embedded asset panel — three root fixes
description: Cause radici e fix dei tre bug del pannello DocumentoAsset embedded (tab vuoto, bottoni disabilitati, form senza campo descrizione).
---

## Cause radici

### Bug A — Tab "Asset" sempre vuoto
`AssetService.getAssets()` usava `zoonFileAsset.get(ASSET)` dove `ASSET = "asset"` (costante hardcoded).  
La chiave reale in `zoonFileAsset` era `"documentoAsset"` → `assetProperty` sempre null → lista vuota.

**Fix**: iterazione su tutti gli entry di `zoonFileAsset`; asset con `jcrUUID == null && itemId == null` (pending) vengono saltati.

### Bug B — Bottoni download/preview/delete disabilitati nel pannello form
SALVA salvava il raw form data incluso `modifyForServer` senza processarlo.  
Il campo `jcrUUID` era assente dall'asset record → Angular disabilitava i bottoni.  
La `resources.Id` era un `ObjectId` serializzato come Map `{timestamp, date}` (non stringa hex).

**Fix**:
1. `FileService.uploadFile`: restituisce `id.toHexString()` (stringa hex) invece dell'`ObjectId` grezzo, sia in `upload.Id` che in `resources.Id`.
2. `ActionService` SALVA path: `commitPendingZoonFileAssets(document.getData())` chiamato prima di `mongoDbOutputPort.save(...)`. Itera `zoonFileAsset.*.assetList`, per ogni entry con `modifyForServer.upload`: estrae `resources.Id` (ora stringa hex), imposta `jcrUUID` e `itemId`, rimuove `modifyForServer`. Entry con `modifyForServer.delete=true` vengono rimosse dalla lista.
3. `FileService.downloadFile`: fallback con `getFileById(new ObjectId(entityId))` quando `getMaxVersionFileByItemId` non trova nulla, così funziona anche quando `jcrUUID == GridFS _id hex` e `metadata.itemId` è null.
4. `AssetService.setItemAsset`: espone `jcrUUID` nell'output (oltre a `itemId`) per le condizioni Angular.

### Bug C — Campo `descrizione` non visibile nel form asset
`getPermissionsItemDTO` aggiungeva solo il nome del contenuto (`documentoAsset`) ai permessi visibili, ma non i campi dell'entità contenuta (`documentoAsset_descrizione`).  
`ZoonFormComponent.processConfig()` filtra con prefisso `contentName_` → nessun campo trovato.

**Fix**: `ItemService.injectContentEntityFieldPermissions()`:
- Itera `entity.getContents()`.
- Per ogni content la cui chiave è in `dto.getVisible()`: carica l'entità contenuta, chiama `getPropertyListFromPolicyList(contentEntity.getPolicies(), currentUserInfo, tenantId)` per ottenere i campi accessibili, aggiunge `contentName_field` a visible (e a writable se `contentName` era writable).
- Chiamato in `refreshPermissionsFromLatestEntity` (item esistenti) e in `getNewEntityCustom` (nuovi item).

## MongoDB migration (dati legacy)
Per `test2` (DocumentoInstances `6a82c3f85abce52a20370f42`) — salvato prima del fix:
- `resources.Id` era `{timestamp:1787241937, date:...}` (non hex string) → `extractAssetFileIdHex` restituisce null per questo formato.
- Fix manuale: set `jcrUUID = itemId = "6a8725d10a68860a98353f99"`, unset `modifyForServer`, set `fs.files.metadata.itemId = "6a8725d10a68860a98353f99"`.

**Why**: il formato Map non permette la ricostruzione dell'ObjectId completo dal solo `timestamp` (4 byte su 12). Documenti futuri useranno direttamente la stringa hex.

## Riga asset vuota sui nuovi item
Il DTO del nuovo item non deve contenere elementi segnaposto in `zoonFileAsset.*.assetList`: la lista parte vuota.
Il contenitore `zoonFileAsset` e la voce per ogni entità contenuta restano invece presenti.

**Why**: l'upload nel Client UI accoda sempre una nuova voce e non riusa il segnaposto, quindi il segnaposto restava
come riga vuota non eliminabile e il primo file caricato compariva come seconda riga. Il form di upload si costruisce
dalla configurazione dell'entità contenuta (permessi `contentName_campo`), non dalla riga segnaposto, quindi la lista
vuota non toglie nulla al primo caricamento.

**How to apply**: vale per ogni punto che costruisce il DTO di un item nuovo; gli item salvati prima di questa scelta
conservano il segnaposto persistito e vanno bonificati a parte.

## Lock/unlock dell'asset embedded
Il lock non agisce sull'asset ma sul **documento item padre**: il motore imposta `data.locked` sull'item
identificato dall'id ricevuto, nella collection ricevuta. Il `jcrUUID` esposto per un asset embedded è l'id
del file GridFS e non corrisponde a nessun `_id` della collection degli item, quindi inviarlo non aggiorna nulla.

**Why**: gli asset non sono documenti di primo livello; l'unico ObjectId risolvibile nella collection è quello dell'item padre.

**How to apply**: ogni chiamata asset-level (versioni, preview, lock/unlock) va risolta con id e collection dell'item padre.
Attenzione: un id che non risolve non produce errore, l'update torna semplicemente `modifiedCount = 0`.

Il proprietario del lock va persistito insieme allo stato con un unico update Mongo condizionale. L’acquisizione è
consentita solo se libero (o lock legacy senza owner); il rilascio solo all’owner (o lock legacy senza owner).
La lettura deve ricevere esplicitamente il profilo della richiesta per calcolare `myProfile`: non ricavarlo dall’item.

**Why:** due update separati permettono a richieste concorrenti di sovrascrivere l’owner; il profilo conservato
nell’item non identifica necessariamente l’utente che sta leggendo.

**How to apply:** stato lock e owner sono un’unica transizione atomica server-owned; `modifiedCount = 0` è un
conflitto esplicito, non un successo. L’owner è assente dalla risposta quando l’item è sbloccato.

## How to apply
- Documenti salvati prima del fix con `resources.Id` come Map: richiedono migrazione manuale o re-upload del file.
- ZoonContent.getContent().getName() = chiave in zoonFileAsset (es. `"documentoAsset"`).
- ZoonContent.getContent().getId() = ObjectId dell'entità contenuta (per `findById`).
