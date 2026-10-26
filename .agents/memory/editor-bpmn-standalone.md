---
name: Editor BPMN standalone e pubblicazione su KIE
description: Difetti dell'editor kie-editors-standalone e handler mancanti su KIE emersi nella prova di compatibilità.
---

Scelta: `@kie-tools/kie-editors-standalone` 10.1.0. La 0.32.0 produce output identico,
quindi non serve come ripiego. Decisione e dettagli: sinergia-wiki/prova-compatibilita-editor-bpmn.md.

Regole da rispettare quando si pubblica BPMN uscito dall'editor:
- il `default` standard del gateway sopravvive solo se c'è anche `drools:dg`; senza, il
  deploy KIE fallisce ("Split does not have a constraint"). Normalizzare lato server.
- `<error>` può uscire duplicato con lo stesso id: deduplicare.
- un sottoprocesso embedded richiede un flusso uscente normale anche se termina sempre in errore.
- il deploy riesce anche con elementi senza work-item handler (Log, Rest, Email, WebService,
  service/send/receive task, invio messaggio); fallisce solo l'avvio dell'istanza (500).
  Gli handler si abilitano per KJAR con META-INF/kie-deployment-descriptor.xml.

**Why:** misurato su KIE 7.74 a Replit; un deploy SUCCESS non prova che il processo parta.
**How to apply:** validare con la lista ammessa prima del deploy e fare un avvio di prova reale.

Gateway esclusivo (misurato su KIE 7.74): il deploy fallisce se un ramo uscente NON di default non ha condizione, anche con default presente;
un BPMN con solo `default` (senza `drools:dg`) fatto deployare direttamente a KIE funziona: `drools:dg` serve solo perché l'editor non perda il default.
`drools:dg` può valere `id` oppure `nome : id`. Il normalizzatore server è `BpmnGatewayNormalizer` (engine, domain/service/bpmn).

