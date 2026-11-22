---
name: Contratto azioni multiple (bulk)
description: Forma della risposta, collection e identità nelle azioni su più record selezionati (Elimina/Custom) fra UI doc, client-doc, core, entity ed engine.
---

## Regole
- La collection Mongo degli item è sempre `<entità>Instances` (es. `documentInstances`), mai il nome
  dell'entità. La UI raggruppa i record selezionati per collection (i risultati di ricerca possono
  mischiare entità) e non invia nulla se un record non ha entità.
- L'engine risponde con un riepilogo `{status, requestedCount, succeededCount, failedCount, results, failures}`;
  entity lo legge come Object e accetta anche la vecchia forma a lista, ricalcolando lo stato dai conteggi.
- Esito FAILED/PARTIAL viaggia come HTTP 200 con riepilogo: il messaggio di client-doc segue sempre lo stato.
- Nel percorso multiplo l'engine autorizza con l'identità del chiamante (header x-*), non con il
  `currentUserInfo` persistito sul documento (che è quello dell'ultimo utente che lo ha salvato).

**Why:** un cambio della risposta dell'engine non propagato a entity (che deserializzava in List) e la
UI che mandava il nome dell'entità come collection davano 500 su ogni eliminazione multipla.

**How to apply:** chi tocca la risposta di un hop deve aggiornare tutti i consumatori della catena;
dopo modifiche a sinergia-utils installarlo prima di ricompilare client-doc.
