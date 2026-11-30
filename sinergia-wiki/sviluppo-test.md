# Sviluppo e test

[Indice](README.md) · [Persistenza](persistenza.md) · [Regole](manuale-regole.md)

## Conteggi esatti della ricerca: correttezza e prestazioni

I totali delle schede Ricerca e dei documenti recenti non sono stimati.
L'espansione testo libero/TAG/ASSET viene eseguita una sola volta tramite lo
stesso costruttore della lista. NORMAL/MY_ITEMS/OTHER_ITEMS/FAVORITES conservano
gli stessi filtri della lista. Lookup, filtri virtuali di cartella ed entità
fuori catalogo restano rifiutati dal conteggio ricerca.

MongoDB esegue `$match` con lo stesso mapper e conversione tipizzata della lista
(inclusi ID stringa, `endDate` e semantica legacy AND/OR), ignorando paginazione e
ordinamento del chiamante. Raggruppa poi per `data.entityName`, presenza di
`taskSummary`, ID e nome della policy del nodo. Il servizio applica a ciascun
gruppo lo stesso controllo ACE corrente della lista, non gli snapshot persistiti:
senza workflow include; con workflow risolve prima l'ID, poi il nome della policy
se l'ID non esiste più; nodo/policy/entità non risolvibili negano l'accesso.
Il totale usa `long`, con cache delle decisioni limitata alla richiesta.
`allowDiskUse` gestisce anche molte firme storiche; nessun indice viene creato.

**Vincolo:** se l'autorizzazione della lista inizia a dipendere da altri dati
per-item, estendere prima la firma del raggruppamento. Non sommare gruppi che
potrebbero avere decisioni autorizzative diverse.

### Collaudo Mongo e riproduzione della misura

`ItemCountMongoTest` usa MongoDB reale senza Docker, Spring Boot o servizi
applicativi; crea ed elimina esclusivamente database `count_test_<UUID>`.
Non utilizzare URI di produzione. Esempio con Mongo di prova sulla porta 27039:

```sh
export JAVA_HOME="$PWD/sinergia-infra/linux/cache/jdk24"
export PATH="$JAVA_HOME/bin:$PATH"
cd sinergia-engine
mvn -s ../maven-settings.xml \
  '-Dtest=ItemCountMongoTest,ItemService*Test,SearchCriteriaMapperTest,SearchMatchFieldLabelsTest' \
  '-Dsinergia.count.mongoUri=mongodb://127.0.0.1:27039/?serverSelectionTimeoutMS=3000' \
  -Dsinergia.count.benchmark=true test
```

Senza `sinergia.count.mongoUri` i test Mongo sono esplicitamente saltati:
rimangono attivi i test unitari, compreso il conteggio oltre 2³¹.
Senza `sinergia.count.benchmark=true` si eseguono le sole regressioni Mongo.

Metodo: 1.000/10.000/100.000 documenti sintetici, payload aggiuntivo di 2.048
caratteri, solo indice `_id`. Otto casi ripetuti di workflow assente/null,
policy ammessa/negata, ID ritirato con nome valido, nodo assente/vuoto e policy
non risolvibile; un documento ogni undici cancellato logicamente.
Riscaldamento e mediana di tre esecuzioni, senza filtri e con testo libero non
indicizzato; uguaglianza dei totali verificata a ogni ripetizione.
La baseline legge documenti completi a blocchi di 500 ordinati per `_id`,
con conteggio candidati disabilitato. Non ricostruisce i filtri a ogni blocco e
non chiama ACE: è una stima conservativa del costo precedente. Il nuovo percorso
include espansione e un servizio ACE simulato deterministico, senza rete.

Risultati locali: MongoDB 7.0.16 standalone, Java 24, cache WiredTiger 256 MiB,
Replit di sviluppo. **Non sono una previsione dei tempi in produzione.**

| Documenti | Testo libero | Baseline, ms | Raggruppamento, ms | Gruppi |
|---:|:---:|---:|---:|---:|
| 1.000 | no | 13 | 2 | 6 |
| 1.000 | sì | 4 | 2 | 6 |
| 10.000 | no | 186 | 10 | 6 |
| 10.000 | sì | 92 | 11 | 6 |
| 100.000 | no | 8.451 | 138 | 6 |
| 100.000 | sì | 4.189 | 138 | 6 |

