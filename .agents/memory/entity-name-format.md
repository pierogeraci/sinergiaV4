---
name: Formato nome tecnico entità
description: regola sul nome dell'entità (diventa nome collection Mongo), decisioni dell'utente su legacy e formato
---
Nome entità ammesso: `^[A-Za-z][A-Za-z0-9_]*$`, verificato nel servizio engine (create, update, simpleUpdate) con errore `INVALID_ENTITY_NAME` (409, come le altre BusinessRuleViolation) e replicato nel form Admin.
Un'entità esistente con nome non conforme resta salvabile se il nome non cambia (scelta dell'utente).
Rinominare l'entità NON rinomina la collection `<nome>Instances` già creata.
**Why:** un'entità con spazio iniziale ha creato `" deliveryReceiptInstances"` su Rocky e bloccato il backup dell'aggiornamento; l'utente ha scelto formato rigido.
**How to apply:** nessun trim silenzioso; nuovi percorsi che cambiano entityName devono passare da validateEntityName.
