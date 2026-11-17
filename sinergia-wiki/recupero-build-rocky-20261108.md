# Recupero delle funzionalità della build Rocky dell'8 novembre 2026

## Riferimento verificato

- Archivio originale: `sinergia-infra/linux/out/aggiornamento-rocky-20261108-2152/sinergia-rocky-aggiornamento.zip`.
- SHA-256 verificato: `2d29c6d44f7e1c5be732a652446bfb9a56f3f53d1ba459b7fadb84f319d97e46`.
- Il descrittore `update.json` riporta `builtUtc: 2026-11-08T21:55:46.148925+00:00`.
- Versione dei sorgenti recuperata dalla cronologia: `207f0016518f5718325d9cf5be1e42371f00b9a1`.
- Base di confronto dei contenuti precedenti: `b7cd60dd`.

Il pacchetto contiene binari e UI compilate, non una copia completa dei sorgenti.
Il recupero usa i sorgenti storici immediatamente precedenti alla compilazione:
non decompila i JAR e non sostituisce i sorgenti con i bundle JavaScript.

## Ambito recuperato

Sono stati recuperati 90 file tra applicazione, strumenti e documentazione:

- Scheda Documentale con anteprima affiancata, metadati del documento principale,
  tab di dettaglio, documenti/collegamenti e storia.
- Modalità esplicita lettura/modifica e relativi pulsanti, mantenendo separati i
  permessi della copia visualizzata da quelli usati dalle azioni.
- Navigazione tra i record dell'elenco di provenienza.
- Selezione del documento principale e relativo percorso HTTP attraverso Client
  Documentale, Core, Entity ed Engine.
- Condivisioni del singolo item in lettura o modifica, conservazione server-side
  dei relativi dati e visibilità dei record condivisi nei conteggi.
- Visualizzazione degli assegnatari del workflow.
- Aggiornamenti a note, allegati, storia, diagramma, notifiche e impostazioni.
- Stili Documentale, pulsanti di creazione e budget di compilazione.
- Supporto del Client Documentale negli strumenti di build, installazione e
  aggiornamento Rocky.
- Documentazione del design system e delle procedure di aggiornamento.

Gli altri moduli sono stati confrontati: non risultano differenze funzionali
tra la versione di riferimento e quella corrente per Admin UI, libreria comune,
API esterna, User Manager, Configurator, Communicator e Log Manager.

## Correzioni successive conservate

Non sono stati riportati indietro:

- La gestione delle relazioni workflow verso versioni ritirate dell'entità e
  il relativo test di regressione.
- Gli stili successivi della login del Client Documentale.
- La configurazione runtime attuale e le regole di avvio dei database.

Non sono stati recuperati output generati del sandbox, cache, riferimenti Git LFS
a vecchi archivi, né la rimozione di documentazione storica non necessaria alle
funzionalità applicative.

L'archivio originale non viene modificato. Non vengono installati aggiornamenti
sul server Rocky né ripristinati database o dati dell'applicazione.

## Verifiche

- Checksum dell'archivio corrispondente al file `.sha256` originale.
- Confronto byte per byte dei 90 file recuperati con i sorgenti storici.
- Confronto delle correzioni successive conservate con la versione antecedente
  al recupero.
- Compilazione Angular di sviluppo completata.
- Compilazione Angular di produzione completata in una directory separata
  (`generated-artifacts/recovery-production-ui`), senza sostituire la preview.
- Engine: 396 test eseguiti, nessun errore, 4 saltati (392 superati).
- Client Documentale: 19 test superati; Core: 16; Entity: 46.
- Strumenti di aggiornamento Rocky: 30 test superati; server statico UI: 3.
- Totale: 506 test superati e 4 saltati. I test che avviano Testcontainers non
  sono eseguibili nell'ambiente e sono esclusi dalla verifica unit.
- Aggiunti sei test sulle condivisioni server-owned. Aggiornate due fixture dei
  test preesistenti ai contratti recuperati: query separata dei conteggi condivisi
  e campo `status` del workflow. Le asserzioni sui conteggi originali restano.
- Tutte le porte applicative attese risultano aperte dopo il riavvio: UI,
  Client Documentale, Engine, Core, Entity, User Manager, Configurator,
  Communicator, Log Manager, API e KIE.
- La pagina pubblica di login è stata verificata tramite screenshot.

La compilazione della UI non equivale a un collaudo autenticato di tutte le
funzionalità. La scheda autenticata non è stata verificata visivamente durante
questo recupero. I test di Entity richiedono il JDK recente per l'uso di API Java
recenti nelle fixture; il suo JAR applicativo è stato impacchettato con JDK 11.
