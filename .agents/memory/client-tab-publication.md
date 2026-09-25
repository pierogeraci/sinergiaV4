---
name: Visibilità tab del Client e pubblicazione delle entità
description: Distinzione fra policy/ACE, stato pubblicato e tab persistiti nell'app.
---

I tab del Client devono comparire solo per entità **PUBLISHED** e accessibili al profilo.
Un'entità DRAFT non diventa pubblica perché possiede policy/ACE; uno stato assente
non equivale a pubblicato.

**Why:** il catalogo delle entità visibili al profilo controllava solo policy/ACE e
contenuti embedded. Una bozza con permessi (come una cartella destinata a diventare
figlia) appariva come tab. Inoltre l'elenco dei tab della singola app è persistito
separatamente dal catalogo: un tab vecchio può restare anche dopo che l'entità
non è più pubblicata o accessibile.

**How to apply:** filtrare per pubblicazione e permessi alla fonte del catalogo;
nel Client costruire i tab come intersezione tra elenco dell'app e catalogo corrente.
Quando il catalogo arriva dopo l'app, ricostruire i tab. Non cancellare
automaticamente gli elementi salvati nell'app: un'entità ripubblicata può tornare
visibile senza perdere la configurazione precedente.