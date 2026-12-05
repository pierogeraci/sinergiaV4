# Ricerca dei record collegabili (weakreference)

L'engine espone due contratti sulla rotta `/ws-impl/search/weakReference`:

- **GET**: restituisce la lista di `ItemDTO`, compatibile con il contratto precedente.
- **POST**: restituisce `{items, lastPage, searchId}`; ogni riga espone
  `itemId`, `jcrUUID`, `entityName` e `repr` multilingua, utilizzati dal Client.

Parametri query: `entityType` (entità sorgente), `propertyName` (proprietà
WEAKREFERENCE della sorgente), `charactersToSearch` (testo da cercare nel titolo).
Nel POST il testo può essere omesso e vale stringa vuota.
Header richiesti: `x-tenant-id`, `x-group-id`, `x-role-id`, `x-profile-id`,
`x-username`. La gestione dell'autenticazione a monte rimane invariata.

## Destinatari e sottotipi

La lista delle entità interrogate deriva **esclusivamente** da
`entityReferenceList` della definizione corrente della proprietà sorgente.
Un ID di configurazione storico viene risolto nella definizione corrente
attraverso il nome dell'entità.

Per ogni riferimento con `includeDescendants=true` vengono aggiunti i sottotipi
pubblicati, anche indiretti, seguendo `parentId` nelle definizioni correnti.
Un riferimento senza questo flag non espande i destinatari. Destinatari ripetuti
o sottotipi raggiungibili da più riferimenti vengono interrogati una sola volta.
Un ramo gerarchico non risolvibile o ciclico produce un errore anziché ampliare
l'ambito. Tipi in bozza non vengono aggiunti come sottotipi.

Ogni query contiene un vincolo obbligatorio su `data.entityName`, oltre alla
selezione della collection del destinatario. Il tenant seleziona il database.
Il testo cercato è un ulteriore vincolo obbligatorio su `data.title`
(CONTAINS letterale, senza interpretare il testo come espressione regolare).

## Filtri del Client e filtri tipizzati

Il body POST può essere omesso oppure contenere `filters`, `limit` e `cursor`. Non è
possibile modificare i destinatari inviando `entityList` o altri campi.
`filters` deve essere un array; `null`, oggetti al posto dell'array, operatori
sconosciuti, percorsi non validi, valori-oggetto e gruppi incompleti sono rifiutati
con HTTP 400. Sono ammessi un array radice vuoto e gruppi annidati non vuoti.
La profondità massima è 16 e ogni gruppo contiene al massimo 100 elementi.
L'intero input ha inoltre un massimo di 512 nodi (gruppi, filtri e separatori)
e 1000 valori scalari, inclusi gli elementi delle liste IN/NIN. Le espressioni
configurate e quelle inviate dal chiamante condividono anche un budget
complessivo di 512 nodi dell'espressione e 1000 valori. Suddividere i filtri in
molti gruppi piccoli non aggira questi limiti; superamenti producono HTTP 400.

Ogni filtro può essere espresso nel formato del Client:

```json
{"type":"base","rsqlPF":"status","operator":"==","rsqlSF":"active"}
```

oppure nel formato tipizzato dell'engine:

```json
{"fieldName":"data.count","operationType":"GTE","logicalCondition":"AND","value":5}
```

Operatori supportati: EQ, NE, GT, GTE, LT, LTE, IN, NIN e CONTAINS.
Le forme Client corrispondenti sono `==`, `!=`, `=gt=`, `=ge=`, `=lt=`, `=le=`,
`=in=`, `=out=`, `=*=`. EQ/NE con un array diventano IN/NIN. IN/NIN richiedono
array di valori scalari; CONTAINS richiede una stringa; i confronti ordinati
richiedono stringhe o numeri. I valori JSON conservano il proprio tipo, senza
convertire automaticamente una stringa `"true"` in booleano o `"5"` in numero.

I nomi delle proprietà senza prefisso diventano `data.<nome>`; `creationDate` e
`modificationDate` restano campi di primo livello. Le date ISO nei confronti
ordinati seguono la conversione della ricerca standard.

