---
name: I tag sono item di un'entità dedicata
description: Creare un tag richiede una definizione di entità "tag" nel tenant; senza di essa l'operazione fallisce con 404 anche se permessi e header sono corretti.
---

Un tag non è un semplice valore testuale associato all'item: nel motore è **un item a tutti gli effetti**, appartenente a un'entità dedicata il cui nome è la costante `TAG` di `ConstEntityProperty` (valore `"tag"`, minuscolo — non `"Tag"`).

`TagAndFavoriteService.createTag()` costruisce un `Item` con quell'entityName e lo salva tramite `zoonSDKUseCase.createItem()`, che risolve la definizione con `findByNameLastVersion(entityName, tenantId)`.

**Why:** se la definizione di entità `tag` non esiste nel tenant, quella lookup lancia `RESOURCE_ZOON_ENTITY_NOT_FOUND` e l'intera creazione fallisce con **404**, anche quando header, `collectionName`, permessi e autorizzazione sono tutti corretti. L'errore sembra riguardare l'item che si sta taggando, mentre riguarda l'entità del tag stesso. La struttura attesa dai dati del tag (proprietà `name` più proprietà strutturata `entries` con `taggedEntity`, `addingDate`, `profile`) è costruita in `createTagData()`.

**How to apply:**
- Prima di indagare un fallimento sui tag, verificare che l'entità `tag` esista: la lista delle entità del tenant si ottiene dai valori distinti di `entityName` in `ZoonEntityModel`.
- Cercare `"tag"` minuscolo: cercare `"Tag"` dà un falso negativo.
- Non crearla mutando MongoDB a mano — in questo progetto le entità vanno create tramite le API amministrative, altrimenti i dati risultano incoerenti.
- Un ambiente ricreato da zero può non avere questa entità: gli script di seed non necessariamente la includono, quindi la funzionalità tag può risultare rotta su ambienti nuovi pur essendo il codice corretto.
