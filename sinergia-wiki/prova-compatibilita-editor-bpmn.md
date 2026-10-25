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
  non è bloccato in questa fase. La pubblicazione dovrà rifiutare i problemi
  bloccanti quando sarà implementato il passo A9.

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
stabili. Il builder Java è pronto; installazione atomica nel repository Maven e
pubblicazione su KIE sono passi successivi distinti.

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
* `serve-ui.js` invia `Cache-Control: no-store` e non comprime: il file da 13,7 MB
  viene riscaricato a ogni apertura. Compresso con gzip pesa 3,2 MB. Per
  l'integrazione servono cache con nome versionato e compressione, sia in
  `serve-ui.js` sia nel server web di produzione.
* L'editor è disponibile solo in inglese: il pacchetto non contiene traduzioni
  italiane.

## Requisiti per le fasi successive

1. Pagina Admin dedicata e caricamento su richiesta, non nel bundle principale:
   implementato in B1 su `/bpmn-processes`, protetto dal guard di autenticazione.
   La pagina lazy-load del componente e aggiunge lo script standalone 10.1.0 solo
   quando viene aperta; il bundle principale non contiene i 13,7 MB dell'editor.
   La voce è presente nel menu Admin. Salvataggio delle bozze, problemi dal motore
   e pubblicazione restano nei passi successivi.
2. Validazione lato engine, normalizzazione e problemi strutturati su bozza:
   implementati in A3–A6. L'Admin deve mostrarli e la pubblicazione deve
   bloccare gli errori.
3. Costruzione KJAR deterministica Java con BPMN e SVG: implementata in A7.
   Installazione atomica nel repository Maven e nuovo container per versione:
   da completare in A8–A9.
4. Esito della pubblicazione basato su stato `STARTED` e avvio di prova, non sul
   codice HTTP.
5. Cache e compressione dell'asset dell'editor.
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

Esiti: qualsiasi errore o il superamento di `BPMN_PUBLICATION_TIMEOUT_SECONDS` (default 180) lascia la versione
`FAILED` con `failureCode` (`BPMN_INVALID`, `ARTIFACT_INSTALL_FAILED`, `CONTAINER_DEPLOY_FAILED`,
`CONTAINER_NOT_STARTED`, `PROCESS_NOT_IN_CATALOG`, `PROCESS_IMAGE_MISSING`, `TEST_INSTANCE_FAILED`,
`TEST_INSTANCE_NOT_REMOVED`, `PUBLICATION_TIMEOUT`) e `failureDetail`, consultabili con `GET /api/bpmn-process/{id}/status`;
istanza e container creati dal tentativo vengono rimossi. Un container fermo (non STARTED) che non compare
come STARTED entro il timeout è un `PUBLICATION_TIMEOUT`.

Ripetizioni: la richiesta su una versione già `PUBLISHED` o `FAILED` restituisce lo stato senza toccare KIE;
su una `PUBLISHING` risponde `BPMN_PROCESS_INVALID_STATE`. Un container residuo non STARTED con lo stesso id
viene rimosso e ricreato, mai duplicato. Per riprovare una versione fallita serve una nuova bozza (il numero
non si riusa). Una versione rimasta `PUBLISHING` per un crash del servizio non si recupera da sola.

Collaudo (KIE locale Replit, 25/10/2026): `BpmnPublicationKieTest` (attivo con `KIE_TEST_URL`) pubblica
`prova-completa` (variabili `esito`, `responsabile`, `itemId` lette da KIE), verifica STARTED, zero istanze
attive e ripetizione senza nuovi container, poi rimuove il container; con uno script non compilabile KIE rifiuta il container
(`CONTAINER_DEPLOY_FAILED` con l'errore di compilazione) e non resta alcun container. `BpmnPublicationServiceTest`
copre timeout, container mai avviato, processo assente, istanza non rimossa, ripetizioni e conflitti.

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
