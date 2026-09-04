---
name: Tag come risorsa tecnica (non item di entità configurabile)
description: Il tag è ora una risorsa tecnica interna come note e allegati; non richiede una ZoonEntity "tag" nel tenant.
---

## Stato post-refactoring

`TagAndFavoriteService.persistTagItem()` **non** chiama più `findByNameLastVersion("tag")`,
`itemValidationUseCase.validate()` né valorizza `ZOON_ENTITY_MODEL_ID`. Il tag viene scritto
direttamente su Mongo nella collection `tagInstances` senza validazione schema, esattamente
come note e allegati.

La capability runtime `tag` (visible/addable/removable) è derivata automaticamente da
`entity.isZoonTag()` tramite `injectEntityFlagPermissions()` in `ItemService`, esattamente
come `zoonNote` e `zoonAttachment`.

## Campo zoonTag sull'entità

- Aggiunto a `ZoonEntity`, `ZoonEntityDocument`, `ZoonEntityDTO`, `ZoonEntityResponseDTO`.
- Mappato in `ZoonEntityMapper`, `ZoonEntityDocumentMapper`, `ZoonEntityToResponseMapper`.
- Propagato nei tre punti di costruzione inline in `ZoonEntityService` (`findAllByStatus`, `getContents`).
- Admin UI: slide toggle nel form entità accanto a zoonNote/zoonAttachment; rimosso dai permessi.

## tagAddable / tagRemovable

Rimossi dal form permessi (HTML, TS, spec). Mantenuti `@deprecated` opzionali in `IEntity`
per compatibilità con dati legacy — il backend li legge ancora come fallback in `getPermissionsItemDTO()`.

**Why:** in ambienti senza definizione `tag` in Mongo il vecchio flusso dava `RESOURCE_ZOON_ENTITY_NOT_FOUND`.
Note e allegati non hanno questa dipendenza: pattern replicato.

**How to apply:**
- Non creare una ZoonEntity "tag" nel tenant — non è più necessaria.
- Per abilitare i tag su un'entità, attivare il checkbox `zoonTag` nell'Admin UI e pubblicare l'entità.
- I vecchi permessi con `tagAddable: true` continuano a funzionare come fallback.