Non vengono più trasferiti documenti completi né eseguiti skip sempre più
profondi per contare. Una aggregazione per entità restituisce le firme distinte
invece dei candidati. Senza indice la scansione Mongo rimane proporzionale ai
candidati; se ogni documento contiene una firma policy diversa aumentano anche
i gruppi restituiti. Non è un conteggio O(1).

### Matrice delle regressioni conteggio/lista

I test leggono tutte le pagine candidate da dieci e sommano le righe
autorizzate: una pagina parziale o vuota non è considerata la fine.
Per tutti e quattro gli ambiti Item confrontano nessun filtro, campo specifico,
testo libero, TAG, ASSET, combinazioni con vincoli obbligatori, legacy AND/OR,
zero risultati e ID stringa. Coprono workflow assente/null, nodi vuoti/mancanti,
priorità ID sul nome, ripiego sul nome per ID ritirato, entità non risolvibile,
cambio ACE fra richieste, equivalenza recenti/ricerca/pagine, filtri originali
immutati e irrilevanza della paginazione chiamante.

Non modificano archivi applicativi: il collaudo data/TAG/ASSET con documenti
di business reali rimane distinto. Come la lista esistente, il conteggio non
garantisce una fotografia transazionale tra richieste diverse quando documenti
o policy cambiano nel frattempo.

## Regressione dei riferimenti nel Client

Il collaudo browser permanente si trova in
`sinergia-client-ui/tests/browser/weakreferences.py`. Usa Playwright Python e
Chromium, il modulo di login reale e le risposte dei servizi effettivi.
Non simula risposte, non inietta token e non modifica configurazioni o record
di lavoro esistenti. Va eseguito su un ambiente di collaudo già avviato.

### Prerequisiti e matrice