Gli array possono alternare operandi e separatori `"AND"`/`"OR"` e contenere
gruppi annidati. Operandi adiacenti implicano AND. AND ha precedenza su OR;
per un raggruppamento diverso usare un array annidato. Nei filtri tipizzati
`logicalCondition` può essere AND oppure OR e unisce il filtro al precedente.

```json
{
  "filters": [
    [
      {"rsqlPF":"status","operator":"==","rsqlSF":"active"},
      "OR",
      {"fieldName":"data.count","operationType":"GT","value":5}
    ],
    "AND",
    {"fieldName":"data.enabled","operationType":"EQ","value":true}
  ]
}
```

La proprietà dell'entità può contenere `filters` come **stringa JSON** nel
medesimo formato. L'engine li applica anche al GET: non occorre fidarsi del
Client perché li rimandi. Filtri configurati e filtri del chiamante sono due
espressioni indipendenti unite in AND obbligatorio, insieme a destinatario e
testo. Un OR del chiamante non può rimuovere i vincoli della configurazione.
La semantica AND/OR legacy della ricerca generale non è modificata.

La sincronizzazione conserva la stringa JSON dei weakreference e rifiuta
configurazioni non-array/malformate; il percorso engine-native le verifica
prima di eliminare i componenti già sincronizzati.

## Ricerca avanzata nel Client

Il dialogo avanzato usa `POST /ws-impl/item/search/paged` attraverso la normale
catena Client → Core → Entity → Engine, con un contesto esplicito:

```json
{
  "filters": [],
  "lookupContext": {
    "entityType": "documento",
    "propertyName": "progetto_collegato",
    "charactersToSearch": "Project",
    "filters": [
      [
        {"rsqlPF": "status", "operator": "==", "rsqlSF": "active"},
        "OR",
        {"rsqlPF": "count", "operator": "=gt=", "rsqlSF": 5}
      ]
    ]
  }
}
```

`entityType` e `propertyName` devono identificare una proprietà WEAKREFERENCE
della definizione corrente. `lookupContext` nullo, incompleto o contenente chiavi
estranee viene rifiutato con HTTP 400; `filters` interni possono essere omessi,
ma non essere null. Con il contesto presente, `entityList` e `collectionName`
non determinano l'ambito: il server li ignora e usa esattamente la risoluzione
dei destinatari, sottotipi e filtri configurati del lookup suggerito.
I filtri piatti esterni non vuoti sono rifiutati, per evitare un secondo canale
con semantica legacy.

Il Client conserva i gruppi dei filtri aggiuntivi, trasmette il testo separatamente
come vincolo obbligatorio sul titolo e non inserisce i filtri configurati nel
pannello modificabile. Gli ambiti `searchType` (miei item, team, preferiti), quando
presenti, sono ulteriori vincoli obbligatori. `sortOrder` è inoltrato alle query.
Il dialogo gestisce sia la lista completa restituita dall'engine sia il contratto
paginato con `searchId`, senza riutilizzare ricerche generiche precedenti.
Senza `lookupContext`, il comportamento della ricerca generale resta invariato.

## Autorizzazioni per record

Le policy vengono risolte nella definizione corrente del destinatario, usando
la policy del nodo di workflow corrente (ID, poi nome). Una policy non
risolvibile o senza ACE per il chiamante esclude il record. Anche per item senza
workflow, se l'entità definisce policy, si applicano le ACE di tali policy.
Solo le entità tecniche prive sia di workflow sia di policy conservano
l'accesso senza filtro policy, coerente con il comportamento storico.


## Limiti e continuazione della ricerca

`limit` è un intero positivo, predefinito a 20 e limitato a 100 suggerimenti
autorizzati complessivi, non 100 per destinatario. Valori non interi, zero e
negativi producono HTTP 400. Il Client invia il limite nel body, preservato
dalla catena Client/Core/Entity fino all'engine.

