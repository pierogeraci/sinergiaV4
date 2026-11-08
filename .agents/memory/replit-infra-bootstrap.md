---
name: Bootstrap della nuova installazione
description: Vincoli di avvio dopo la rinomina: UI separate, runtime esplicito, nessun restore dei vecchi dati.
---

Non avviare i backend rinominati usando implicitamente le variabili condivise
della vecchia installazione. Non ripristinare il vecchio auto-restore.

Negli avvii richiesti di tutti i servizi, database, KIE e UI, lasciare
Keycloak spento salvo una nuova richiesta esplicita dell'utente.

**Why:** l'utente ha ripetuto «Non avviare keyclock».

**How to apply:** gli URL Keycloak ancora presenti nei comandi dei servizi
non autorizzano ad avviare il provider; usare la modalità locale prevista.

Un recupero automatico esplicitamente richiesto dall'utente per il prossimo
avvio deve essere una tantum, legato a un backup immutabile verificato.
L'autorizzazione si consuma soltanto dopo il successo di entrambi i database;
i backend e KIE devono aspettare e non partire in caso di ripristino parziale.

**Why:** ripetere il recupero a ogni avvio cancellerebbe i nuovi dati. Un
riavvio della sola infrastruttura con vecchi servizi ancora attivi deve
essere rifiutato, non trasformato in un ripristino sul database in uso.

**How to apply:** distinguere un avvio ordinario dal recupero una tantum
autorizzato; non cambiare i backup né riarmare il recupero automaticamente.
La richiesta di recupero permette inizializzazione soltanto se le directory
sono vuote, mai cancellazione implicita di directory parziali o danneggiate.

**Why:** l'utente ha richiesto database nuovi e vuoti e ha vietato migrazioni,
restore e modifiche ai database precedenti. Le variabili condivise presenti
nell'ambiente possono ancora puntare all'installazione originale.

**How to apply:** seguire `docs/ui-infrastruttura-sinergia.md`. Le UI possono
essere avviate e verificate indipendentemente dai database; un login visibile
non dimostra che il backend sia operativo. Caricare esplicitamente un runtime
destinato alle istanze nuove prima di avviare i servizi. Il marker del runtime
è una conferma dell'operatore, non una prova che il database sia vuoto: sono gli
installer autorevoli a verificarlo. Il proxy è previsto anche per le UI Windows,
quindi non ripristinare URL backend assoluti nei bundle per aggirarne l'assenza.

Non cambiare le asserzioni negative dei test durante una rinomina di percorsi.

**Why:** sostituire indiscriminatamente i vecchi nomi nei test può trasformare
«il vecchio campo deve essere assente» in «il nuovo campo deve essere assente»,
oppure rendere due casi negativi identici.

**How to apply:** nei validatori aggiornare i percorsi e gli elenchi dei moduli,
preservando le stringhe che identificano contratti precedenti da rifiutare.

## Percorsi temporanei dopo la ricreazione dell'ambiente

Un runtime configurato può continuare a indicare directory temporanee ormai
assenti. Non confondere un riavvio dei servizi con il permesso di ricreare
database vuoti o di ripristinare dati precedenti.

**Why:** dopo la ricreazione dell'ambiente erano rimasti i workflow e gli archivi
runtime nel workspace, ma non le installazioni e i dati collocati in `/tmp`.
Le UI potevano ripartire indipendentemente, mentre i backend non avevano DB
raggiungibili.

**How to apply:** verificare directory dati e binari prima del riavvio. Recuperare
i runtime da archivi verificati nel workspace; se manca il database configurato,
chiedere una scelta esplicita fra nuova inizializzazione e recupero autorizzato.
Una pagina di login visibile non dimostra che i servizi applicativi funzionino.

Quando la nuova inizializzazione è autorizzata, tenere i dati nel workspace,
non in `/tmp`. Il riavvio deve rifiutare anche una directory Mongo rimasta vuota,
non ricrearne silenziosamente il contenuto.

**Why:** la perdita dei dati temporanei ha impedito il riavvio e non era
disponibile un backup della nuova installazione.

**How to apply:** controllare i marker nativi di entrambi i database, non soltanto
l'esistenza delle directory. Separare sempre l'inizializzazione una tantum
dall'avvio ordinario.

## Artefatti Java dopo la ricreazione dell'ambiente

La conservazione dei dati applicativi e dello stato WildFly non garantisce la
conservazione del repository Maven locale. Prima di riavviare lo stack dopo una
ricreazione, verificare e reinstallare gli artefatti interni dai sorgenti correnti,
incluso il KJAR, non soltanto la libreria condivisa.

**Why:** database e configurazione del container erano rimasti nel workspace,
ma KIE non riusciva più a risolvere il modulo e i consumatori della libreria
interna non compilavano. Un container memorizzato nello stato non prova che il
suo artefatto sia disponibile dopo il riavvio.

**How to apply:** rispettare l'ordine libreria condivisa → KJAR → servizi;
verificare il catalogo KIE e lo stato STARTED effettivo dopo l'avvio, senza
inizializzare né ripristinare i database per risolvere dipendenze mancanti.

Il bootstrap ordinario deve gestire una cache Maven locale vuota, non soltanto
un'installazione manuale una tantum. Serializzare la ricostruzione degli artefatti
interni fra workflow concorrenti e bloccare l'avvio se non riesce.

**Why:** l'installazione manuale aveva riavviato correttamente i servizi, ma alla
successiva ricreazione della cache il login era nuovamente irraggiungibile. Una
verifica positiva delle porte non garantisce il riavvio in un ambiente ricreato.

**How to apply:** controllare i prerequisiti Maven prima dei consumatori e di KIE;
avviare l'Engine dopo la disponibilità degli altri backend, affinché la sua
sincronizzazione iniziale non fallisca per servizi ancora spenti.

La presenza di un artefatto nella cache Maven non ne prova l'integrità: un JAR
vuoto o incompleto può bloccare contemporaneamente tutti i consumatori.

**Why:** una ripresa dell'ambiente ha lasciato il driver JDBC come file vuoto;
gli errori generalizzati `cannot access` sembravano problemi dei sorgenti, ma
derivavano tutti dall'archivio non valido.

**How to apply:** se più servizi falliscono con `ZipException` e molti errori di
compilazione non correlati, verificare l'integrità delle dipendenze prima di
modificare i sorgenti. I controlli dei prerequisiti devono validare gli archivi,
non soltanto la loro esistenza.