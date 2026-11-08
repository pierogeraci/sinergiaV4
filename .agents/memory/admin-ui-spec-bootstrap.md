---
name: Spec isolate dei front-end Angular
description: Bootstrap implicito e ambito TypeScript possono interferire con le spec mirate di Admin e Client.
---

Nell'Admin UI una spec mirata può fallire prima di eseguire qualunque assertion: gli import condivisi hanno una dipendenza circolare che espone un errore TDZ, e l'import del token di ambiente dall'entrypoint può avviare il bootstrap dell'app dentro Karma, dove manca il nodo root. La compilazione dell'app e il typecheck delle spec non rilevano questi problemi di esecuzione.

**Why:** un test del popup profilo ha incontrato prima il ciclo negli import e, una volta aggirato, il bootstrap indesiderato dell'app. Correggere solo l'ordine degli import o solo i provider del test non rende affidabile la suite.

**How to apply:** prima di interpretare un fallimento Karma come bug del componente, distinguere errori di inizializzazione dai casi eseguiti. Per rendere affidabili le spec, isolare il token di ambiente dall'entrypoint con effetti collaterali e spezzare il ciclo del registro degli import condivisi; non dichiarare test browser passati sulla base del solo build.

Anche nel Client è stato osservato un bootstrap reale dentro Karma causato
dagli import dell'entrypoint, con NG0400 (piattaforma con configurazione diversa).
Le assertion possono riuscire comunque: il successo dei casi mirati non
dimostra che l'inizializzazione dell'intera applicazione nel test sia pulita.
Mantenere i token condivisi privi di effetti collaterali: importarli da un
entrypoint eseguibile reintroduce il problema.

## Ambito delle spec mirate

Con il builder Angular usato qui, `ng test --include` seleziona i casi da eseguire,
ma non restringe i file compilati dal tsconfig. Una spec estranea con errori di
tipo può quindi bloccare una suite mirata.

**Why:** un errore di firma in una spec non selezionata ha impedito l'avvio dei
test mirati nonostante una build dell'app riuscita.

**How to apply:** per verifiche isolate usare un tsconfig dedicato che restringa
`include`/`files` alle spec selezionate e all'inizializzazione dei test, mantenendo
la compilazione delle loro dipendenze reali. Non correggere spec estranee solo
per sbloccare una verifica circoscritta.
## Eseguire una sola spec pura
Usare `karma.inheritance.conf.cjs` (ChromeHeadless no-sandbox) con `CHROME_BIN=/repl/tools/bin/chromium`, `--ts-config` su un tsconfig temporaneo che include solo la spec e `--include` sullo stesso file; eliminare il tsconfig temporaneo dopo.
**Why:** `ng test` standard compila tutte le spec e fallisce fuori dalla spec richiesta.

Nel Client (`sinergia-client-ui-doc`) il runner Karma standard continua a includere
spec estranee anche passando `--include`; un tsconfig ristretto da solo causa errori
"missing from the TypeScript compilation" sulle altre spec scoperte dal builder.
Il helper `karma.inheritance.conf.cjs` qui citato esiste nell'Admin, non nel Client.

**Why:** la verifica mirata di Ricerca è stata bloccata prima delle assertion da
spec non selezionate e dall'assenza del helper nel modulo Client.

**How to apply:** non ripetere `ng test --include` o un tsconfig ristretto da solo
nel Client; creare un entrypoint/runner che carichi solo le spec selezionate, oppure
risolvere i blocchi della suite completa prima di dichiarare eseguite le assertion.