I destinatari sono ordinati per nome e ogni collection per `_id` crescente.
Le query leggono al massimo 100 record per blocco, senza conteggio completo
della collection né paginazione con offset. Ogni richiesta esamina al massimo
2000 record e invia al massimo 100 query complessive, anche quando i sottotipi
sono molti o le collection vuote. L'espansione del catalogo avviene una volta
per richiesta, con lookup dei parent condivisi fra i sottotipi.

La risposta POST mantiene `{items, lastPage, searchId}`. `searchId`, quando
`lastPage=false`, è il cursore da inviare come `cursor` nella richiesta
successiva, mantenendo sorgente, proprietà, testo e filtri. La ricerca riparte
dopo l'ultimo ID esaminato nel destinatario corrente. Il cursore non concede
accesso: configurazione, tenant e ACE vengono ricalcolati a ogni richiesta,
e un destinatario non più ammesso viene rifiutato con HTTP 400.

Le righe negate vengono saltate continuando la lettura. Se il budget finisce
prima di trovare risultati accessibili, `items` può essere vuoto o incompleto
con `lastPage=false`: **una pagina vuota non significa fine ricerca**.
Il Client segue automaticamente il cursore finché raggiunge il limite di
suggerimenti o riceve `lastPage=true`. La disiscrizione interrompe le richieste.

Quando la pagina è piena, l'engine cerca un ulteriore record autorizzato:
se lo trova, lo conserva per la pagina successiva; se esaurisce i destinatari,
restituisce `lastPage=true` anche per una pagina esattamente piena. Se finisce
il budget, restituisce prudentemente `false` e permette di proseguire.
La ricerca non è uno snapshot: modifiche concorrenti di record o configurazioni
possono cambiare le pagine successive.

Il GET conserva la lista di ItemDTO, ma accetta anche i parametri query `limit`
e `cursor`. La continuazione è esposta negli header `X-Lookup-Last-Page` e
`X-Lookup-Cursor`; il cursore manca quando la ricerca è terminata.

## Verifiche ripetibili

I test `ItemServiceWeakreferenceTest`, `LookupFiltersTest`, `LookupPagingTest` e
`WeakreferenceClientContractTest` coprono destinatari multipli, sottotipi
transitivi, ID storici, deduplicazione, filtri configurati, AND/OR, scope
obbligatorio, ACE e input invalidi. `SearchCriteriaMapperTest` controlla che la
semantica legacy resti invariata. `SyncServiceImplAssetIdempotencyTest` include
la conservazione dei filtri in sincronizzazione.
La paginazione verifica anche cataloghi con 250 sottotipi, 2300 righe negate,
destinatari sovrapposti, pagine vuote non terminali, confini esatti di blocco,
limiti anomali e cursori fuori ambito.

`ItemServiceWeakreferenceTest`, `WeakreferenceClientContractTest` e
`WeakreferenceMongoContractTest` includono il contesto avanzato, override
dell'ambito ignorati e contesti invalidi (anche null via binding JSON).
La spec Client `lookup-search-filters.util.spec.ts` verifica la conservazione
dei gruppi e dei tipi JSON e la separazione dei selettori di ambito e testo:

```sh
cd sinergia-client-ui
CHROME_BIN="$(command -v chromium)" npx ng test --watch=false \
  --browsers=ChromeHeadlessNoSandbox --ts-config=tsconfig.lookup-spec.json \
  --include='**/lookup-search-filters.util.spec.ts'
```

Per eseguire anche GET/POST attraverso Spring MVC e query Mongo reali, senza
Docker né database applicativi:

```sh
cd sinergia-engine
LOOKUP_TEST_MONGOD="$(command -v mongod)" \
  mvn -s ../maven-settings.xml -Dtest=WeakreferenceMongoContractTest test
```

Questo test avvia un MongoDB standalone con dati in una directory temporanea
e porta locale libera, poi lo arresta e rimuove i dati. Se la variabile non è
definita, il test viene saltato esplicitamente.

Il contratto Client usa Angular e RxJS reali, senza bootstrap completo dell'app:

