---
name: Reference persistito prima dell'arricchimento del nome
description: ZoonContent con contentName mancante su Mongo perché il nome viene risolto dopo il salvataggio, non prima.
---

In `ZoonContentService.create()`/`update()`, il `ZoonContent` veniva aggiunto ai `contents` dell'entità e persistito su Mongo usando il `Reference` grezzo della richiesta (solo `contentId`, senza `name`/label). Il `Reference` arricchito con nome ed etichette risolte dall'entità target veniva costruito solo DOPO il salvataggio, sull'oggetto restituito al chiamante — quindi il documento Mongo restava con `contentName` assente per sempre, anche se la risposta HTTP mostrava il nome corretto.

**Why:** qualunque consumer che confronta per nome del content (es. `getHierarchyCreationOptions` che verifica `addable.contains(contentEntityName)`) falliva silenziosamente per contenuti byReference creati/modificati prima della fix, anche con permessi (`addableComponent`) corretti e job/policy risolti bene. Il sintomo osservabile era "Nessun elemento creabile qui" nonostante il dropdown Admin UI mostrasse l'opzione come selezionabile.

**How to apply:** quando un servizio costruisce un `Reference`/oggetto denormalizzato risolvendo id→nome da un'altra entità, l'arricchimento deve avvenire PRIMA di aggiungere l'oggetto alla struttura che viene persistita, non dopo. Se si sospetta questo pattern altrove, cercare codice che fa `entity.getX().add(rawInput)` seguito da un `update()`/save, e solo più avanti costruisce un `Reference` "corretto" sull'oggetto di ritorno. Bonifica dati esistenti: ri-salvare via API legittima (PUT update), mai mutazione Mongo manuale.
