---
name: Creazione da lookup su più livelli
description: Come funziona e come collaudare il "Crea nuovo" annidato dalle lookup nel Client documentale.
---
Il "Crea nuovo" da lookup è ammesso anche da una pagina lookup-create-new (scelta dell'utente: più livelli).
Ogni livello conserva il proprio stato (incluso parentItem) nella coda di navigazione e lo ritrova al ritorno.

**Why:** con la stessa rotta e id diverso Angular riusava il componente; la sottoscrizione dell'id usciva
subito per `create_new` e il livello nuovo mostrava ancora il record precedente. Serve una RouteReuseStrategy
che non riusi la rotta lookup-create-new quando cambia l'id.

**How to apply:**
- Collaudo senza scrivere dati: intercettare con Playwright il POST `items/actions/` e rispondere
  `{data:{jcrUUID, item:{data}}}` (la risposta reale è avvolta in `data`, senza il wrapper non torna indietro).
- Catena collaudata: Protocollo Uscita → Responsabile → Crea PA Estera → Recapiti → Crea Recapito.
- Su Replit il salvataggio reale di un Recapito fallisce in KIE (container per tenant non deployato) ma lascia
  comunque un record orfano: non usare salvataggi reali per il collaudo, o ripulire dopo.
