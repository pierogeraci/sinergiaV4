---
name: Eliminazione entità con istanze
description: DELETE /api/sinergiaentity/{id} con istanze richiede deleteInstances=true; cascata amministrativa e come NON collaudarla
---
- Senza flag e con istanze: 409 BUSINESS_RULE_VIOLATION_ENTITY_HAS_INSTANCES. Con flag: istanze + discendenti (dal più profondo), note/allegati/file, abort del workflow attivo, poi l'entità. Il count è GET /{id}/instances/count (senza ACL). Percorso admin: nessun permesso "removable" del padre.
- Errore a metà: l'entità resta, ciò che è già cancellato resta cancellato.
**Why:** conferma utente: ambito istanze+note+allegati+figli, No=nulla, workflow attivo=abort+delete.
**How to apply:** MAI collaudare con DELETE su entità reali con count 0: il DELETE cancella davvero (definizione, riga hierarchy, relazioni). Collaudare su una copia creata apposta. Ripristino manuale: unset endDate in SinergiaEntityModel + reinserire SinergiaEntityHierarchy, riavviare engine per il sync.
Difetto aperto (22/11/2026, analisi senza modifiche): con istanze la cascata fallisce subito con "Query must not be null" perché `findAllNotDeleted` passa una query nulla a Mongo; nulla viene cancellato. Attenzione al fix: né `findAllNotDeleted` né `findByIdNotDeleted` filtrano `endDate`, mentre `logicalDelete` sì: un item già cancellato in collection farebbe fallire con "was not deleted". Il filtro `endDate=null` va nel caricamento delle istanze.
Il DELETE imposta anche cancellationDate/cancellationUser sul modello: oltre a endDate vanno rimossi, altrimenti il runner di sync all'avvio salta l'entità. Il DELETE rimuove la riga da ana_ent_tab: dopo il ripristino serve un nuovo salvataggio (PUT admin) per risincronizzare.