```sh
cd sinergia-client-ui
node --test tests/lookup-pagination.regression.test.mjs
```

Verifica invio di filtri/limite/cursore, continuazione su pagine vuote o parziali,
fine ricerca, cancellazione della sottoscrizione e cursori non progressivi.

## Ricerca inversa per referenza nel Documentale

La pagina **Ricerca** del Client Documentale può trovare pratiche che
referenziano istanze di un'entità selezionata. La destinazione è scelta dal
catalogo autorizzato restituito da
`GET /clients/users/profiles/entities/reference-search/`; non è dedotta dalle
entità che appariranno nelle schede dei risultati. La scelta è facoltativa:
senza destinazione il filtro non viene inviato, con una destinazione e criteri
vuoti si cercano le pratiche collegate a qualsiasi sua istanza visibile.

I criteri sono applicati ai campi ricercabili della destinazione, non alle
pratiche. Il Client li invia nel filtro di sistema `sinergiaReferenceSearch`
con il valore `{entityName, criteria}`. Il Documentale inoltra il body di
ricerca attraverso Core ed Entity fino all'Engine; la verifica di catalogo,
tenant e autorizzazioni avviene sul server. Il filtro è un vincolo separato e
obbligatorio: non può essere annullato dal gruppo OR legacy. L'Engine considera
solo i percorsi WEAKREFERENCE dichiarati dalla configurazione corrente, inclusi
i campi strutturati, e confronta `itemId`; non usa la copia del titolo o degli
altri dati salvati nello snapshot del riferimento. Anche le pratiche restituite
devono essere visibili al chiamante. Destinazioni o pratiche duplicate non
producono righe duplicate.

Testo libero, ambito cartella, stato del workflow e criteri propri delle
pratiche restano condizioni aggiuntive. La ricerca conserva le schede per
entità, la paginazione e i conteggi: ogni scheda mostra le pratiche risultanti,
mentre sopra le schede compare il riepilogo della destinazione e dei criteri
(o «qualsiasi istanza»). Il riepilogo è solo presentazione e non sostituisce il
filtro server. Se il conteggio supera un limite configurato, la pagina invita a
restringere i criteri; gli errori non riconosciuti non vengono trattati come
limiti.

### Limiti e verifiche

La selezione delle destinazioni è limitata dall'Engine: per impostazione
predefinita al massimo 50.000 destinazioni autorizzate, 500.000 istanze
esaminate e 250.000 valori nel vincolo destinazioni-per-percorsi di riferimento.
I parametri sono configurabili con
`sinergia.engine.config.search.reference.max-targets`,
`sinergia.engine.config.search.reference.max-scanned` e
`sinergia.engine.config.search.reference.max-constraint-values`. Se si supera
un limite, ricerca e conteggio vengono rifiutati integralmente (HTTP 400), con
uno dei codici `REFERENCE_SEARCH_TOO_MANY_TARGETS`,
`REFERENCE_SEARCH_TOO_MANY_CANDIDATES` o
`REFERENCE_SEARCH_CONSTRAINT_TOO_LARGE`; non sono restituiti risultati
parziali.

I test `ReferenceTargetCriteriaTest`, `ReferenceTargetsMongoTest`,
`ReferenceReverseSearchMongoTest` e `ReferenceSearchVolumeMongoTest`
verificano validazione, permessi, riferimenti singoli/multipli/strutturati,
versioni ritirate, copie obsolete, limiti, pagine candidate vuote, conteggi,
cartelle, stato workflow e isolamento fra tenant. Il test di volume è opt-in.
Per eseguire i test Mongo dell'Engine in un ambiente locale isolato, si usa
`-Dsinergia.count.mongoUri` puntato a un MongoDB di prova; non usare URI di
produzione. Le spec Angular della pagina Ricerca e Risultati coprono il filtro,
lo stato ripristinato, le etichette e i messaggi bilingue.

### Collaudo finale del Documentale

