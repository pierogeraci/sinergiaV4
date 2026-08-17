---
name: Item action label stale
description: Perché i label delle azioni restano vecchi nel client UI e come è risolto in zoon-engine
---

## Problema
Le azioni (con label) sono serializzate in tre posti che possono divergere:
1. `ItemDocument.actions[]` (snapshot alla creazione dell'item — mai aggiornato)
2. `ZoonEntityModel.jobs[]/actions[]` (aggiornati dal save admin)
3. `ZoonEntityModel.policies[].aces[].jobs[].actions[]` (copia embedded nelle ACE — **è il percorso letto da ItemService per le risposte item**)

## Cause radice
- Ogni update azione assegna un **nuovo ObjectId** all'azione: la copia nelle ACE può contenere un id di due o più versioni fa, quindi un match "per id" nella propagazione non scatta mai. Il **nome azione è l'unica chiave stabile**.
- `findByNameLastVersion` sceglie max(version) tra i doc `entityName+endDate:null` (ok), ma il label "fresco" veniva comunque preso dalla copia ACE stantia.

## Fix (zoon-engine)
- `ZoonActionService.update`: propaga l'azione aggiornata in `policies[].aces[].jobs[]` con match per id **o per nome**.
- `ItemService.overrideActionsFromLatestEntity` (chiamato in `search()`): ricalcola le azioni dalle policy dell'ultima versione entità e poi **sostituisce per nome ogni azione con la definizione autoritativa `entity.actions[]`** — self-healing anche con dati ACE stantii già in Mongo.

## Debug tip
I log warn/info di `overrideActionsFromLatestEntity` stampano entity id e label freschi: se il label è sbagliato lì, il problema è nei dati Mongo (copia ACE), non nel mapping (i mapper labelIT/EN→Multilingual sono corretti in tutta la catena policy→ace→job→action).
