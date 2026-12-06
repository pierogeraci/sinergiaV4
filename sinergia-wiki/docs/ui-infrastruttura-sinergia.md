# UI e infrastruttura Sinergia — passo 9

## Rinomina coordinata

Le directory applicative sono ora `sinergia-*`, comprese entrambe le UI,
l'engine, l'infrastruttura e la wiki. `communicator` e `log-manager` mantengono
i loro nomi. Comandi e riferimenti sono stati aggiornati prima dello spostamento.

Nelle UI sono allineati tipi/import TypeScript, componenti, template dei form,
confronti e filtri, chiavi delle traduzioni, selettori CSS, SCSS e percorsi asset.
Le definizioni e i valori persistiti continuano a provenire dai database nuovi:
non è introdotto un adattatore per i vecchi snapshot.

La grafica con il nome precedente non è resa nuova semplicemente rinominando
i file: le UI usano una scritta SVG testuale Sinergia e gli asset/backup
precedenti sono esclusi dalle build. Attribuzioni legali e domini esterni senza
destinazione approvata non vengono inventati. Le API usano percorsi relativi.

## Avvio Replit

Il workflow `infrastructure` compila e serve Admin su 5000 e Client su 4200.
Il server condiviso `sinergia-infra/scripts/serve-ui.js` gestisce:

- SPA fallback solo per le route, non per asset mancanti;
- `/api`, `/public`, `/ws-impl`, `/local-auth` verso l'engine;
- `/sinergia-client` verso il servizio Client;
- `/identity` verso Keycloak, eliminando il prefisso nel proxy.

I target si configurano tramite `SINERGIA_ADMIN_API_TARGET`,
`SINERGIA_CLIENT_API_TARGET` e `SINERGIA_IDENTITY_TARGET`. Le configurazioni
Angular di sviluppo mantengono i proxy corrispondenti.

Le UI possono avviarsi senza i database, ma **non possono autenticare o
eseguire operazioni applicative finché il nuovo backend non è avviato**.
Un backend assente produce 502, non una pagina HTML spacciata per risposta API.

## Configurazione esplicita dei database nuovi

I workflow backend e i launcher shell caricano un file indicato dalla variabile
`SINERGIA_RUNTIME_CONFIG`. Il file deve contenere:

- `SINERGIA_FRESH_INSTALLATION=1`;
- `PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER`;
- `POSTGRES_URI` e `SPRING_DATA_MONGODB_URI`;
- `JAVA_HOME_JDK24` per l'engine;
- `SINERGIA_TENANT` per l'inizializzazione dei database.

Sono connessioni da scegliere **solo dopo avere predisposto istanze nuove**.
Il marker è una conferma dell'operatore, non una prova automatica che un server
sia vuoto. Gli installer PostgreSQL/Mongo controllano invece l'effettiva
assenza di dati e rifiutano i database popolati.
Gestire password e altre credenziali attraverso la configurazione sicura
dell'ambiente, senza inserirle nella documentazione o nel repository.

`SINERGIA_INFRA_START_SCRIPT`, se fornito, indica il launcher dell'infrastruttura
nuova predisposta dall'operatore. In alternativa avviare i servizi separatamente
e usare `start-local.sh --no-infra`. Non viene più avviato implicitamente un
database nelle vecchie directory sotto `/home/runner/services`.

Il bootstrap Replit installa gli strumenti e crea un wrapper che richiama lo
script del repository, invece di copiarne il contenuto con percorsi relativi
non più validi. Non esiste più l'auto-restore dei vecchi snapshot.

## Windows

I percorsi e i nomi di build/JAR sono aggiornati. Gli avvii UI usano lo stesso
server Node con proxy, al posto del precedente proxy verso la stessa UI.
Il runtime viene caricato da `SINERGIA_RUNTIME_CONFIG_BAT`, con marker e
connessioni esplicite. Per KIE e Keycloak sono richiesti rispettivamente
`SINERGIA_KIE_BASE` e `SINERGIA_KEYCLOAK_HOME`, riferiti a installazioni nuove.

`db-init.bat` e `local/db-init.sh` richiamano SQL e initializer Mongo autorevoli.
PostgreSQL e Mongo non formano una transazione comune: se il secondo fallisce,
il primo resta inizializzato; non si eseguono reset o restore automatici.
Il vecchio `restore-db.bat` è bloccato nel percorso di nuova installazione.

## Verifica e limiti

- Build production di entrambe le UI.
- Controllo dei contratti: 1.630 file e cinque prefissi API Admin corrispondenti
  ai controller backend.
- TOML `.replit` valido e comandi aggiornati; controlli sintattici shell/Node.
- Rifiuto dell'avvio backend senza configurazione esplicita.
- Schermate di login Admin/Client verificate nel browser.
- Test HTTP separati per inoltro metodo, percorso, query e corpo delle richieste,
  asset, 404 e route SPA.

Non sono stati eseguiti gli script Windows su Windows né i flussi autenticati
contro un intero stack nuovo. I backend rinominati non sono stati avviati sui
database precedenti. Gli snapshot sono rimasti invariati e non sono stati usati.