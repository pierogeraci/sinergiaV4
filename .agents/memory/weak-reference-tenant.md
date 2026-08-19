---
name: Tenant nei weak reference
description: Regola per il recupero di documenti Mongo referenziati da note e dati collegati
---

Nel creare un weak reference a un item Mongo, il recupero del documento deve usare il tenant della richiesta, non l’identificativo dell’item né un valore derivato da esso.

**Why:** gli item vengono cercati nella collection del database del tenant; usare l’item ID come database fa apparire inesistenti documenti che sono invece presenti.

**How to apply:** quando un helper crea o risolve riferimenti tra item, includere e propagare esplicitamente `tenantId` fino alla ricerca di persistenza.