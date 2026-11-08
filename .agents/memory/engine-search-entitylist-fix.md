---
name: Engine search entityList NPE fix
description: Fix NPE in engine ItemService.search when entityList is null — collectionName as @RequestParam fallback
---

## Problema
`POST /ws-impl/item/search/paged` nell'engine lancia NPE a `ItemService.searchResultsForEntityList(ItemService.java:158)` perché `SearchCriteriaDTO.entityList` è null.

Il body Angular manda solo `{filters:[...]}` senza `entityList`. La chain è:
- Client (`collectionName` header) → Core → Entity → Engine (`collectionName` come query param)

L'engine riceveva `collectionName` come query param ma `ItemController.search` non lo leggeva, lasciando `entityList` null.

## Fix applicato
In `zoon-engine/.../ItemController.java`, metodo `search`:
1. Aggiunto `@RequestParam(required = false) String collectionName`
2. Se `criteria.entityList` è null/vuoto e `collectionName` è fornito → `criteria.setEntityList(List.of(collectionName))`

**Why:** Il nome della collection MongoDB per l'entità "Documento" è "Documento" e viene cercata come "DocumentoInstances" nel DB Mongo.

**How to apply:** Ogni volta che si aggiunge una nuova entità, la `collectionName` passata dal client deve corrispondere al nome dell'entità in PG (`jcr_nom_ent`). Il suffisso "Instances" è aggiunto dall'engine.

## Problema correlato: entityList null anche con searchType null
`ItemService.java` aveva anche NPE su `searchType` null (switch su null). Fix: null-check prima dello switch, default a `SearchType.NORMAL`.

## PG seed entità Documento
Riga in `zoon_entity.ana_ent_tab` (jcr_nom_ent='Documento', ide_ppo=1) aggiunta manualmente e ora anche nello script `/home/runner/services/infrastructure-start.sh` (seed idempotente).

## items/rules 404 è falso positivo
`POST /clients/users/profiles/items/rules/` con body `{name:"InitialRule",...}` → 404 normale se InitialRule non esiste in MongoDB. Il frontend gestisce l'errore silenziosamente (commento nel codice: "continue normally without initial navigation").