Le fixture sono entità dedicate con prefisso `e2e`, create dallo script
idempotente `sinergia-client-ui/tests/browser/build_fixtures.py` (credenziali
solo da `SINERGIA_E2E_FULL_*`; non modifica entità o record di lavoro). Crea tre
destinazioni (`e2eTargetNone`, `e2eTargetDedicated` con colonne lookup,
`e2eTargetHidden` leggibile solo dall'amministratore) e quattro sorgenti
(`e2eRefSingleNone`, `e2eRefMultipleNone`, `e2eRefSingleDedicated`,
`e2eRefMultipleDedicated`). I record destinazione si creano una volta e sono
riutilizzabili: il collaudo non li elimina.

Vincoli emersi dal collaudo reale:

- un riferimento multiplo richiede i permessi `addable` e `removable` sulla
  proprietà, altrimenti l'input resta disabilitato;
- ogni modifica a un permesso pubblica una nuova versione dell'entità con un
  nuovo id: cercare sempre le entità per nome;
- le colonne lookup si leggono dalla configurazione dell'entità destinazione
  e solo se la proprietà riferisce una sola entità; con più entità il Client
  usa una configurazione generica. I casi con colonne dedicate riferiscono
  quindi solo `e2eTargetDedicated`, il record riservato non è ricercabile da
  essi (`hiddenSearchable: false`) e il controllo positivo per l'utente
  completo usa i valori privati delle colonne;
- se il riferimento multiplo non ha colonne lookup compare solo `Riferimento`.

Ogni utente esegue gli otto casi (quattro configurazioni, prima senza valori e
poi con un riferimento preesistente). Il test verifica ricerca, selezione,
salvataggio, riapertura dalla lista, conservazione del valore preesistente nei
multipli, intestazioni delle colonne, assenza di record e proprietà non
autorizzati nelle risposte e nell'interfaccia, ed errori JavaScript.

### Variabili dell'ambiente

Conservare le credenziali esclusivamente nei secret dell'ambiente:

- `SINERGIA_E2E_FULL_USER`, `SINERGIA_E2E_FULL_PASSWORD`;
- `SINERGIA_E2E_RESTRICTED_USER`, `SINERGIA_E2E_RESTRICTED_PASSWORD`.

Le impostazioni non riservate sono:

- `SINERGIA_E2E_BASE_URL`: origine del Client nell'ambiente di collaudo;
- `SINERGIA_E2E_FIXTURES`: percorso del manifest JSON delle fixture;
- `SINERGIA_E2E_CHROMIUM`: percorso facoltativo del Chromium già installato;
- `SINERGIA_E2E_ACTORS`: facoltativo, per eseguire solo `FULL` o `RESTRICTED`;
- `SINERGIA_E2E_DEBUG=1`: stampa scenario e riga dell'errore e salva
  `debug-failure.png` (senza log di chiamata né credenziali).

Il manifest ha `cases` con esattamente le quattro combinazioni. Ogni caso
contiene `name`, `tab` (scheda della sorgente), `titleLabel`, `lookupLabel`,
`multiple`, `columns` (`none` o `dedicated`), `search`, `visible`,
`preexisting`, `hidden`, `privateFields`, `privateValues` ed
`expectedHeaders`. I tre riferimenti sono `{ "id": "<ObjectId hex>", "label":
"<etichetta univoca>" }`, con `display` facoltativo quando la tabella mostra
valori di colonna invece del titolo. `expectedHeaders` elenca per `FULL` e
`RESTRICTED` le sole colonne dati (vuote per un singolo mostrato come chip).
`hiddenSearchable: false` indica che il record riservato non rientra
nell'ambito di ricerca del caso. Proprietà globali obbligatorie:
`saveResponsePattern`, `readResponsePattern`, `searchResponsePattern`
(espressioni sugli URL effettivi, specifiche degli endpoint degli item).
Facoltativi: `loginPath`, `saveButton`, `deleteButton`,
`listSearchPlaceholder`, `multipleSearchLabel`. Se mancano credenziali,
fixture o casi, il comando fallisce senza saltare nulla.

### Esecuzione e pulizia

```sh
python sinergia-client-ui/tests/browser/weakreferences.py
python -m unittest discover -s sinergia-client-ui/tests/browser -v
cd sinergia-client-ui && npm run test:weakreferences
```

Ogni caso crea una sorgente con un marcatore casuale
`sinergia-e2e-weakref-…`. La navigazione del Client è guidata dallo stato,
quindi il test usa l'interfaccia (scheda, filtro della lista per marcatore,
link della riga) e non URL diretti; i form dei multipli restano modificati e
richiedono la conferma di uscita. La pulizia nel blocco finale può eliminare solo
gli item creati dall'esecuzione corrente: l'identità viene ricavata dalla
risposta di creazione e il marcatore esatto viene ricontrollato nella form.
Non si eliminano tutti i record con un prefisso tramite una query.
Alla fine viene eseguito anche il logout tramite l'interfaccia reale:
chiudere soltanto il browser non chiude la sessione registrata dal server.
Il registro in `generated-artifacts/weakreferences/` contiene solo ID,
marcatore e percorso di riapertura, mai credenziali o risposte dei servizi.
Se la creazione ha un esito incerto, l'identità non viene indovinata: il
registro rimane per una verifica manuale. Qualunque pulizia incompleta fa
fallire il comando. Report, token, trace e screenshot del login non vengono
salvati.

Le verifiche di livello inferiore sono:

- Angular: `sinergia-lookup-extended.component.spec.ts`, selezione singola e
  multipla, duplicati, riapertura, fallback senza mutazioni della destinazione
  e colonne dedicate;
- Engine: `WeakreferenceClientContractTest` e `ItemServiceRelatedItemsTest`,
  identità, rappresentazione, propagazione del chiamante e record negati;
- Engine: `WeakreferenceSyncPathsTest`, due bootstrap consecutivi, parità del
  payload evento e aggiornamento rispetto alla definizione persistita;
- Entity: `SyncServiceImplAssetIdempotencyTest`, due sync consecutive senza
  duplicati e cambio del riferimento da multiplo a singolo.

Questi test non sostituiscono il collaudo browser autenticato: in particolare
la presenza di proprietà negate nelle risposte effettive va verificata con
le due utenze e le fixture predisposte.

Il comando Angular usa un tsconfig dedicato per evitare che errori nelle
spec non selezionate blocchino questa regressione. Il token dell'ambiente
è separato dall'entrypoint per evitare che un import dei servizi avvii
l'applicazione dentro Karma. Anche una suite Angular pulita non sostituisce
la verifica dell'assenza di errori nel browser autenticato.

## Package engine

Radice `it.csa.sinergia.engine`:

