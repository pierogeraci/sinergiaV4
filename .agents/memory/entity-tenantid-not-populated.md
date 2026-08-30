---
name: tenantId assente sull'entità di dominio
description: L'entità restituita dal servizio non porta il tenant; va sempre propagato dal contesto della richiesta.
---

Il servizio che carica un'entità per id **non** valorizza il tenant sull'oggetto di dominio che
restituisce. Leggere il tenant da un'entità così ottenuta dà null, e la query successiva fallisce con
un errore di nome database mancante.

**Why:** l'oggetto di dominio viene costruito dal documento persistito, che non contiene il tenant —
il tenant è una proprietà del contesto della richiesta (header), non del dato.

**How to apply:** il tenant va passato lungo la catena di chiamate a partire dal controller. Ogni volta
che una firma interna "prende l'entità e basta" e poi le chiede il tenant, è un bug latente: passare il
tenant come parametro esplicito. Il caso si è presentato due volte nello stesso flusso di caricamento
di un nuovo item, in due punti diversi — quindi dopo averne corretto uno, cercare gli altri.
