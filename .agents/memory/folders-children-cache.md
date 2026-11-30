---
name: Cache cartelle (UI ed engine) e loro invalidazione
description: quali cache servono la pagina Cartelle e cosa deve svuotarle quando dati o configurazioni cambiano
---
Front-end: figli condivisi e riusati 30 s; radici mostrate subito dall'ultima lettura (per token) e rilette in background. Al ritorno sulla scheda dopo almeno 2 s si rilegge tutto (configurazioni, radici, figli aperti, selezione) senza richiudere l'albero: le voci esistenti si fondono per id.
Engine: mappa cartella/non cartella per tenant, scartata dalla generazione di scrittura della collection delle definizioni (+ TTL 10 s per scritture esterne all'engine). Dentro una transazione la generazione va incrementata anche a fine transazione, altrimenti una lettura concorrente mette in cache dati pre-commit con la generazione nuova.

**Why:** l'utente ha chiesto esplicitamente che un'entità aggiunta nell'Admin o cartelle create/spostate/cancellate nel Client compaiano sempre, nonostante le cache.
**How to apply:** ogni nuova mutazione di cartelle nella UI chiama `invalidateFolderChildren()`; ogni scrittura sulle definizioni deve passare dal MongoTemplate dell'engine (le scritture con `getCollection().updateOne` sfuggono al tracker). Nuove cache server derivate da Mongo: riusare il tracker delle generazioni, non TTL soli.