| Area | Responsabilità |
| --- | --- |
| `application.inputport` | Casi d'uso invocabili, API applicative |
| `application.outputport` | Contratti verso storage, IDM, KIE, codice e comunicazioni |
| `application.service` | Orchestrazione e TxFacade dove previste |
| `application.mapper` | Mapper inbound e contratti di trasformazione |
| `domain.model` | Modelli, value object, aggregate e oggetti di ricerca |
| `domain.service` | Invarianti, salvataggi, autorizzazioni e gestione versioni |
| `domain.exception` | Eccezioni e codici applicativi |
| `domain.event` e `domain.event.listener` | Eventi e reazioni del dominio |
| `infrastructure.rest` | Controller, request/response DTO e validazione sintattica |
| `infrastructure.persistence` | Adapter Mongo/GridFS e documenti |
| `infrastructure.mapper` | Modello→documento/sistema esterno e inverso |
| `infrastructure.workflow`, `infrastructure.jbpmn` | KIE e Business Central |
| `infrastructure.idm`, `infrastructure.codengine` | Identità e Janino |
| `infrastructure.event`, `infrastructure.exception` | Pubblicazione e conversione errori HTTP |
| `config` | Composizione bean e configurazione di sicurezza/servizi |

Il package è un criterio di organizzazione; controllare la collocazione
della specifica classe prima di scrivere import.
Config collega implementazioni dei port, mapper, adapter e servizi.
Scansione Spring e annotazioni di configurazione non devono sostituire
una composizione esplicita delle dipendenze.

## Regole di progettazione e stato reale

Obiettivo: dominio indipendente dalla tecnologia, port nell'application,
adapter senza regole di business, controller sottili.
Nel codice attuale sono presenti dipendenze ObjectId/Lombok, listener
Spring e traduzioni business negli adapter. Perciò queste sono
linee guida da applicare alle estensioni, non divieti universalmente
già soddisfatti.

Domain service valida semanticamente; DTO/controller valida formato.
Application coordina i casi d'uso; Infrastructure restituisce
oggetti/Optional/liste o errori tecnici secondo contratto.
Transazioni sulle TxFacade che implementano l'input port, dove
previste: un metodo rappresenta un caso d'uso.
Replica set è necessario per transazioni Mongo. Chiamate REST,
KIE, SMTP e GridFS non diventano atomicamente distribuibili.

## Percorsi di estensione

### Nuova funzionalità REST

1. Definire caso d'uso e invarianti, inclusi negativi e tenant.
2. Creare/estendere input port, modelli e domain service.
3. Definire request/response DTO e validazione sintattica.
4. Definire documenti di persistenza se necessari.
5. Implementare mapper inbound e outbound dedicati.
6. Esporre controller sottile che invoca l'input port.
7. Collegare bean in Config e transazione nella facade applicativa.
8. Aggiungere test sul comportamento e sugli errori.

### Nuovo componente esterno

Definire output port; implementare adapter e oggetti di dialogo
in Infrastructure; comporre in Config. Per sostituire tecnologia
riscrivere adapter e DTO tecnici preservando il port, senza
spostare client tecnologici nei servizi di dominio.
Per nuove primitive Mongo estendere il port esistente e `MongoDbAdapter`;
la scelta business della collection rimane nel caso d'uso.
Per file usare l'adapter GridFS; per configurazioni tecniche valutare
una ChangeUnit, non un bootstrap con credenziali fisse.

## Mapping

“Entity” nel contesto mapper può indicare un `*Document @Document`,
non necessariamente `SinergiaEntity`.
La formulazione corretta è **vietato il mapping diretto privo di
mapper dedicato**, non vietata la conversione DTO↔dominio in sé.

`InputObj2DomainObjMapper<T,U>` espone andata e ritorno inbound;
`DomainObj2OutputObjMapper<T,U>` espone andata e ritorno verso documento,
Keycloak, KIE o output DTO. Il codice attuale colloca contratti e
implementazioni in più aree; verificare import invece di imporre
la descrizione teorica di un dominio puro.

Aggiornamento tipico: DTO completo→dominio→regole→output object→audit→save.
Non presumere che tutti i DTO update siano patch o tutti sostituzioni
integrali: primitive Mongo parziali e merge Item sono contratti distinti.
Audit: preservare creazione; aggiornare modifica; cancellazione secondo
percorso. Campi spesso `creationUser`, `creationDate`, `modificationUser`,
`modificationDate`, `cancellationUser`, `cancellationDate`, ma documenti
base possono usare nomi differenti.

