---
name: Eliminazione entità con istanze
description: DELETE /api/sinergiaentity/{id} con istanze richiede deleteInstances=true; cascata amministrativa e come NON collaudarla
---
- Senza flag e con istanze: 409 BUSINESS_RULE_VIOLATION_ENTITY_HAS_INSTANCES. Con flag: istanze + discendenti (dal più profondo), note/allegati/file, abort del workflow attivo, poi l'entità. Il count è GET /{id}/instances/count (senza ACL). Percorso admin: nessun permesso "removable" del padre.
- Errore a metà: l'entità resta, ciò che è già cancellato resta cancellato.
**Why:** conferma utente: ambito istanze+note+allegati+figli, No=nulla, workflow attivo=abort+delete.
**How to apply:** MAI collaudare con DELETE su entità reali con count 0: il DELETE cancella davvero (definizione, riga hierarchy, relazioni). Collaudare su una copia creata apposta. Ripristino manuale: unset endDate in SinergiaEntityModel + reinserire SinergiaEntityHierarchy, riavviare engine per il sync.
Corretto il 22/11/2026: la cascata falliva con "Query must not be null" (query nulla in `findAllNotDeleted`). Ora filtra `endDate=null`: necessario perché `findByIdNotDeleted` NON filtra `endDate` mentre `logicalDelete` sì, e un item già cancellato farebbe fallire con "was not deleted".
Collaudo sicuro: entità usa-e-getta creata via POST con `deliveryStatus:0` (bozza, nessun workflow richiesto), istanze inserite in `<nome>Instances`, poi DELETE; pulizia = drop collection + rimozione del modello. Gli eventi `SinergiaEntityHierarchyDeleted` restano tutti PENDING anche prima: non è un effetto del collaudo.
Il DELETE imposta anche cancellationDate/cancellationUser sul modello: oltre a endDate vanno rimossi, altrimenti il runner di sync all'avvio salta l'entità. Il DELETE rimuove la riga da ana_ent_tab: dopo il ripristino serve un nuovo salvataggio (PUT admin) per risincronizzare.
