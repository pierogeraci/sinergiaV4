---
name: KIE tenant esplicito
description: Separazione tra database tecnico e tenant nel provisioning KIE della nuova installazione.
---

Non ripristinare il fallback delle credenziali KIE sul tenant con il nome del
database tecnico. Il tenant deve corrispondere al contesto della richiesta.

**Why:** il vecchio fallback aggirava un seed errato, che usava il nome del
database tecnico come tenant. Con la nuova installazione quel seed è ritirato;
conservare il fallback nasconderebbe configurazioni mancanti e permetterebbe
di usare credenziali di un altro ambito.

**How to apply:** fornire configurazioni esplicite per i tenant reali e negare
il collegamento se non esistono. Non migrare i database precedenti. Vedere
`docs/kie-sinergia.md` per il provisioning e la verifica tramite processo reale.

L'utente tecnico usato per claim/start/complete e ammesso dal task umano deve
coincidere con l'identità autenticata della connessione KIE del tenant.

**Why:** KIE ignora l'identità richiesta per alcune operazioni se il bypass
autenticativo è disabilitato. Un claim a un altro utente può riuscire, ma start
fallisce con un 404 ingannevole; il server registra `PermissionDeniedException`.
Non è un task mancante.

**How to apply:** verificare insieme account della connessione,
`WORKFLOW_ADMIN_USER_ID` e potenziali assegnatari del BPMN. Tenere distinta
l'identità del profilo applicativo e non abilitare bypass per correggere il problema.