Ai confini JSON ObjectId deve essere hex completo. Jackson può
serializzarlo come oggetto timestamp/data se il mapper non lo converte.
Collezioni opzionali possono essere null; non dereferenziarle.
Ogni append di header deve escludere sia null sia undefined.

## Error handling

`CommonExceptionHandler`, `@ControllerAdvice`, traduce:

| Eccezione | HTTP | Payload attuale |
| --- | --- | --- |
| ResourceNotFoundBusinessException | 404 | Stringa errorCode |
| BusinessRuleViolationException | 409 | Stringa errorCode |
| AuthorizationDeniedException | 403 | Codice forbidden |
| TechnicalException | 500 | Stringa errorCode |
| IllegalArgumentException | 400 | Messaggio |
| MethodArgumentNotValidException | 400 | Mappa campo→messaggio |
| Exception non specificata | 500 | Codice internal server error |
| ItemValidationException | 400 | Messaggi della validazione secondo handler dedicato |

Codici in `BusinessExceptionErrorCode`, usati dal frontend per i18n.
Non inventare il valore letterale di una costante dal suo nome.
I microservizi possono reincapsulare il JSON come stringa in `message`:
il Client deve estrarre il messaggio utile senza mostrare stack
o nascondere l'errore. ServletRequest/Response non vanno serializzati
nel log aspect; su JDK modulari la riflessione Gson può causare
InaccessibleObjectException.

## Strategia di test

Le specifiche architetturali richiedono verifiche di integrazione
reali su servizi, adapter, mapping, sicurezza, persistenza e
workflow, usando componenti esterni simulati ma protocolli reali.
I sorgenti contengono anche test unitari, Mockito, test controller
e script Python/browser. Non è corretto dire “non esistono test
unitari” o “ogni servizio è già coperto”: sono obiettivi, non misure.

| Base | Uso descritto |
| --- | --- |
| TestContainersManager | Contesto Spring, MongoDB, Keycloak con import realm e stub jBPM |
| TestContainersManagerLight | Setup ridotto per test che non richiedono intero IDM/workflow |
| TestContainersManagerRS | MongoDB replica set, verifica PRIMARY, Keycloak e server jBPM simulato |

Per transazioni usare RS: avviare Mongo con replSet, eseguire initiate,
attendere PRIMARY via driver prima delle assertion; non basta una
porta aperta. WireMock simula KIE/Business Central nei test dove
previsto; realm import Keycloak prepara identità per il test.
Le caratteristiche effettive dipendono dalla classe corrente:
leggere setup/teardown e riuso container, non avviare tutte le basi
indiscriminatamente.

Su workstation con Docker autorizzato:

```bash
cd sinergia-engine
mvn test
```

**Comando non eseguito in questa riscrittura**. Su Replit non
usare Docker/Testcontainers come workaround automatico;
scegliere test senza container o un ambiente esterno adatto.
Se Maven settings sono necessari, specificare il file verificato
per quell'ambiente. Installare la libreria condivisa prima dei consumatori.
L'engine nel workspace usa JDK24; le sorgenti infrastrutturali che
citano Java 8 non sono istruzioni per compilarlo.

### Ambiti minimi

- CRUD, assenza, duplicati, metadati e mapper round-trip.
- Ereditarietà, versionamento, relazioni e ID ritirati.
- Tenant/thread isolation e ripristino contesto su errore.
- Policy/ACE positive e negative, profili disabilitati/altrui.
- Search logica mista, gruppi OR, vincoli obbligatori e paging/count.
- GridFS upload, nuova versione, soft/hard delete, thumbnail e restore.
- Janino compile/run, ritorni invalidi e SDK test read-only.
- KIE avvio/task/completamento/errori semantici e retry.
- Eventi persistenza/publicazione, listener e failure.
- Notifiche, cataloghi e storico con engine non disponibile.

Frontend: build non prova rendering; browser reale necessario per
CSS, modali, albero lazy e filtri. Errori di template possono fermare
change detection e svuotare aree non correlate.
Test sintetici curl con header/DTO errati possono produrre falsi
negativi. Testa regola non prova associazione all'entità o side effect.
Conservare i casi negativi nelle rinomine e nel refactoring.

### Criterio di consegna

Registrare comando, ambiente, prerequisiti, esito e limiti.
Una verifica statica non si presenta come test live; una prova
precedente non si presenta come rieseguita. Collaudo applicativo
e deployment sono attività separate da questa documentazione.

