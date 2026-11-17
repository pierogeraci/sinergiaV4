# Prova di compatibilità dell'editor BPMN (Fase 0)

Esito della prova eseguita il 25 ottobre 2026 sull'ambiente Replit per decidere se
incorporare nell'Admin l'editor `@kie-tools/kie-editors-standalone`. La prova non ha
modificato il codice dell'Admin né dei microservizi: gli strumenti stanno in
`docs/prova-editor-bpmn/` e i risultati generati in `docs/prova-editor-bpmn/out/`
(escluso da Git).

## Decisione

Si adotta **`@kie-tools/kie-editors-standalone` 10.1.0**, servito come asset statico
dell'Admin e caricato in una pagina dedicata. La versione 0.32.0 non è un ripiego
utile: usa lo stesso marshaller e produce un BPMN identico byte per byte, quindi
ha gli stessi difetti.

L'adozione è condizionata a quattro controlli lato server, prima di ogni
pubblicazione su KIE:

1. normalizzare il flusso di default dei gateway (`drools:dg`);
2. eliminare le definizioni `<error>` duplicate;
3. rifiutare gli elementi fuori dalla lista ammessa (vedi [Elementi ammessi](#elementi-ammessi));
4. considerare riuscita una pubblicazione solo dopo container `STARTED` e un avvio
   di prova reale, perché un deploy con esito `SUCCESS` non garantisce che il
   processo parta.

La [persistenza delle istanze KIE](persistenza-kie.md) è stata risolta su Replit;
resta aperta per l'installazione Rocky.

## Cosa è stato provato

| Verifica | Strumento | Esito |
|----------|-----------|-------|
| Apertura dell'editor, `setContent`/`getContent`/`validate`/`getPreview` | `editor_driver.py` + `harness.html` (Chromium headless) | Apertura in 5–6 s; `validate` sempre vuoto |
| Round-trip e confronto semantico | `confronta_bpmn.py` | Secondo passaggio identico al primo; differenze solo al primo passaggio, elencate sotto |
| Processo nuovo con tutti gli elementi richiesti | `fixtures/prova-completa.bpmn2` | Eseguito su KIE dopo il passaggio nell'editor |
| KJAR costruito a mano con l'SVG di `getPreview()` | `kie_prova.py` | Deploy `STARTED`, immagine SVG servita da KIE, entrambi i percorsi completati |
| Elementi e handler eseguiti davvero da KIE | `whitelist_kie.py` | Vedi [Elementi ammessi](#elementi-ammessi) |
| Riavvio dell'infrastruttura | riavvio del workflow `infrastructure` | Container ricreati, istanze perse (con H2; risolto poi su Replit, vedi [Persistenza delle istanze KIE](persistenza-kie.md)) |
| Caricamento dall'Admin statico (`serve-ui.js`) e da `ng serve` | `ui_serve_check.py` | Funziona in entrambi i casi, anche sotto `/admin/` |

Il processo di prova `sinergia.ProvaCompleta` contiene: script task, user task con
attore `#{responsabile}` e mapping dati in ingresso e in uscita, timer di bordo sul
task, gateway esclusivo con condizione Java e flusso di default, sottoprocesso
embedded, timer intermedio, attesa di segnale, sottoprocesso che termina con
errore catturato da un evento di bordo, end terminate.

![Anteprima SVG generata dall'editor per il processo di prova](assets/prova-editor-bpmn-anteprima.svg)

## Differenze introdotte dall'editor

L'editor riscrive il BPMN al primo salvataggio. Dal secondo passaggio in poi il
contenuto resta stabile.

| Differenza | Effetto su KIE | Mitigazione |
|------------|----------------|-------------|
| Il `default` standard del gateway viene perso se manca l'attributo `drools:dg` | Deploy **fallito**: "Split does not have a constraint" (anche un ramo non di default senza condizione lo fa fallire, con o senza default) | Prima di salvare, ricavare `drools:dg` dal `default` (o viceversa) e rifiutare gateway esclusivi senza default né condizione su ogni ramo |
| Gli id dei segnali diventano un hash; il nome resta | Nessuno: KIE segnala per nome | Usare sempre il nome del segnale nelle API e nelle regole |
| `cancelActivity` diventa `drools:boundaryca` | Nessuno | — |
| Aggiunti `TaskName` e `Skippable` agli user task | Nessuno: il nome del task resta quello originale | — |
| `<error>` duplicato con lo stesso id | Tollerato da KIE 7.74 | Eliminare i duplicati prima del deploy, per non dipendere dalla tolleranza del parser |

### Normalizzazione dei gateway ed errori duplicati

Implementata nell'engine la normalizzazione server (`BpmnGatewayNormalizer`):

* all'apertura, alla creazione e al salvataggio della bozza, se il gateway ha solo
  `default` viene aggiunto `drools:dg`; se ha solo `drools:dg` viene ricavato
  `default` (anche con il formato `nome : id`);
* definizioni `<error>` con lo stesso id e lo stesso contenuto vengono ridotte a
  una, senza rimuovere i riferimenti `errorRef`;
* definizioni con lo stesso id ma contenuto diverso sono conservate e registrate
  come problema `ERROR_DEFINITION_CONFLICT`: il server non sceglie quale
  significato mantenere;
* gateway con default non valido, attributi di default discordanti o rami
  condizionati mancanti sono esposti come problemi strutturati; il salvataggio
  non è bloccato. La pubblicazione rifiuta invece ogni problema con severità
  `ERROR` (vedi [Pubblicazione verificata](#pubblicazione-verificata-engine)).

I problemi hanno un codice stabile, un id dell'elemento e parametri: l'Admin
potrà tradurli senza ricevere messaggi localizzati dal server.

Il percorso confrontato in modo semantico è quello che KIE esegue: processo,
variabili, nodi, flussi, condizioni, script, timer, segnali, assegnazioni e
mapping. Id generati, ordine degli elementi e grafica non vengono confrontati.

## Esecuzione su KIE Server

KIE Server di prova: WildFly 26.1.3 sulla porta 18180, motore jBPM 7.74.

* Il KJAR contiene solo `kmodule.xml`, POM, il BPMN e l'SVG. Senza `kbase.cache`
  KIE compila il BPMN al deploy (0,2 s per il processo di prova).
* Il BPMN riscritto dall'editor si è pubblicato con 20 nodi e gli stessi
  `uniqueId` della versione scritta a mano.
* L'immagine del processo (`/containers/{id}/images/processes/{pid}`) restituisce
  l'SVG di `getPreview()`. Il BPMN scritto a mano, senza SVG, non ha immagine.
* Percorso approvato: task completato, sottoprocesso e timer di 2 s, esito
  `ARCHIVIATO`. Percorso alternativo: segnale `Riapri`, errore catturato, esito
  `ERRORE_GESTITO`. Entrambe le istanze sono terminate.
* Regola jBPM emersa: un sottoprocesso embedded deve avere un flusso uscente
  normale anche quando termina sempre con un errore. Senza, il deploy fallisce.
* Ogni versione pubblicata ha un proprio container e una versione Maven mai
  sovrascritta.

Le API REST di KIE possono rispondere HTTP 200/201 anche quando l'operazione non
è riuscita: lo stato va riletto dal catalogo dei container e dalle istanze.

## Elementi ammessi

Con la configurazione di default del KIE Server, senza deployment descriptor nel
KJAR, il deploy riesce sempre, ma l'avvio dell'istanza fallisce (HTTP 500 "Could
not find work item handler") quando il processo contiene un elemento senza handler.

| Elemento | Senza descriptor | Con descriptor nel KJAR |
|----------|------------------|-------------------------|
| Script task, user task, gateway esclusivo, sottoprocesso embedded, timer, segnale (attesa e invio), errore, terminate | Funziona | — |
| Gateway parallelo | Funziona | — |
| Sottoprocesso multi-istanza | Funziona | — |
| Business rule task (DRL) | Funziona | — |
| Call activity | Funziona | — |
| Task personalizzato Log | Avvio fallito | Funziona |
| Task personalizzato Rest | Avvio fallito | Funziona |
| Service task Java | Avvio fallito | Handler registrato e invocato |
| Task personalizzati Email e WebService | Avvio fallito | Non provati |
| Send task, invio di messaggio, receive task | Avvio fallito | Non provati |

Gli handler si abilitano per singolo KJAR con
`META-INF/kie-deployment-descriptor.xml`, senza toccare il server.

Lista proposta per la prima versione: solo gli elementi della riga "Funziona"
senza descriptor. Gli altri vanno rifiutati dal server prima del deploy.

### Controllo lato server (`BpmnElementPolicy`)

Il controllo è per tipo di elemento, non per nome del task: i task personalizzati
(Log, Rest, Email, WebService) escono dall'editor come `task` con `drools:taskName`.
Sono rifiutati con `UNSUPPORTED_ELEMENT` (parametri `type` ed eventualmente `taskName`):
`task`, `serviceTask`, `sendTask`, `receiveTask`, `manualTask`, `adHocSubProcess`,
`transaction`, gateway inclusivo, basato su eventi e complesso. Altre prove su KIE:
`task` semplice e gateway inclusivo falliscono già al deploy; l'evento intermedio senza
definizione (none) funziona ed è ammesso.

Definizioni di evento ammesse: timer, segnale, errore, terminate. Le altre (messaggio,
condizionale, compensazione, escalation, link, annullamento) danno
`UNSUPPORTED_EVENT_DEFINITION` sull'evento che le contiene. Cicli: solo il
multi-istanza sul sottoprocesso; altri cicli danno `UNSUPPORTED_LOOP`.
`META-INF/kie-deployment-descriptor.xml` nel pacchetto dà `UNSUPPORTED_PACKAGE_FILE`
(`checkPackageEntries`, da usare nella costruzione del KJAR). Gli elementi non
ammessi non vengono mai modificati né rimossi.

### Assegnatari, sottoprocessi e pacchetto KJAR

Il controllo segnala `USER_TASK_WITHOUT_ACTOR_GROUP` con severità `WARNING`
quando uno user task non dichiara assegnatari o gruppi: la bozza resta valida e
può essere costruita, ma il richiamo alla revisione umana va controllato prima
della pubblicazione. È il caso di `approval-process.bpmn2`, il cui task resta
`Created` senza un assegnatario.

Un sottoprocesso embedded senza un `sequenceFlow` uscente nello scope padre dà
`SUBPROCESS_WITHOUT_OUTGOING_FLOW` con severità `ERROR`. I sottoprocessi attivati
da evento (`triggeredByEvent=true`) non richiedono un flusso uscente.

`BpmnKjarBuilder` replica in Java il layout di `build_kjar` in
`docs/prova-editor-bpmn/kie_prova.py`: `kmodule.xml`, POM e `pom.properties`
Maven, BPMN nel package dichiarato e SVG facoltativo. Ordina le entry e assegna
timestamp ZIP fissi, così input e coordinate identici producono gli stessi byte.
Rifiuta coordinate non sicure, BPMN con errori di validazione e diagrammi con
zero o più di un processo. Gli avvisi restano nel risultato.

Le issue vengono persistite con severità (`WARNING` o `ERROR`) e parametri
stabili. Installazione nel repository Maven e pubblicazione su KIE sono descritte in
[Pubblicazione verificata](#pubblicazione-verificata-engine).

Gli script task, i task Rest e i service task eseguono codice o chiamate di rete
dal server KIE. La pubblicazione dei processi deve restare riservata agli
amministratori.

## Persistenza delle istanze KIE

Durante la prova, dopo il riavvio del workflow `infrastructure`, i container
venivano ricreati (sono registrati in `sinergia-replit.xml`). Le istanze di
processo invece andavano perse e la numerazione ripartiva da 1, perché KIE usava
`ExampleDS`, cioè H2 in memoria.

**Risolto su Replit il 25/10/2026:** KIE ora usa PostgreSQL (`sinergia_jbpm`) e il
collaudo con riavvio ha conservato istanze, task, timer e numerazione. Vedi
[Persistenza delle istanze KIE](persistenza-kie.md). L'installazione Rocky non è
stata modificata: dal codice di `sinergia-infra/linux/install.py` risulta che usa
ancora H2 in memoria, ma questo non è stato provato sul server.

## Caricamento nell'Admin

| Aspetto | `serve-ui.js` (build statica) | `ng serve` |
|---------|-------------------------------|------------|
| Asset dell'editor (`index.js`, 13,7 MB) | 200 `text/javascript`, alla radice e sotto `/admin/` | 200 `application/javascript` |
| Apertura | 4–6 s | 5,2 s |
| Round-trip e anteprima | Funzionano | Funzionano |
| Risorse dell'iframe non trovate | 21 richieste GWT/CSS/font in 404 | Gli stessi file: i CSS ricevono `index.html`, gli altri 404 |

* Le risorse mancanti sono riferimenti residui della pagina host GWT. Il pacchetto
  npm non le contiene e il codice necessario è già nel bundle. Pannello proprietà,
  palette e diagramma vengono visualizzati correttamente; cambia solo il font, che
  ricade su quello di sistema. Con `ng serve` la console mostra avvisi
  "Refused to apply style" per i CSS: sono innocui.
* L'asset si copia nella build con lo stesso meccanismo già usato per Monaco
  (`assets` in `angular.json` con `glob`/`input`/`output`).
* Cache e compressione (`serve-ui.js`, usato su Replit e su Rocky): `host.html` carica
  `index.js?v=<primi 16 caratteri dello SHA-256>`. Il server confronta `v` con lo
  `sha256` di `version.json` nella stessa cartella: se coincide risponde con
  `Cache-Control: public, max-age=31536000, immutable`, altrimenti `no-store`.
  Pagine HTML e file JSON restano sempre `no-store`. I file JS, CSS, JSON, SVG e
  mappe oltre 1 KB sono inviati con gzip se il browser lo accetta: l'editor passa da
  13,7 MB a 3,3 MB. La copia compressa resta in memoria finché il file non cambia
  (limite complessivo 64 MB, `SINERGIA_UI_GZIP_CACHE_BYTES`); la prima richiesta
  dopo l'avvio comprime in circa 1 s. Un nuovo editor richiede di aggiornare
  checksum e riferimento in `host.html`: `npm run check:bpmn-i18n` fallisce se non
  corrispondono. Test: `sinergia-infra/linux/test_serve_ui.py`.
* Il pacchetto originale contiene solo l'inglese. L'Admin applica la localizzazione
  parziale descritta sotto, senza ricompilare l'editor.

## Localizzazione Admin ed editor (B4 e B5)

### Pagina Admin

Pulsanti, stati, segnaposto, conferme, messaggi di caricamento, errori e riepiloghi
di validazione usano i cataloghi esistenti `assets/i18n/en.json` e
`assets/i18n/it-IT.json`: sezioni `bpmn.ui`, `bpmn.issues`, `bpmn.failures` e
codici `outcome.BPMN_*`. I parametri (nomi, identificativi, versione, secondi)
restano dati, non chiavi di traduzione. I dettagli tecnici restituiti da KIE
rimangono nel testo originale; il messaggio corrispondente al codice è tradotto.
Il locale supportato `en-GB` viene ricondotto al file esistente `en.json`.

### Interfaccia interna dell'editor

I due cataloghi dedicati sono:

* `sinergia-admin-ui/src/assets/bpmn-editor/i18n/en.json`
* `sinergia-admin-ui/src/assets/bpmn-editor/i18n/it-IT.json`

Ogni catalogo dichiara `editorVersion` e associa testi inglesi esatti alle
traduzioni. La versione dell'asset distribuito e il suo SHA-256 sono dichiarati in
`assets/vendor/kie-bpmn/version.json`. Un cambio dell'asset senza aggiornamento
del manifest o una versione del dizionario differente fanno fallire il controllo.

La pagina host dell'iframe riceve la lingua dell'Admin. Un `MutationObserver`
segue anche i documenti annidati dello stesso sito e traduce testi, titoli e
segnaposto delle parti fisse individuate da selettori specifici: palette,
etichette e sezioni delle proprietà, intestazioni, comandi statici e menu zoom.
I nuovi pannelli sono elaborati quando vengono creati. Nessuna sostituzione
globale sul documento o sul BPMN: valori dei campi, opzioni e nomi definiti
dall'utente, albero degli elementi, codice e diagramma non vengono tradotti.
Anche se un task si chiama `Name` o un processo `Properties`, il nome resta tale.
Cambiare il dizionario non modifica il file del processo.

La copertura è **intenzionalmente parziale**. Messaggi composti dinamicamente,
testi disegnati nel canvas (inclusi alcuni suggerimenti iniziali), tooltip non
riconducibili a controlli fissi e parti non ancora censite possono restare in
inglese. Non estendere i selettori a contenitori generici per tradurre più testo:
si rischia di cambiare la visualizzazione di dati dell'utente. La traduzione
integrale richiederebbe una build dedicata dell'editor dai sorgenti.

### Raccolta e controllo automatico

```bash
cd sinergia-admin-ui
npm run check:bpmn-i18n
```

Il comando esegue cinque controlli rapidi (parità delle chiavi e dei parametri
Admin, codici di errore engine, versione, checksum e casi negativi), poi avvia
Chromium riusando il server della prova di compatibilità. Usa **l'asset realmente
distribuito nell'Admin**, non un pacchetto diverso nella cache della prova.
Apre tutte le categorie della palette, le sezioni delle proprietà di processo,
task umano ed eventi, l'esplorazione e il menu zoom. Le etichette raccolte ma
assenti dai dizionari causano esito non zero. La successiva prova in italiano
verifica anche i nomi coincidenti con chiavi di traduzione, i campi, i segnaposto
creati dopo il caricamento e l'integrità del BPMN.

Per conservare il rapporto di una nuova versione:

```bash
python3 docs/prova-editor-bpmn/collect_editor_i18n.py \
  --version 10.1.0 --check --output /tmp/bpmn-editor-i18n.json
python3 docs/prova-editor-bpmn/collect_editor_i18n.py --check --static-only
```

Dopo un aggiornamento dell'editor: aggiornare asset, versione e checksum,
rieseguire la raccolta, aggiungere le nuove chiavi a **entrambi** i cataloghi,
verificare i selettori e ripetere le prove. Una raccolta non più capace di aprire
palette o pannelli non viene considerata riuscita.

Il test integrato `python3 sinergia-admin-ui/tests/bpmn-i18n.py` verifica la
pagina Admin autenticata in entrambe le lingue, senza salvare o pubblicare
processi. Legge le credenziali solo dalle variabili E2E già configurate.
Poiché l'Admin seleziona l'italiano al bootstrap, per la sola pagina del browser
di test intercetta il bundle e seleziona il locale inglese supportato; non
modifica file, configurazione del server o dati.

## Requisiti per le fasi successive

1. Pagina Admin dedicata e caricamento su richiesta, non nel bundle principale:
   implementato su `/bpmn-processes`, protetto dal guard di autenticazione e
   presente nel menu Admin. Lo script standalone 10.1.0 viene caricato solo
   all'apertura della pagina. La pagina gestisce bozze, problemi rilevati dal
   motore, importazione dal pacchetto in uso e pubblicazione.
2. Validazione lato engine, normalizzazione e problemi strutturati su bozza:
   implementati. L'Admin li mostra e la pubblicazione blocca gli errori.
3. Costruzione KJAR deterministica Java con BPMN e SVG, installazione atomica nel
   repository Maven e nuovo container per versione: implementati.
4. Esito della pubblicazione basato su stato `STARTED` e avvio di prova, non sul
   codice HTTP: implementato.
5. Cache e compressione dell'asset dell'editor: implementate in `serve-ui.js`
   (vedi [Caricamento nell'Admin](#caricamento-nelladmin)).
6. Persistenza delle istanze KIE: risolta su Replit ([Persistenza delle istanze KIE](persistenza-kie.md)),
   da decidere per Rocky.

## Pubblicazione verificata (engine)

`POST /api/bpmn-process/{id}/publish` (solo amministratori) pubblica una bozza. La versione diventa
`PUBLISHED` solo dopo queste verifiche su KIE, rilette dal server:

1. KJAR deterministico (stessi contenuti = stessi byte) installato nel repository Maven letto da KIE
   (`BPMN_MAVEN_REPOSITORY`, default `~/.m2/repository`, chiave `sinergia.engine.config.bpmn.maven-repository`). Scrittura atomica (file temporaneo + rename, nessun residuo); stessi byte = nuovo tentativo senza modifiche; byte diversi o percorso fuori dal repository = errore, mai sovrascrittura.
2. Container `<tenant>.<processKey>_1.0.<n>` creato e riletto fino a `STARTED`; una risposta HTTP positiva non basta.
3. Processo presente nel catalogo del container e immagine SVG servita (se la versione ha un SVG).
4. Istanza di prova avviata con le variabili dichiarate (valori neutri per String/Integer/Long/Double/Boolean;
   altri tipi non valorizzati), poi abortita e verificato che non restino istanze attive. Lo stato
   dell'istanza viene riletto: se il processo non ha stati di attesa è già COMPLETED al ritorno dell'avvio
   (KIE risponderebbe 404 all'abort) e la prova è riuscita; un'istanza attiva deve risultare ABORTED dopo l'abort.
   Misurato su KIE 7.74: gli script eseguiti prima del primo stato di attesa girano davvero durante la prova,
   con i loro effetti esterni (file, chiamate di rete).
   Per questo:
   - ogni script task, business rule task, call activity e script onEntry/onExit raggiungibile dall'evento
     di inizio prima del primo stato di attesa (task umano, evento intermedio in attesa) produce l'avviso
     `RUNS_DURING_TEST_START` (severità WARNING, parametri `type` e `name`), che non blocca la pubblicazione.
     L'analisi sovrastima: segue tutti i rami dei gateway e prosegue dopo i sottoprocessi embedded; non segue
     eventi di bordo, sottoprocessi a evento e segnali verso altri processi;
   - l'avvio di prova passa sempre la variabile `sinergiaPublicationTest=true` (non serve dichiararla nel
     processo). Uno script con effetti esterni deve saltarli quando la variabile vale `true`, ad esempio:
     `if (Boolean.TRUE.equals(kcontext.getVariable("sinergiaPublicationTest"))) return;`

### Variabili Sinergia dichiarate in pubblicazione

KIE scarta in silenzio le variabili di processo non dichiarate. Alla pubblicazione, nella sola copia del
BPMN inserita nel KJAR, Sinergia dichiara (tipo `String`) quelle che mancano fra `sinergiaItemId`,
`sinergiaEntityName`, `sinergiaCollection`, `sinergiaTenantId` ed `esito`. Una variabile già presente
(stesso id o nome) resta com'è, con il suo tipo; la bozza non cambia e l'operazione è ripetibile. Le variabili
dei legami dati non sono incluse. Le versioni già pubblicate non cambiano: serve una nuova pubblicazione.

### Gruppo tecnico nei task umani

Il motore prende in carico, avvia e completa i task con l'utente tecnico KIE del tenant e cerca solo task
`Ready`. Per questo, alla pubblicazione, ogni task umano del BPMN (anche nei sottoprocessi) riceve fra i
gruppi (`GroupId`) il **gruppo tecnico** configurato:

- configurazione `BPMN_TASK_TECHNICAL_GROUP` (chiave `sinergia.engine.config.bpmn.task-technical-group`),
  predefinito `kie-server`, il ruolo che le installazioni assegnano all'utente tecnico. Un valore con virgole,
  spazi ai bordi o espressioni `#{...}` blocca l'avvio dell'engine; un valore vuoto disattiva la funzione
  (avviso nel log);
- GroupId assente o vuoto: viene creato con il solo gruppo tecnico. GroupId con gruppi o espressioni
  (`ufficio`, `#{gruppi}`): il gruppo tecnico si aggiunge con la virgola. Già presente: nessuna modifica,
  quindi i BPMN che contengono già `kie-server` restano identici;
- l'attore (`ActorId`, potential owner) non viene toccato e non viene mai aggiunto un attore: con un solo
  attore il task nascerebbe `Reserved` e il motore non lo troverebbe;
- GroupId mappato da una variabile di processo (associazione con `sourceRef`) non si può estendere in modo
  sicuro: il task resta com'è e il log della pubblicazione lo elenca. Il valore a runtime deve includere il
  gruppo tecnico;
- la modifica riguarda solo la copia del BPMN nel KJAR: la bozza nell'editor non cambia e il KJAR resta
  deterministico (stessa bozza = stessi byte). L'avviso dell'editor sui task senza attore o gruppo resta,
  ma è informativo: il task sarà assegnato al solo gruppo tecnico.

Le assegnazioni KIE non decidono chi agisce in Sinergia: visibilità e azioni restano quelle delle policy del
nodo. Le versioni già pubblicate e le istanze avviate non cambiano: per applicare il gruppo serve pubblicare
una nuova versione. Se l'utente tecnico non appartiene al gruppo configurato, KIE rifiuta la presa in carico
(HTTP 403, `does not have permissions`) e il log dell'engine lo indica esplicitamente con il nome del gruppo.

Esiti: qualsiasi errore o il superamento di `BPMN_PUBLICATION_TIMEOUT_SECONDS` (default 180) lascia la versione
`FAILED` con `failureCode` (`BPMN_INVALID`, `ARTIFACT_INSTALL_FAILED`, `CONTAINER_DEPLOY_FAILED`,
`CONTAINER_NOT_STARTED`, `PROCESS_NOT_IN_CATALOG`, `PROCESS_IMAGE_MISSING`, `TEST_INSTANCE_FAILED`,
`TEST_INSTANCE_NOT_REMOVED`, `PUBLICATION_TIMEOUT`, `PUBLICATION_UNEXPECTED_ERROR`, `PUBLICATION_INTERRUPTED`) e `failureDetail`, consultabili con `GET /api/bpmn-process/{id}/status`;
istanza e container creati dal tentativo vengono rimossi. Un container fermo (non STARTED) che non compare
come STARTED entro il timeout è un `PUBLICATION_TIMEOUT`.

Ripetizioni: la richiesta su una versione già `PUBLISHED` o `FAILED` restituisce lo stato senza toccare KIE;
su una `PUBLISHING` risponde `BPMN_PROCESS_INVALID_STATE`. Un container residuo non STARTED con lo stesso id
viene rimosso e ricreato, mai duplicato. Per riprovare una versione fallita serve una nuova bozza (il numero
non si riusa).

Recupero: una versione rimasta `PUBLISHING` oltre il timeout più 30 secondi (per esempio dopo un
riavvio dell'engine) viene riconciliata come `FAILED` con codice `PUBLICATION_INTERRUPTED`, dopo aver
rimosso istanze e container residui su KIE. Il controllo parte all'avvio dell'engine e si ripete ogni
minuto; si può chiedere anche con `POST /api/bpmn-process/publications/recover`. Se la rimozione su
KIE non riesce, la versione resta `PUBLISHING` e si riprova al passaggio successivo.

Risposta persa: la richiesta di pubblicazione resta aperta fino alla conclusione. `serve-ui.js` le
concede 300 secondi (`SINERGIA_UI_PUBLICATION_TIMEOUT_MS`; le altre chiamate 30 secondi,
`SINERGIA_UI_PROXY_TIMEOUT_MS`). Se la risposta si perde comunque (proxy, rete), l'engine prosegue e
l'Admin non segnala un errore: continua a leggere lo stato ogni 2 secondi fino a `PUBLISHED` o
`FAILED`, per al massimo 10 minuti, poi rimanda all'elenco dei processi. Un codice di errore
dell'engine, come una pubblicazione già in corso, viene invece mostrato.

Collaudo (KIE locale Replit, 25/10/2026): `BpmnPublicationKieTest` (attivo con `KIE_TEST_URL`) pubblica
`prova-completa` (variabili `esito`, `responsabile`, `itemId` lette da KIE), verifica STARTED, zero istanze
attive e ripetizione senza nuovi container, poi rimuove il container; con uno script non compilabile KIE rifiuta il container
(`CONTAINER_DEPLOY_FAILED` con l'errore di compilazione) e non resta alcun container. `BpmnPublicationServiceTest`
copre timeout, container mai avviato, processo assente, istanza non rimossa, ripetizioni e conflitti.

## Dopo la pubblicazione (B6)

* Ogni versione pubblicata ha un container KIE proprio. L'elenco dei container e dei
  processi selezionabili nell'Admin viene letto dal KIE Server, quindi il processo
  compare tra quelli selezionabili appena il container è avviato. Lo stesso id di
  processo in container di versioni diverse viene elencato per ciascun container
  (prima ne compariva uno solo, e poteva essere quello vecchio).
* Le entità già configurate restano sul container precedente finché non vengono
  riconfigurate nell'Admin con il nuovo container e processo.
* Le istanze già aperte continuano sul loro container: non migrano alla nuova versione.

### Identità del processo

L'editor crea i processi nuovi con `id="default"` e `name="default"`: con quell'id ogni processo
pubblicato compariva come «default» nella tendina «Definizione» del workflow dell'entità. Ora
l'engine allinea l'identità del processo alla bozza (`BpmnProcessIdentity`):

* `id` del `<process>` = chiave del processo (`processKey`), `name` = nome della bozza;
* i riferimenti al vecchio id (`processRef` del pool, `bpmnElement` del diagramma, `elementRef`)
  vengono riscritti; l'id dello scenario di simulazione (`bpsim:Scenario`) non viene toccato;
* l'allineamento avviene alla creazione e al salvataggio della bozza, alla lettura di una bozza e
  prima di costruire il KJAR. Un testo già allineato resta invariato.

Per questo la chiave non può finire con un punto né contenere due punti di seguito (stessa regola
nell'Admin e nell'engine). Le versioni pubblicate prima di questa modifica restano con id `default`:
per avere la definizione con il nome reale serve una nuova bozza pubblicata.

### Ritiro dalla pubblicazione

`GET /api/bpmn-process/{id}/usage` restituisce, per una versione `PUBLISHED`, i workflow delle entità
correnti che usano il suo container e il numero di istanze KIE attive o sospese.
`POST /api/bpmn-process/{id}/unpublish` ritira la versione:

* rifiutato con `BPMN_PROCESS_IN_USE` se un workflow non chiuso di un'entità corrente
  (`latestVersion=true`, `endDate` nullo) punta al container; le versioni ritirate delle entità non bloccano;
* rifiutato con `BPMN_PROCESS_HAS_ACTIVE_INSTANCES` se su KIE ci sono istanze attive o sospese;
* altrimenti il container viene rimosso e l'assenza riletta da KIE (`BPMN_PROCESS_UNPUBLISH_FAILED` se
  resta); la versione passa a `UNPUBLISHED` con data e utente. Container già assente: si allinea solo lo stato;
* `containerId` e artefatto Maven restano come storico; il numero di versione non viene riusato.
  Una ripetizione su una versione già ritirata restituisce lo stato senza toccare KIE.

Nell'elenco dei processi la colonna «Versioni pubblicate» mostra solo quelle ancora pubblicate (`publishedVersions` del riepilogo, per esempio «v4» o «v4, v3»). Il pulsante «Versioni» dell'elenco mostra le versioni numerate; per quelle pubblicate
«Ritira dalla pubblicazione» legge prima l'uso: se la versione è in uso elenca entità, workflow e
istanze attive, altrimenti chiede conferma. Collaudo (25/10/2026): `BpmnUnpublicationServiceTest`,
`BpmnProcessIdentityTest` e, sul KIE locale, `BpmnPublicationKieTest` (ritiro reale del container
di prova, chiave con trattini come id di processo).

## Come ripetere la prova

Gli strumenti richiedono Python con Playwright e il Chromium di sistema
(`/repl/tools/bin/chromium`). Le credenziali KIE si leggono dall'ambiente
(`KIE_SERVER_USER`, `KIE_SERVER_PASSWORD`) e non vengono mai stampate.

```bash
cd docs/prova-editor-bpmn
# Pacchetto dell'editor in .cache/editor-<versione>/ (contenuto di package/ del tarball npm)
npm pack @kie-tools/kie-editors-standalone@10.1.0
mkdir -p .cache/editor-10.1.0 && tar -xzf kie-tools-kie-editors-standalone-10.1.0.tgz -C .cache/editor-10.1.0 --strip-components=1

python3 editor_driver.py --version 10.1.0 fixtures/prova-completa.bpmn2
python3 confronta_bpmn.py fixtures/prova-completa.bpmn2 out/10.1.0/prova-completa.bpmn2
python3 kie_prova.py out/10.1.0/prova-completa.bpmn2 --svg out/10.1.0/prova-completa.svg --label editor-completa
python3 whitelist_kie.py
python3 whitelist_kie.py --descriptor
```

`kie_prova.py` e `whitelist_kie.py` installano gli artefatti in
`~/.m2/repository/it/csa/sinergia/prova/` e rifiutano di sovrascrivere una
versione esistente con contenuto diverso: usare una versione nuova oppure
cancellare prima quella cartella. I container di prova vengono rimossi alla fine,
salvo `--keep`.

## Limiti della prova

* Eseguita solo su Replit, non sul server Rocky.
* Solo Chromium; altri browser non provati.
* Editor DMN non provato.
* Il timer di bordo di un'ora non è scattato durante la prova: il task è stato
  completato prima.
