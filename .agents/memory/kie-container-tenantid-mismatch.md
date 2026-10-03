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