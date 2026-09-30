---
name: entity-creatable flg_cre mechanism
description: Come funziona il campo creatable (flg_cre) tra engine, zoon-entity e Client UI, e perché il fix SQL da solo non basta.
---

## Regola

Per le entità create via Admin UI (engine MongoDB), `containerId` in PostgreSQL `ana_ent_tab` è vuoto.
`EntityServiceImpl.getEntityByNameAndIdOwnerForUserProfile()` chiama `isCreatable(entityType, containerId)`:
- se `containerId` è null/vuoto → ritorna `false` senza chiamare nessun endpoint → **sovrascrive flg_cre='0' in memoria** anche se sul DB vale '1'.
- se `containerId` è valorizzato (entità JCR legacy) → chiama `ConstantsUrl.Framework.IS_ENTITY_CREATABLE` (→ engine, path `/entity/creatable/{entityType}`) per il vero valore.

**Fix applicato:** guard `if (containerId != null && !containerId.isEmpty())` in EntityServiceImpl: se vuoto, usa il valore DB as-is.

## Stack completo del campo creatable

1. Admin UI toggle → `saveEntity()` → `PUT/POST /api/entities/{id}` (engine:8085) con `creatable: boolean`
2. Engine salva in MongoDB (`ZoonEntityDocument.creatable`)
3. Engine spara evento → `ZoonEntityListener` → `PUT /sync/entity/` in zoon-entity con body `{entityId, entityType, creatable: boolean}`
4. `SyncServiceImpl.syncZoonEntityCustom()` → `mapEntity()` (crea/aggiorna riga PostgreSQL) + aggiorna `flg_cre` dall'attributo `creatable` del body
5. Client UI legge `/clients/entities/config/Documento` → zoon-client → zoon-core → zoon-entity → `getEntityByNameAndIdOwnerForUserProfile()` → ritorna `creatable` dal DB as-is (se containerId vuoto)

## Typo storico

`SyncServiceImpl.syncZoonEntityCustom()` leggeva `objectDTO.get("enityType")` (typo senza 't'). Corretto in `"entityType"`.

## Tipo in Admin UI

`IEntity.creatable` deve essere `boolean` (non `string`) perché l'engine restituisce true/false JSON. Il confronto in `setFormField()` usa `=== true`.

**Why:** il SQL UPDATE da solo su flg_cre veniva sovrascritto ad ogni fetch della entity config dal Client UI.

## Configurazioni già aperte nel Client

Una pagina entità può avere in memoria una configurazione precedente (per esempio,
`creatable='0'`) anche quando l'API ora restituisce `'1'`. Ricaricare la configurazione
all'ingresso nella pagina e aggiornare anche le opzioni di creazione derivate dall'albero
quando la nuova configurazione arriva.

**Why:** controllare solo la risposta dell'API non basta a spiegare l'assenza del
pulsante: l'interfaccia può usare il vecchio valore fino a una nuova navigazione.

**How to apply:** nelle pagine entità normali il dato server va preferito alla copia
di sessione; i componenti figli che calcolano le azioni disponibili dal valore di
`creatable` devono reagire all'aggiornamento, non leggerlo solo all'inizializzazione.
