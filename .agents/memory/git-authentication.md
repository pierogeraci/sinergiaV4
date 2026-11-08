---
name: Autenticazione GitHub dal workspace
description: Distinzione tra integrazione GitHub, secret di account e autenticazione dei comandi Git.
---

Un'integrazione GitHub indicata come Active non dimostra che fetch/push dal
workspace siano autenticati. Un Account Secret deve essere collegato al progetto
prima di diventare disponibile al processo.

**Why:** la riautorizzazione dell'integrazione non ha risolto l'accesso Git;
l'utente ha autorizzato l'utilizzo di `GITHUB_TOKEN` e il collegamento del secret
al progetto ha consentito la sincronizzazione.

**How to apply:** verificare soltanto la presenza del secret. Per i comandi
autorizzati usare un helper askpass temporaneo che legge il secret dall'ambiente,
senza mostrare il valore, inserirlo nell'URL remoto o salvarlo nella configurazione
Git. Eliminare l'helper al termine. Non ricorrere a push forzati per problemi di
autenticazione.