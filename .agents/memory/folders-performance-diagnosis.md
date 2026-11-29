---
name: Lentezza pagina Cartelle — diagnosi misurata
description: Dove si perde il tempo nella pagina Cartelle e come misurarlo dall'esterno senza toccare il codice.
---

Il collo di bottiglia non sono gli item: le loro query costano 0 ms. Il tempo va in queste operazioni:
- Ogni chiamata di radici e figli rilegge tutte le definizioni correnti delle entità (circa 3,2 MB) per sapere quali sono cartelle.
- Quella lettura scansiona per intero una collection di 314 MB, perché manca l'indice `{latestVersion, endDate}`.
- Si leggono pagine vuote per capire che l'elenco è finito.
- Figli e lookup interrogano in sequenza tutte le collection candidate.

**Why:** misura del 29/11/2026 sui dati Rocky. Con un indice temporaneo, una chiamata di radici dell'engine è scesa da 0,5 s a 0,15 s e l'elenco completo delle radici da 8,5 s a 5,6 s. L'indice è stato poi rimosso.

**How to apply:** prima di ottimizzare client-doc o UI, attivare il profiler Mongo (`profile:2`) sul DB `master` per una singola chiamata. Raggruppare le operazioni per collection e filtro, poi riportare il profiler a 0 ed eliminare `system.profile`. Gli header identità per chiamare l'engine direttamente sono x-tenant-id, x-group-id (associatedGroupId del ruolo), x-role-id, x-profile-id e x-username, più il Bearer del login locale dell'engine. Nel container non c'è mongosh: usare il driver in `sinergia-infra/node_modules/mongodb`.
