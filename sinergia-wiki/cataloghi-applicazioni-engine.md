# Cataloghi e applicazioni sul nuovo engine

[Indice](README.md) · [Componenti](componenti.md)

Verifica di questa edizione: statica. Gli esiti riportati in Collaudo
appartengono alla verifica precedente, non rieseguita nella riscrittura.

## Configurazione di rete

La destinazione delle chiamate framework è una proprietà dell'ambiente, non
dell'organizzazione: `SINERGIA_ENGINE_API_URL`, URL assoluto HTTP(S) terminante
in `/ws-impl`. L'esempio locale è `http://localhost:8085/ws-impl`;
non dimostra che un servizio sia attualmente avviato.
In altri ambienti impostare host, protocollo e porta effettivi.

Il resolver condiviso conserva HTTPS, normalizza lo slash finale e rifiuta URL
mancanti, credenziali nell'URL, query, frammenti e percorsi legacy.
Non esiste fallback automatico al database o a localhost.
Il bootstrap dei workflow richiede esplicitamente questa variabile.

Il seed del Configurator non inserisce più la destinazione legacy.
`sinergia-configurator/src/main/resources/db/install/upgrade-engine-endpoint.sql`
corregge, in modo esplicito e ripetibile, solo la vecchia destinazione locale
nota. Eseguirlo soltanto sulla nuova installazione.
La porta 8081 di Business Central non va rinominata o reindirizzata.

## Identità e visibilità

I cataloghi `/entitiesCustomList/profile` e `/entities/searchable/profile`
richiedono un JWT valido. Tenant, appartenenza del profilo e stato
utente/profilo/ruolo vengono verificati dall'engine sui record correnti.
Ruolo e gruppo per le ACE vengono derivati dal profilo, non dagli header client.
Il filtro dei default locali è escluso da questi percorsi.

Il catalogo dei tab e quello ricercabile restano distinti. I controlli già
esistenti di pubblicazione, catalogo, ricercabilità e ACE restano applicati.
Il Core continua a intersecare i tab configurati dell'app con il catalogo visibile.
Le definizioni SQL delle applicazioni mantengono l'associazione organizzazione/ruolo.

Le preferenze Client non richiedono uno specchio SQL del profilo:
`client_app_preference` usa tenant, ID profilo engine e ID applicazione.
Conserva app predefinita, ultima apertura e nomi dei tab personali. I tab
temporaneamente non visibili non vengono cancellati dalla configurazione.
L'app viene autorizzata tramite il ruolo verificato anche prima delle scritture.
Le preferenze legacy restano conservate, senza riassegnazione automatica.

## Installazione esplicita

Lo schema autorevole dello user-manager include `client-app-preferences.sql`.
Su un database nuovo già installato, eseguire esplicitamente questo file con
`psql -v ON_ERROR_STOP=1 -f .../client-app-preferences.sql`.
Non sono state abilitate migrazioni automatiche né modificati i vecchi database.

## Client ed errori

Un errore di catalogo o applicazioni termina il blocco di caricamento, mostra
un messaggio con pulsante Riprova e rimuove il relativo catalogo precedente.
Una risposta vuota valida non viene confusa con un errore.

## Collaudo

Caricare prima il runtime della nuova installazione, con la variabile engine.

- `scripts/test-catalog-engine.py`: cataloghi, JWT mancante/non valido,
  tenant/profilo contraffatti, neutralizzazione degli header ruolo/gruppo,
  due app temporanee, cambio app, preferenze senza profilo SQL, intersezione
  dei tab con il catalogo e pulizia dei fixture.
- `scripts/test-catalog-browser.py`: errore HTTP simulato, fine dello spinner,
  riprova, caricamento applicazioni e interazioni reali senza click forzati.
- `scripts/test-notification-identity.py` e `scripts/test-notification-browser.py`:
  regressione delle notifiche dopo la centralizzazione della destinazione.
- Test Java del resolver URL e dei servizi interessati; controllo TypeScript.
- Installer SQL autorevole eseguito su un database temporaneo vuoto: verificati
  destinazione `/ws-impl` e schema delle preferenze, poi rimosso il database di prova.

Il successivo intervento sullo [storico delle attività](storico-attivita.md)
ha risolto anche il 500 su `/clients/users/profiles/histories/paged/`.