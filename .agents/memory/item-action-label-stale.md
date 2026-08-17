---
name: Item action label stale in ItemDocument
description: Le azioni (con i loro label) vengono serializzate nell'ItemDocument di ogni istanza. Non si aggiornano quando l'entità cambia.
---

## Rule
Le azioni visibili nel client UI su un item esistente NON vengono lette dall'entità (ZoonEntityModel)
ma dall'**ItemDocument** nella collection `<EntityName>Instances` (es. `DocumentoInstances`).

Quando il label di un'azione viene modificato in admin UI, gli ItemDocument già esistenti
conservano il vecchio label finché non vengono aggiornati.

**Why:**
`ItemService.search()` usa `mapToItemDTOWithJcrUUID(item)` che mappa direttamente l'ItemDocument
al DTO, leggendo `ItemDocument.actions` (lista di `ItemActionDTO` con `labelMultilingual`
serializzati al momento della creazione dell'item). Il metodo `getEntityCustomById` chiama `search`.

**How to apply:**

### Fix permanente (codice)
`ItemService.search()` ora chiama `overrideActionsFromLatestEntity(dto, tenantId, currentUserInfo, cache)`
dopo ogni `mapToItemDTOWithJcrUUID`. Questo metodo:
1. Legge `dto.getEntityName()` (dal campo `entityName` nel data map)
2. Carica la definizione più recente dell'entità via `findByNameLastVersion`
3. Ricalcola le azioni dalla policy/aces/jobs dell'entità corrente per l'utente
4. Sovrascrive `dto.setActions(freshActions)`

Il risultato è che ogni lettura di item mostra sempre i label aggiornati, indipendentemente
da cosa c'è nell'ItemDocument.

### Fix dati (MongoDB one-time patch)
Quando le azioni cambiano, aggiornare anche gli ItemDocument esistenti:
```javascript
db.DocumentoInstances.updateMany(
  {'actions': {$elemMatch: {name: 'azionedoc'}}},
  {$set: {'actions.$.labelMultilingual': {it: 'Salva', en: 'Salva'}}}
)
```

### Fix entity update (ZoonActionService)
`ZoonActionService.update()` ora propaga il nuovo label anche in
`entity.policies[].aces[].jobs[].actions[]` (oltre a `entity.jobs[]` e `entity.actions[]`).
Senza questo, la policy chain che `ItemService` usa per i calcoli delle azioni freschi
restituiva ancora il vecchio label.

## Pattern generale
Qualunque entità con azioni SALVA/ENTITYACTION può avere questo problema.
Il fix in `overrideActionsFromLatestEntity` è generico e si applica a tutte le entità.