Il normalizzatore deduplica solo `<error>` con lo stesso id e contenuto XML semanticamente identico (namespace/local-name, attributi indipendenti dall'ordine e figli); preserva i riferimenti `errorRef`.
Se l'id coincide ma il contenuto differisce, conserva entrambe le definizioni e restituisce `ERROR_DEFINITION_CONFLICT`: non scegliere arbitrariamente quale errore intende il diagramma.

**Why:** l'editor BPMN 10.1.0 duplica definizioni `<error>`; KIE 7.74 le accetta, ma affidarsi a questa tolleranza può rendere il comportamento fragile quando le definizioni divergono.
**How to apply:** applicare la normalizzazione su ingresso e prima di fornire le bozze all'editor; non eliminare definizioni conflittuali automaticamente.

Elementi ammessi: controllo per tipo (`BpmnElementPolicy`), non per `drools:taskName` (i custom Log/Rest/Email/WebService sono `bpmn:task`).
Misurato: `task` semplice e gateway inclusivo falliscono al deploy; evento intermedio none funziona. Il descriptor nel pacchetto è controllato a parte (`checkPackageEntries`).

Gli avvisi/errori BPMN devono mantenere esplicita la severità nel modello e in Mongo: task umano senza actor/group = WARNING, sottoprocesso embedded senza sequenceFlow uscente nello scope padre = ERROR; event subprocess escluso dal controllo di uscita. Il builder KJAR Java deve essere riproducibile (entry ordinate, timestamp ZIP fisso), conservare i warning e fermarsi sugli errori.

**Why:** la revisione umana senza assegnatario è un problema operativo, ma non deve impedire il pacchetto; un sottoprocesso che termina senza flusso uscente invece non è eseguibile da KIE.
**How to apply:** non appiattire le issue in una lista di errori equivalenti; il chiamante della pubblicazione deve bloccare solo `ERROR`, mentre l'Admin mostra i `WARNING`.

Fonte unica degli elementi non ammessi: `BpmnElementPolicy` (codici UNSUPPORTED_*); il normalizzatore non ha più `ELEMENT_NOT_ALLOWED`. Il claim di pubblicazione blocca su qualunque issue con severity ERROR.

**Why:** dopo il merge coesistevano due controlli con codici diversi e issue duplicate.
**How to apply:** nuovi controlli sugli elementi vanno nella policy; i test engine non vanno scritti contro `ELEMENT_NOT_ALLOWED`.

Avvio di prova in pubblicazione: KIE esegue in modo sincrono fino al primo stato di attesa. Un processo senza attese è COMPLETED al ritorno dello start e l'abort dà 404; gli script prima della prima attesa producono effetti reali (misurato su KIE 7.74 scrivendo un file).

Decisione dell'utente: avviso WARNING `RUNS_DURING_TEST_START` sul codice prima della prima attesa + variabile `sinergiaPublicationTest=true` nella prova (KIE accetta la variabile non dichiarata, verificato); niente blocco.

**Why:** la pubblicazione falliva su processi interamente automatici; bloccare gli script iniziali sarebbe troppo restrittivo.
**How to apply:** rileggere lo stato dell'istanza prima di abortire; non presumere che la prova sia priva di effetti.

## Editor nell'Admin Angular
Aprire l'editor nello stesso documento dell'app Angular lo lascia in attesa per sempre ("does not return a Promise"): zone.js sostituisce Promise. Va ospitato in un iframe same-origin (host.html). Prima dell'init getContent può restare sospeso: tentativi con timeout.
**Why:** collaudo browser B2. **How to apply:** ogni nuova integrazione dell'editor in Angular.

## Import dal pacchetto pubblicato
Il BPMN del processo già in uso (sinergia-workflows) si legge dal KJAR nel repository Maven, non da KIE (che non espone il sorgente). La pubblicazione è sincrona: l'avanzamento in UI è solo stato + secondi (nessun passo intermedio dal server). Processo vuoto: la validazione non lo blocca, KIE sì ("no start node").

## Localizzazione parziale approvata
L'italiano dell'editor è intenzionalmente parziale, tramite dizionari legati alla
versione e osservazione dei soli controlli fissi; non ricompilare il pacchetto
standalone per inseguire una copertura integrale. I nomi scritti dall'utente non
vanno tradotti nemmeno quando coincidono con un'etichetta inglese dell'interfaccia.

**Why:** l'utente ha approvato questo compromesso in B5, accettando che alcuni
messaggi restino inglesi per evitare una build dedicata da mantenere a ogni
aggiornamento. Un confronto globale per testo esatto non distingue un'etichetta
fissa da un nome come `Name` o `Properties`.

**How to apply:** estendere la copertura soltanto su widget identificati come
statici, mai su contenitori generici, valori, albero o diagramma. Alla nuova
versione rieseguire raccolta e prove di collisione dei nomi; vedere la wiki.

## Cache del bundle e risposta della pubblicazione
`host.html` carica `index.js?v=<sha16>`; `serve-ui.js` dà cache permanente solo se `v` coincide con `version.json`. Nuovo editor = aggiornare checksum e riferimento insieme (il controllo i18n fallisce altrimenti).
La pubblicazione è una richiesta lunga: il proxy UI ha un timeout dedicato e l'Admin, se la risposta si perde, segue `/status` invece di mostrare errore.
**Why:** senza versione nell'URL la cache servirebbe il bundle vecchio; con il proxy a 30 s l'Admin dava errore mentre l'engine pubblicava.
**How to apply:** ogni nuova chiamata lunga verso l'engine richiede lo stesso trattamento.

## Confronti del contenuto durante i test del canvas
Due chiamate consecutive a `getContent()` possono rigenerare gli ID del documento,
della collaborazione e del partecipante anche senza modifiche dell'utente.
Il confronto testuale integrale produce quindi falsi positivi.

**Why:** verificato controllando che un'evidenziazione puramente visuale non cambi
la definizione del processo: le differenze rimaste erano solo questi ID generati.

**How to apply:** confrontare semanticamente processo e BPMNDiagram quando si
testano interventi visuali; non dedurre una modifica del modello dalla sola
disuguaglianza delle stringhe XML.

## Immagine dell'istanza KIE
Un processo distribuito e funzionante può non avere il diagramma visualizzabile:
KIE non genera automaticamente un SVG dal solo BPMN presente nel KJAR.

**Why:** verificato su un processo attivo con task corrente valido; KIE segnalava
`Could not find SVG image file` e il pacchetto conteneva il BPMN ma nessun SVG.

**How to apply:** distinguere il recupero dell'istanza dalla disponibilità del
diagramma. Controllare il contenuto del KJAR prima di attribuire l'errore a ID,
permessi o stato del processo. Non ripubblicare versioni in uso senza consenso.

Il lookup immagini di KIE 7.74 richiede nel KJAR la risorsa
`<drools:packageName come cartelle>/<process id completo>-svg.svg`: non il solo
ultimo segmento dell'id, né il nome del file BPMN.

**Why:** confermato con KJAR Java distribuito su KIE reale e lettura tramite
UIServicesClient, usando un id processo con prefisso diverso dal package.
**How to apply:** mantenere questo contratto nelle nuove pubblicazioni e provare
la lettura dell'immagine, non soltanto la presenza dell'entry ZIP.
