---
name: Asset embedded no-policy fallback
description: documentoAsset entity ha 0 policy in PostgreSQL; fix in ItemService.java inietta le properties dell'entità come fallback.
---

# Asset embedded no-policy fallback

## Il problema
`injectContentEntityFieldPermissions()` in `ItemService.java` chiama `getPropertyListFromPolicyList()` per ottenere i campi leggibili dell'entità contenuto (es. `documentoAsset`). Se l'entità non ha policy configurate, la lista è vuota → nessun campo viene iniettato nei permessi → form nascosto, nessuna colonna in tabella.

## Il fix
Quando `readableFields` è vuota **e** `contentEntity.getPolicies()` è null/vuota, si fa fallback a tutti i `propertyName` di `contentEntity.getProperties()`.

## Configurazione attuale documentoAsset
- MongoDB entity `documentoAsset`: 0 policy, 1 property (`descrizione`)
- PostgreSQL entity service (id=3): 1 component (`id:140, name:descrizione, tableCol:1, form:true`)
- Il fallback inietta `documentoAsset_descrizione` → form field `descrizione` visible, colonna tabella `descrizione` visible

**Why:** Le entità contenuto asset spesso non hanno policy perché il controllo accessi è delegato all'entità padre (Documento). Il fallback è il comportamento atteso.

**How to apply:** Qualunque entità contenuto con `contents[].contentName` in `ZoonEntity.Documento` e 0 policy beneficia automaticamente del fallback. Se si aggiungono policy in futuro, il fallback non scatta.

## Colonne risorse (filename, fileSize, ecc.)
NON configurate come componenti entity in PostgreSQL per `documentoAsset`. Richiedono:
- Aggiunta componenti PostgreSQL (entità id=3) con `entityTableColumn='1'` per originalFilename, fileSize, mimeType, version
- Oppure modifica a `ZoonFormComponent` per iniettare colonne risorse standard

## File modificati
- `zoon-engine/src/main/java/it/hndigee/zoonengine/domain/service/ItemService.java` righe 884-898 (fallback aggiunto)

## Fix MongoDB su test2
- `DocumentoInstances._id=6a82c3f85abce52a20370f42`: `jcrUUID` impostato, `modifyForServer` rimosso
- `fs.files._id=6a8725d10a68860a98353f99`: `metadata.itemId` impostato
- Questo fix viene perso ad ogni reset DB → task follow-up per includerlo nel seed