Il 5 dicembre 2026 sono stati compilati i moduli Engine, Core, Entity e
Client Documentale e ricostruita la UI di produzione servita dalla preview.
Il flusso autenticato è stato verificato a 1400 px e a 390 px con una
destinazione temporanea e 12 pratiche collegate, identificate in modo univoco:
totale 12, righe appartenenti solo al campione e tutte raggiungibili nelle due
pagine da 10, riepilogo del criterio presente, ritorno alla ricerca con valori
ripristinati e Azzera funzionante. Tutti i record temporanei sono stati rimossi
e l'assenza verificata al termine.

Il riepilogo della referenza rientra nella larghezza mobile e tronca il testo
lungo con puntini di sospensione. Rimane un limite della pagina complessiva:
a 390 px il documento misura 559 px e richiede scorrimento orizzontale.
Inoltre, in caso di limite, il messaggio dedicato è nel riepilogo del conteggio;
la tabella conserva il proprio errore generico. Questi limiti non sono stati
corretti nel collaudo finale.

### Verifica successiva: test e build in sola lettura

Nella successiva verifica del 5 dicembre 2026 (passi 13–15 della tabella
operativa dell'utente), sono stati rieseguiti con esito positivo:

| Gruppo | Test superati |
|---|---:|
| Ricerca inversa su MongoDB reale | 11 |
| Selezione delle destinazioni su MongoDB reale | 4 |
| Catalogo delle destinazioni | 12 |
| Trasporto degli errori di limite nel Documentale | 3 |
| Spec Angular selezionate di Ricerca e Risultati | 30 |

I test MongoDB richiedono esplicitamente `-Dsinergia.count.mongoUri`:
senza questa proprietà vengono saltati, non superati. I database temporanei
dei test sono separati dai dati applicativi e rimossi al termine. Le prove
attraverso il Documentale hanno inoltre confrontato righe e conteggi con un
atteso indipendente su MongoDB, usando criteri vuoti, uno o due criteri,
zero risultati, testo libero, stato workflow e pagine da 1, 3 e 10 righe.
Permessi diversi, riferimenti strutturati e molte pagine sono coperti dai
test automatici isolati; non sono stati simulati modificando le pratiche
reali del tenant.

Sono stati ricompilati Engine, Core, Entity e Client Documentale in una
directory di verifica separata. Questo evita di sostituire i JAR aperti dalle
JVM in esecuzione; non è stato necessario riavviare i servizi né eseguire
sincronizzazioni dei dati. È stata inoltre ricostruita la UI di produzione.
Si tratta di una verifica della compilazione, non di una pubblicazione o
della sostituzione dei servizi in esecuzione con quei nuovi artefatti.

Il flusso autenticato della UI ricostruita è stato verificato a
1400 × 1000 e 390 × 844, usando esclusivamente operazioni di ricerca:
selezione di Recapiti, criteri vuoti, scheda Persone Fisiche, riepilogo,
ritorno alla ricerca, criterio sul campo Note, ripristino e Azzera.
In entrambi i formati il conteggio restituito era 5, le righe restituite
erano 5 e il totale visualizzato coincideva. Le richieste di ricerca
osservate hanno ricevuto HTTP 200; nessuna eccezione JavaScript rilevata
dal controllo automatico. L'impronta dei documenti BSON nelle collection
di destinazione e risultato (`contactDetailInstances` e
`naturalEntityInstances`), confrontata prima e dopo, è rimasta invariata.
Non sono stati creati record di prova né eseguiti salvataggi o cancellazioni.
Il normale accesso autenticato può comunque registrare sessioni e log.

Il limite mobile resta confermato: documento largo 559 px su viewport
di 390 px, contro 1400 px su desktop; il riepilogo misurato è largo
236 px in entrambi i casi. Il controllo conferma il funzionamento del
flusso, non una completa ottimizzazione responsive.

Un ulteriore limite rilevato riguarda le richieste di ricerca anonime:
non restituiscono dati, ma nel collaudo hanno ricevuto HTTP 500 anziché
401. Il comportamento è da correggere separatamente; non va interpretato
come un esito corretto del contratto HTTP di autenticazione.
