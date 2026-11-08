---
name: Fase 3 gerarchia a cartelle - lettura fan-out
description: Come sono implementate le tre letture della gerarchia (figli, sottoalbero, breadcrumb) in zoon-engine e come verificarle senza corrompere i dati.
---

`zoonParentId`/`zoonAncestors` sono campi reali di primo livello su `ItemDocument`/`ItemDTO` (non campi virtuali come `zoonGeneralSearch`/`zoonTagSearch`/`zoonAssetSearch`): un filtro EQ diretto basta, nessuna espansione per-entità serve nel mapper di ricerca.

Le tre letture (`ItemService.getChildren`/`getSubtree`/`getBreadcrumb`, esposte da `ItemController` sotto `/ws-impl/item/hierarchy/...`) usano fan-out sulle collection `<entityName>Instances` delle entità non di sistema (stesso set indicizzato da `ItemHierarchyIndexStartupRunner`), non una collection indice denormalizzata.

**Why:** poche entità candidate nel dominio attuale rendono il fan-out preferibile a mantenere una seconda fonte di verità sincronizzata con ogni scrittura.

**How to apply:** riusano `ItemService.search()` per ACE/title-fallback/azioni invece di duplicare quella logica. Il breadcrumb si interrompe al primo antenato non risolvibile/non autorizzato (percorso parziale, mai un 404 o un titolo non autorizzato esposto).

**Attenzione nel testare a mano via Mongo:** se si inseriscono documenti di test clonando un `ItemDocument` esistente con `JSON.parse(JSON.stringify(...))`, i campi `creationDate`/`modificationDate` di primo livello (BSON Date) diventano stringhe ISO — Spring Data Mongo poi fallisce con `IllegalArgumentException` in `ObjectToObjectConverter`/`Date.parse` al momento della lettura. Vanno reimpostati come `new Date()` prima di reinserire.
