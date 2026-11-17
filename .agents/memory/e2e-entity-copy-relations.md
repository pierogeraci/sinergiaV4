---
name: Copia di entità per collaudo e2e
description: Clonare un'entità solo in Mongo non basta: policy, job e permessi vivono anche in collezioni relazionali; riavvio engine da workflow.
---

Una copia di prova di un'entità richiede, oltre al documento SinergiaEntityModel, le copie di
policy/job/permessi (anche negli array `jobs` e `permissions` dell'entità) e dei documenti
relazionali (Policy2Entity, Policy2Workflow, Job2Policy, Job2Entity, Job2ApplicationRole,
Permission2Job, Permission2Entity, Action2Job, Action2Entity, Component2Permission) con id rimappati.
Senza, la creazione item dà RESOURCE_POLICY_ENTITY_NOT_FOUND o azioni/permessi vuoti.

**Why:** riusare le policy di un'altra entità fa fallire la risoluzione (childrenIds punta all'altra).
**How to apply:** pulizia = rimuovere i documenti relazionali con gli id clonati, droppare la collection
`<entità>Instances`, e chiamare DELETE sync/entity su sinergia-entity (l'avvio engine sincronizza la copia).
Il workflow engine va riconfigurato senza `waitForPort` (altrimenti il riavvio va in timeout e uccide il processo);
un processo avviato dalla shell muore a fine chiamata: usare run_in_background.
