---
name: Identità dell'End raggiunto in KIE
description: come collegare il nodo End raggiunto (storico KIE) alla definizione e alla policy configurata in Admin
---
Nello storico KIE 7.74 `NodeInstance.nodeId` è lo UniqueId BPMN (testo, es. `_end`), mentre
`NodeDefinition.id` è un Long interno: vanno confrontati `nodeId` e `uniqueId`, mai `id`.
Gli End spesso non hanno nome (`name` null), quindi il ripiego nome+tipo non salva il caso.

**Why:** il confronto String/Long falliva sempre; con End senza nome la scheda finale restava
"Process End" senza policy e l'item spariva dal Client a workflow chiuso (Rocky, wfGatewayTest).
Verificato con javap (audit builder usa metaData "UniqueId") e su KIE locale (`_approve`, `_start`).

**How to apply:** la policy di chiusura si risolve per uniqueId dell'End raggiunto; se manca la
definizione si usa il nodeId dello storico. Ambiguità = nessun nodo (accesso negato). Lo storico
può arrivare in ritardo: tentativi brevi solo per processi Completed. Le schede di fine già scritte
non si rielaborano (decisione dell'utente: niente recupero dei record vecchi).
Su Replit KIE è sulla porta 18180 e le credenziali sono per tenant nella config Mongo, non nello yaml.
