# Sinergia Client: progetto Replit separato

Questa distribuzione permette di sviluppare soltanto i seguenti moduli:

- `sinergia-client-ui-doc`
- `sinergia-client-doc`
- `sinergia-client-ui`
- `sinergia-client`
- `sinergia-client-api`

Gli altri servizi, l'Admin e le librerie condivise sono forniti compilati,
senza i rispettivi sorgenti né lo storico Git del progetto completo.
I checksum intercettano modifiche accidentali ai binari, ma non impediscono
al proprietario del progetto di sostituire file o cambiare gli strumenti.
Per un vero isolamento autorizzativo, ospitare i servizi protetti in un
ambiente separato non amministrabile dagli sviluppatori Client.

## Dati e credenziali

La copia concordata comprende database applicativi PostgreSQL, MongoDB,
file degli allegati presenti in MongoDB e stato delle istanze KIE.
Le scritture devono essere sospese durante la cattura per mantenere
coerenti i diversi archivi.

La copia dei database, da sola, non garantisce che tutti i workflow siano
riavviabili: servono anche i rispettivi KJAR e POM originali. Il repository
Maven dell'utente non è un backup durevole. L'esportatore controlla il
catalogo salvato e rifiuta un inventario non corrispondente allo snapshot.
In presenza di pacchetti mancanti, l'esportazione richiede il loro recupero
oppure l'accettazione esplicita della limitazione.

**Scelta per questa distribuzione: non ricostruire i pacchetti mancanti.**
Sono inclusi i pacchetti disponibili e gli originali recuperati dal backup.
Nessun workflow, JAR o istanza viene creato per sostituire ciò che manca.
I container senza JAR o POM, elencati in `WORKFLOW-NON-DISPONIBILI.md`,
sono esclusi dal catalogo di avvio, ma dati, definizioni e catalogo integrale
restano conservati nello snapshot cifrato. Dopo l'importazione è disponibile
anche il catalogo completo sanificato in `.state/original-catalogs/`.
I workflow corrispondenti non saranno avviabili finché non verranno forniti
i rispettivi pacchetti. Gli strumenti non li ripubblicano automaticamente.

Il trasferimento dei dati è cifrato e autenticato con AES-256-GCM e scrypt.
La chiave è il Secret `SINERGIA_TRANSFER_KEY`, di almeno 24 caratteri:
deve essere inserita nei Secrets dei due progetti, mai in chat, nei file
o nella riga di comando. Il materiale privato non va pubblicato come
snapshot in chiaro.

Nel progetto nuovo, il ripristino è manuale, una sola volta e solo su
directory nuove e vuote. Non collega il nuovo progetto ai database
attuali o al server Rocky. Le modifiche successive restano indipendenti.
Chiavi JWT e credenziali tecniche KIE vengono generate per il nuovo
ambiente; le chiavi delle API esterne non vengono trasferite.
Gli account applicativi e gli hash delle password rimangono invece
inclusi nella copia dei dati esplicitamente richiesta.

## Creare il nuovo progetto

1. Creare un nuovo progetto Replit **privato**, senza importare o duplicare
   il repository completo di Sinergia.
2. Estrarre la distribuzione nella sua radice: devono essere presenti
   `.replit`, `tools`, `runtime` e i cinque moduli.
3. Per archivi che superano il limite dell'importazione ZIP, scaricare
   il file dalla Shell del progetto vuoto usando il collegamento temporaneo
   fornito dall'operatore, verificare il checksum ed estrarlo.
4. Aggiungere il Secret `SINERGIA_TRANSFER_KEY` con lo stesso valore usato
   per cifrare il trasferimento.
5. Attendere l'installazione dei toolchain specificati da `.replit` e
   `replit.nix`. Non chiedere ad Agent di ricostruire l'applicazione da zero.

## Prima inizializzazione

Eseguire dalla Shell, fermandosi al primo errore:

```bash
python3 tools/workspace.py check
python3 tools/workspace.py setup
python3 tools/workspace.py import-data
```

`setup` verifica e installa i runtime Java/WildFly/KIE già inclusi nel pacchetto
e genera le chiavi locali. Gli URL ufficiali e i checksum sono conservati
per un eventuale recupero dei soli runtime pubblici. `import-data` verifica l'autenticità
dello snapshot prima di estrarre o ripristinare i dati. Se una porta è già
occupata, o se trova directory dati esistenti, rifiuta l'operazione.

Se l'importazione fallisce, non cancellare directory per ripeterla:
conservare `.state` e `.private-import` per la diagnosi. Non esiste un
azzeramento o un ripristino automatico a ogni avvio.

## Avvio e sviluppo

Prima del primo avvio, rivedere le integrazioni presenti nella copia:
timer, regole e workflow possono contenere azioni verso sistemi esterni.
Il nuovo ambiente non deve inviare comunicazioni o ripetere operazioni
reali senza autorizzazione. La sola importazione non avvia i servizi.

Dopo aver verificato la configurazione, autorizzare esplicitamente la
ripresa dei workflow copiati:

```bash
python3 tools/workspace.py authorize-start --confirm-resume
```

Poi premere **Run**: sono inclusi i build iniziali.
La preview principale è il Documentale sulla porta 5000; l'Admin compilato
è disponibile sulla porta 4200 e sul percorso `/admin/`.

Per applicare modifiche, fermare il workflow e compilare il solo modulo
interessato:

```bash
python3 tools/workspace.py build sinergia-client-ui-doc
python3 tools/workspace.py build sinergia-client-doc
```

Oppure compilare tutti e soli i cinque moduli autorizzati:

```bash
python3 tools/workspace.py build all
```

Poi riavviare il workflow.

Le dipendenze npm non sono incluse come `node_modules`: al primo build UI
vengono installate dal lockfile. I pacchetti locali richiesti sono in
`runtime/vendor-npm`; le dipendenze Java sono binarie in `runtime/maven`.
La copia di lavoro Maven, condivisa da compilazione e KIE, è in `.state/maven`:
non dipende dal repository della home dell'altro progetto.

Il Client originale e il Client API non partono automaticamente.
Per avviarli esplicitamente, con il workflow predefinito fermo:

```bash
python3 tools/workspace.py start --legacy --client-api
```

Il Client originale usa la porta interna 5001, pubblicata come 3001.
Keycloak e Business Central non vengono avviati automaticamente.

Le sessioni e i token dell'altro progetto non sono validi nel nuovo ambiente.
I log sono privati in `.state/logs`. Per aggiornare un servizio compilato,
richiedere una nuova release dal progetto Sinergia completo: non decompilare
i JAR e non introdurre i sorgenti esclusi.

## Conservazione del pacchetto e dei dati

Conservare privatamente lo ZIP originale e la chiave separatamente.
La copia iniziale cifrata non sostituisce i backup successivi: salvare insieme
database, stato KIE e artefatti Maven pubblicati. I file runtime e i dati privati
sono esclusi da Git; lo storico del codice non è un backup di questi contenuti.
Non rendere pubblico il progetto o il pacchetto, che contiene codice e dati
applicativi riservati, anche se la parte dati è cifrata.