## Misura pagina Cartelle (29/11/2026, dati Rocky importati)

Ambiente: Replit, client-doc → core → entity → engine, utente E2E, 16 radici e 60 nodi visitati.

| Chiamata | Prima | Dopo |
|---|---|---|
| Elenco radici (`rootsAll`) | 8,8–9,2 s | circa 1,0 s |
| Figli con conteggi | 5 s | circa 1,15 s |
| Selezione cartella (4 chiamate parallele) | 5,6 s | circa 1,4 s |

Interventi: indice `latestVersion_endDate_idx` sulle definizioni (creato all'avvio dell'engine e in `init-sinergia-engine.js`), lettura delle definizioni con proiezione su nome e flag, prime pagine di radici e figli richieste in parallelo nel client-doc (stessa regola di fine elenco).

Equivalenza: le risposte di `rootsAll`, `childrenWithCounts` e `breadcrumb` per 60 cartelle sono identiche byte per byte prima e dopo. Test unitari client-doc: 37 su 37 superati. `ItemCountMongoTest` compila ma non è stato eseguito: la JVM dei test termina senza esito in questo ambiente.

### Seconda fase (30/11/2026)

Misura con `python3 scripts/measure-folders.py --out DOPO.json --compare PRIMA.json`
(credenziali E2E da variabili d'ambiente), confronto con le risposte salvate dopo la
prima fase: **0 differenze** su radici, figli con conteggi, breadcrumb e opzioni di
creazione delle 5 cartelle più popolate, ripetuto 5 volte.

| Chiamata | Dopo la prima fase | Dopo la seconda |
|---|---|---|
| Elenco radici (`rootsAll`) | 1,17 s | 1,02–1,12 s (2,3 s alla prima chiamata dopo il riavvio dell'engine) |
| Figli della cartella più popolata | 1,18 s | 0,9–1,0 s |
| Altri figli, breadcrumb, opzioni di creazione | 0,2–0,6 s | 0,04–0,35 s |

Interventi:

- **Engine.** Mappa cartella/non cartella delle entità in cache per tenant. La cache è
  scartata a ogni scrittura sulla collection delle definizioni che passa dall'engine
  (entità aggiunta, salvata, sincronizzata, cambiata di stato o cancellata dall'Admin),
  anche a fine transazione; le scritture esterne all'engine (script di import, altre
  istanze) sono coperte da una scadenza di 10 s. Le ricerche dei figli interrogano solo
  le collection che contengono almeno un figlio, ricadendo su tutte se la verifica
  fallisce. Le pagine di radici e figli indicano se esistono altre pagine (`hasMore`),
  attraverso engine → entity → core.
- **Client-doc.** Le radici di tutte le entità sono lette a blocchi in parallelo e ogni
  entità si ferma quando il core segnala la fine dell'elenco: niente più pagine vuote.
- **Interfaccia.** Configurazioni delle entità dell'albero in una sola richiesta. Al
  ritorno sulla pagina l'albero appare subito dalle radici già lette e si rilegge in
  background; i figli si rileggono sempre. Dopo crea, sposta, togli e cancella la cache
  dei figli è svuotata. Tornando alla scheda del Client da un'altra scheda o finestra
  (per esempio l'Admin) dopo almeno 2 s, si rileggono configurazioni, azioni di
  creazione, radici, figli delle cartelle aperte e contenuto della cartella selezionata,
  senza richiudere l'albero.

Il resto del tempo di `rootsAll` (circa 0,4 s) è il catalogo delle entità del core, che
interroga lo user-manager una volta per entità in sequenza; non è stato modificato.

Test: engine `HierarchyEntityInfoCacheTest` 4 su 4 (cache riusata, scartata dopo una
scrittura sulle definizioni, non toccata da scritture su altre collection, scartata dopo
il commit di una transazione); spec della pagina Cartelle 37 su 37 (incluse le nuove
spec di rilettura dell'albero e di ritorno sulla pagina); client-doc 61 su 62, l'unico
errore è `UserLoginServiceTest`, che richiede Docker (non disponibile su Replit). Le
modifiche reali da Admin e Client (nuova entità cartella, cartella creata, spostata o
cancellata) non sono state eseguite sui dati: il comportamento è coperto dai test
unitari indicati.
