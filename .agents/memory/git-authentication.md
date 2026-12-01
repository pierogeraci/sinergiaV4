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

## Errore locale dopo una push riuscita

Un errore sulla scrittura dei riferimenti locali non dimostra che la push
sia fallita sul server. Confrontare prima `git ls-remote` con `HEAD`; se
coincidono, aggiornare soltanto i riferimenti locali con un fetch autorizzato.

**Why:** la protezione del workspace può bloccare il lock di `origin/main`
dopo che il server ha già accettato i commit. Ripetere l'invio non risolve
il problema dei metadati locali.

**How to apply:** distinguere sempre l'esito remoto dall'aggiornamento locale;
seguire le autorizzazioni richieste dallo strumento, senza forzare la push
o riscrivere la cronologia.