# Analisi: elementi BPMN dell'editor e integrazione con Sinergia

Documento di analisi e proposta. **Le Fasi 1, 2 e 4 (policy di fine; dati ed esiti; attese e segnali) sono state realizzate nel codice**; il resto resta proposta. Vedi la sezione «Stato di realizzazione».
Copre tutti gli elementi della palette dell'editor BPMN dell'Admin
(`/bpmn-processes`, editor standalone kie-editors 10.1.0, motore jBPM 7.74) e
per ciascuno indica come potrebbe collegarsi alle funzioni di Sinergia: entità,
item, regole, organigramma, policy/ACE, Job, azioni, notifiche, email e API
esterna.

Premesse fissate con l'utente:

* un workflow vive dentro un'istanza (item) di un'entità;
* oggi solo lo **User task** è collegabile a una policy, tramite
  l'assegnazione fatta nella configurazione dell'entità;
* `sinergia-api` è il **confine verso l'esterno**: tutto ciò che entra da
  sistemi esterni o esce verso di essi passa da lì, come canale non fidato.

## Indice

1. [Come leggere il documento](#come-leggere-il-documento)
2. [Sintesi](#sintesi)
3. [Come funziona oggi](#come-funziona-oggi)
4. [Fondamenta comuni (prerequisiti)](#fondamenta-comuni-prerequisiti)
5. [Attività (task)](#attivita-task)
6. [Eventi di inizio](#eventi-di-inizio)
7. [Eventi intermedi](#eventi-intermedi)
8. [Eventi di fine](#eventi-di-fine)
9. [Sottoprocessi](#sottoprocessi)
10. [Gateway](#gateway)
11. [Contenitore, Milestone, dati e artefatti](#contenitore-milestone-dati-e-artefatti)
12. [Percorso di realizzazione proposto](#percorso-di-realizzazione-proposto)
13. [Rischi trasversali e decisioni aperte](#rischi-trasversali-e-decisioni-aperte)
14. [Fonti verificate](#fonti-verificate)

<a id="come-leggere-il-documento"></a>
## Stato di realizzazione

### Fase 1 — Policy di fine (realizzata)
La scheda di un item chiuso usa la policy del nodo End raggiunto. Senza nodo End risolvibile o senza policy l'accesso è negato (mai la policy dell'ultimo task). Per un processo annullato vale la policy degli End configurati solo se tutti ne hanno una e coincidono. Gli item già chiusi non cambiano. Collaudata con test unitari e su KIE reale: con due End su un gateway, ciascun item chiuso riceve la policy del proprio End (azioni e campi scrivibili diversi); la policy End che concede scrittura permette di salvare l'item chiuso.

### Fase 2 — Dati ed esiti (realizzata)
- **Correlazione (F1)**: all'avvio e a ogni avanzamento l'engine passa a KIE le variabili `sinergiaItemId` (ObjectId esadecimale), `sinergiaEntityName`, `sinergiaCollection`, `sinergiaTenantId`. Verificato su KIE reale: il processo le riceve.
- **Esito finale**: a processo concluso il nome del nodo End raggiunto (oppure «Completed»/«Aborted») è scritto nel campo `workflowOutcome` dell'item.
- **Esito di azione (U4)**: ogni azione ha il campo facoltativo «Esito per il workflow»; se la regola dell'azione completa il task, KIE riceve la variabile `esito`, usabile nelle condizioni dei gateway.
- **Dati ↔ variabili (11.3)**: nel workflow si configurano legami proprietà → variabile; i valori correnti (letti dall'item salvato) sono copiati prima di ogni avanzamento. Verificato su KIE reale all'avvio.
- Regole: i nomi che iniziano per `sinergia` e `esito` sono riservati; le proprietà devono esistere nell'entità; sono copiati solo scalari e liste di scalari (date in ISO, ObjectId in esadecimale). Le variabili servono a leggere dati, non decidono mai i permessi.
- **Vincolo importante**: KIE ignora senza errore le variabili non dichiarate nel processo. Ogni variabile usata (correlazione, `esito`, legami) deve essere dichiarata come variabile del processo nel BPMN.
- Configurazione nell'Admin: campo sull'azione e sezione «Dati del processo» nel form del workflow.
- Verificato su KIE reale: aggiornamento di una variabile legata dopo l'avvio, `esito` letto da un gateway esclusivo (APPROVATO → End «Approvato», altro valore → End «Rifiutato»), scrittura di `workflowOutcome` con il nome dell'End raggiunto. Il campo `workflowOutcome` compare nel Client solo se è configurata una proprietà con quel nome.
- Correzione emersa dal collaudo: l'avanzamento non salvava il nodo corrente (e quindi la sua policy) nel riepilogo del task. Un item creato con workflow risultava invisibile (404) e dopo ogni passaggio perdeva le azioni del nuovo stato. Ora creazione e avanzamento salvano il nodo configurato del task pronto; se il nodo non è configurato nel workflow l'item resta senza policy e l'accesso è negato. Corretto anche un errore 500 nella risposta della creazione (stato del workflow letto come testo).

### Fase 4 — Attese e segnali (realizzata)
- **Riallineamento (F2)**: l'engine confronta l'item con l'istanza KIE (task attivo, nodo di attesa, chiusura) in modo idempotente; avviene all'apertura dell'item e da un callback. Le liste non riallineano.
- **Eventi da KIE (F2-C)**: i KJAR pubblicati dal server contengono un listener (descriptor generato dal server, il descriptor dell'utente resta vietato) che dopo ogni avanzamento chiama l'engine con un segreto condiviso; l'item si ricava dalle variabili di correlazione e si accetta solo se punta a quel container e quell'istanza.
- **Attese non umane**: stato «Waiting», nome e policy del nodo di attesa corrente.
- **Segnali**: `sdk.sendSignal` (solo all'istanza dell'item) e azione Custom «Invia segnale».
- **Provato su KIE reale**: timer intermedio (item passa al task successivo senza leggerlo, circa 6 s per un timer di 4 s), segnale tramite azione fino al nodo End, timer di confine (item chiuso al nodo «Scaduto» senza interazione), sotto-processo evento a segnale (item annullato, policy End dell'annullamento), riallineamento all'apertura su un container senza listener.
- **Scoperte**: il sotto-processo evento a segnale funziona solo con `isInterrupting="true"` esplicito sull'avvio; la lettura dell'item riceve il nome dell'entità, non della collection (corretto nel riallineamento). Non fanno parte della fase: lane, U1/U2, multi-istanza sequenziale (Fase 3).

## 1. Come leggere il documento

### Grado di certezza

| Etichetta | Significato |
|---|---|
| **[Codice]** | Ricavato leggendo i sorgenti attuali. Non è una prova di esecuzione. |
| **[Prova KIE]** | Eseguito davvero su KIE 7.74 durante la prova di compatibilità (vedi [Prova di compatibilità](prova-compatibilita-editor-bpmn.md)). |
| **[Ipotesi]** | Deduzione da verificare prima di progettare. |

### Livelli di complessità

| Livello | Cosa implica |
|---|---|
| **Basso** | Un solo componente (Admin *oppure* engine), nessun nuovo contratto fra servizi, nessun cambio del modello dati. Validazioni, messaggi, documentazione, piccole estensioni della configurazione. |
| **Medio** | Engine **e** Admin/Client, un nuovo contratto interno o una nuova operazione dello SDK, eventualmente un campo nuovo sul modello. Nessun codice installato dentro KIE. |
| **Alto** | Codice o configurazione dentro KIE (work item handler, listener, descriptor), comunicazione asincrona KIE → engine, cambio del modello dello stato del workflow sull'item, nuove superfici esposte su `sinergia-api`, oppure migrazione di dati/istanze esistenti. |

Le stime sono relative fra loro: indicano quanto lavoro e quanto rischio serve
rispetto agli altri elementi, non giorni-persona.

<a id="sintesi"></a>
## 2. Sintesi

### Risultato principale

La maggior parte degli elementi BPMN **non è limitata dal motore KIE** ma dal
modo in cui Sinergia segue il processo. Oggi Sinergia:

* avvia l'istanza senza dirle a quale item appartiene;
* scopre dove si trova il processo solo quando qualcuno esegue un `signal`;
* tiene traccia di **un solo** task umano pronto per item;
* non riceve nulla da KIE quando il processo avanza da solo (timer, segnali,
  errori, rami paralleli).

Per questo anche elementi già ammessi dalla pubblicazione (timer, segnali,
gateway parallelo, call activity, multi-istanza) possono lasciare l'item in uno
stato che non corrisponde a quello di KIE. Prima di aggiungere elementi nuovi
servono alcune **fondamenta comuni** ([sezione 4](#fondamenta-comuni-prerequisiti)).

### Tabella riassuntiva

Stato pubblicazione = esito del controllo `BpmnElementPolicy` prima del deploy.

| Elemento | Stato pubblicazione | Funziona davvero con Sinergia oggi | Proposta in breve | Complessità |
|---|---|---|---|---|
| User task | Ammesso | Sì (sequenziale) | Notifica all'ingresso, assegnatario dall'organigramma, scadenze | Basso → Medio |
| Business rule task | Ammesso | **Sì**: nel KJAR generato dal server diventa un task con work item "SinergiaRule"; il server esegue la regola assegnata al nodo (profilo tecnico), poi completa il nodo con l'esito nella variabile `esito` | Avviso in pubblicazione (il test di avvio lo eseguirebbe) | Basso |
| Script task | Ammesso | Sì, ma isolato da Sinergia | Solo calcolo su variabili; vietare I/O | Basso / Medio |
| Service task (ingranaggi) | Bloccato | No | Catalogo di servizi Sinergia governati | Alto |
| Task personalizzati (cubo: Email, Log, Rest, WebService) | Bloccati | No | Email → communicator, Log → storico item, Rest/WebService → uscita da `sinergia-api` | Alto |
| Inizio semplice | Ammesso | Sì (creazione item) | — | — |
| Inizio messaggio | Bloccato | No | Creazione item da sistema esterno via `sinergia-api` | Medio (senza BPMN) / Alto (con BPMN) |
| Inizio segnale | Bloccato | No | Sconsigliato: istanza senza item | — |
| Inizio timer | Bloccato | No | Pianificazione Sinergia che crea item | Alto |
| Inizio errore / escalation / compensazione | Bloccati | No | Solo dentro sottoprocesso evento | vedi sottoprocessi |
| Inizio condizionale | Bloccato | No | Sostituire con regola al salvataggio + segnale | Alto |
| Intermedio timer (attesa e bordo) | Ammesso | **Parziale**: KIE avanza, l'item non lo sa | Riallineamento stato + scadenze | Medio → Alto |
| Intermedio messaggio (attesa) | Bloccato | No | Messaggio esterno all'item via `sinergia-api` | Alto |
| Intermedio segnale (attesa / invio) | Ammesso | **Parziale**: nessun modo Sinergia di inviarlo | `sdk.sendSignal`, azione "Invia segnale" | Medio |
| Collegamento (link) | Bloccato | — | Solo grafico; ammettere se KIE 7.74 lo esegue | Basso |
| Errore (bordo / fine) | Ammesso | Parziale | Errori delle regole/servizi → codici BPMN | Medio |
| Escalation | Bloccato | No | Escalation = notifica al responsabile dell'organigramma | Medio → Alto |
| Compensazione | Bloccato | No | Regole di annullamento | Alto (bassa priorità) |
| Condizionale (attesa) | Bloccato | No | Sostituire con segnale | Alto |
| Fine semplice / terminazione | Ammessi | Sì, con un difetto sulla policy finale [Codice] | Policy obbligatoria del nodo End raggiunto; la policy finale può concedere permessi e azioni, incluso scrivere | Basso → Medio |
| Fine segnale / messaggio / escalation / compensazione | Segnale ammesso, gli altri bloccati | Parziale | Come gli eventi di invio | Medio → Alto |
| Sottoprocesso incorporato | Ammesso | Probabile sì [Ipotesi] | Raggruppare fasi; verificare policy dei nodi interni | Basso |
| Sottoprocesso riutilizzabile (call activity) | Ammesso | **Rischio**: task del processo figlio invisibili | Processo figlio su item figlio | Alto |
| Sottoprocesso evento | Ammesso (timer/segnale/errore) | Parziale | "Annulla pratica", scadenza globale | Medio |
| Sottoprocesso ad hoc | Bloccato | No | Già coperto da azioni e Job | Sconsigliato |
| Istanza multipla | Ammesso (su sottoprocesso) | **Rischio**: più task contemporanei | Revisione parallela da gruppo dell'organigramma | Alto (parallela) / Medio (sequenziale) |
| Gateway esclusivo | Ammesso | Sì, con variabili da `signal` | Esito dell'azione → variabile | Basso |
| Gateway parallelo | Ammesso | **Rischio**: solo il primo task è seguito | Più task attivi per item | Alto |
| Gateway inclusivo / complesso | Bloccati | No (deploy fallito in prova) | Sconsigliati | — |
| Gateway basato su eventi | Bloccato | No | "Risposta o scadenza" | Alto |
| Contenitore (corsia) | Grafico | Nessun effetto | Corsia = unità dell'organigramma, policy suggerita | Basso → Medio |
| Milestone | Bloccato (task personalizzato) | No | Traguardo visibile sull'item | Medio |
| Oggetto dati | Grafico / variabile | Nessun legame con l'item | Variabile ↔ proprietà dell'entità | Medio |
| Annotazione, gruppo | Grafici | Nessun effetto | Documentazione nell'Admin | Basso |

<a id="come-funziona-oggi"></a>
## 3. Come funziona oggi

Questa sezione riassume i fatti su cui si basa tutta l'analisi.

### 3.1 Modello autorizzativo

Nodo del workflow → Policy → ACE → Job → (permessi + azioni). Il Job **non** è
un'attività pianificata. Le azioni sono Salva, Elimina e Custom (Custom esegue
una regola Java Janino). Fonte: [Manuale workflow](manuale-workflow-sinergia.md),
[Regole](manuale-regole.md).

* **[Codice]** L'ACE individua chi è abilitato con questi tipi di principal:
  `EVERYONE`, `APPLICATION_ROLE`, `GROUP`, `ROLE`, `GENERIC_PRINCIPAL`; la
  sorgente può essere `LIST`, `ROLE`, `PROFILE`, `RULE`, `COMPONENT`. È qui
  che l'**organigramma** (gruppi, ruoli, profili) entra nel workflow.
* **[Codice]** L'Admin, in "Gestione dei nodi del Workflow", mostra un
  selettore di policy ed etichette per **ogni** nodo restituito da KIE, di
  qualunque tipo (gateway, script, eventi compresi).
* **[Codice]** A runtime però la policy viene letta solo da:
  * il nodo del task umano corrente salvato nell'item, dentro `taskSummary`;
  * il nodo di tipo `StartNode`, per item nuovi o item senza stato di workflow.
  Le policy assegnate a gateway, script ed eventi intermedi non hanno effetto.
* **[Codice] Difetto rilevato sulla fine.** Quando il processo termina, la
  "scheda di fine" (`TaskSummaryDocument.asEndCard`) riusa il nodo salvato
  del task precedente e cambia solo tipo, etichetta e `uniqueId`. Il
  `policyId` resta quello dell'**ultimo task umano**. La policy configurata
  sul nodo di fine non viene applicata. Da confermare con una prova reale.

### 3.2 Avvio e avanzamento

* **[Codice]** La creazione di un item (`sdk.save` su item nuovo o creazione
  dal Client) **salva prima l'item su MongoDB** e poi avvia il processo.
* **[Codice]** L'avvio chiama `startProcess(containerId, processId)` **senza
  variabili**: KIE non conosce l'id dell'item, l'entità, la collection né il
  tenant applicativo.
* **[Codice]** Dopo l'avvio Sinergia cerca i task in stato `Ready` e prende il
  **primo** (`readyTasks.get(0)`). Se non ce n'è nessuno, la creazione fallisce
  con "Nessun task pronto trovato". L'item però è già stato salvato.
* **[Codice]** `signal` completa il task corrente (assegna se serve, avvia,
  completa con i parametri passati) usando un utente tecnico KIE, poi legge di
  nuovo i task pronti. Se il processo non è finito e non ci sono task pronti,
  restituisce errore **dopo** che KIE ha già completato il task.
* **[Codice]** I parametri di `signal` diventano l'output del task, mappato nel
  BPMN sulle variabili di processo. È l'unico canale dati Sinergia → processo.
* **[Codice]** Nell'engine non esistono attività pianificate (`@Scheduled`) né
  endpoint chiamati da KIE: lo stato dell'item si aggiorna solo durante
  creazione, `signal` e `assignTask`.
* **[Codice]** Attori e gruppi scritti nello User task del BPMN non decidono
  chi può agire in Sinergia: il task viene preso in carico in KIE da un utente
  tecnico e l'accesso è deciso dalla policy del nodo. In pubblicazione un User
  task senza attore o gruppo dà solo un avviso; la copia nel KJAR riceve
  comunque il gruppo tecnico (predefinito `kie-server`), vedi
  [Gruppo tecnico nei task umani](prova-compatibilita-editor-bpmn.md#gruppo-tecnico-nei-task-umani).

### 3.3 Pacchetto pubblicato

* **[Codice]** Ogni versione pubblicata è un KJAR con **un solo** BPMN,
  `kmodule.xml`, POM e immagine. Niente regole DRL/DMN, niente
  `kie-deployment-descriptor.xml` (rifiutato in costruzione).
* **[Prova KIE]** Senza descriptor il deploy riesce anche con elementi privi di
  handler, ma l'avvio dell'istanza fallisce con HTTP 500. Per questo
  `BpmnElementPolicy` blocca service task, task personalizzati, send/receive/
  manual task, ad hoc, transazioni, gateway inclusivo/basato su eventi/complesso
  e le definizioni di evento messaggio, escalation, compensazione,
  condizionale, link e annullamento.
* **[Codice]** L'avvio di prova dalla pagina dei processi esegue davvero gli
  script raggiungibili prima del primo stato di attesa (avviso
  `RUNS_DURING_TEST_START`).
* **[Codice]** Il client KIE è configurato per tenant (URL e credenziali), ma
  più tenant possono puntare allo stesso server KIE.

### 3.4 Confini e canali esistenti

* `sinergia-api` espone login, item (lettura, creazione, azioni, note,
  allegati, tag, asset), ricerca, regole (`POST /users/profiles/items/rules/`),
  notifiche e HL7 via REST (JWT o `X-API-Key`). Lo stato del workflow si legge
  con `GET /users/profiles/items/workflow/`. Non esiste un'operazione per
  inviare un evento a un processo.
* Notifiche interne: engine → core → user-manager (`sdk.notify`,
  `sdk.notifyLinkItem`). Email: engine → communicator → SMTP
  (`sdk.sendMailTemplate` e simili), con coda e invio pianificato nel
  communicator.
* Le regole Janino possono già fare chiamate HTTP in uscita (esempio
  `esempi-regole/ProgettoInviaDatiRest.java`). È un'uscita verso l'esterno
  che **non** passa da `sinergia-api`.
* **[Codice]** Nell'engine il percorso `/ws-impl/**` è accessibile senza
  autenticazione. Non va usato come canale di ritorno da KIE.

<a id="fondamenta-comuni-prerequisiti"></a>
## 4. Fondamenta comuni (prerequisiti)

Quasi tutte le proposte delle sezioni successive dipendono da queste
fondamenta. Sono numerate F1–F7 e richiamate nel resto del documento.

### F1 — Correlazione item ↔ istanza — **Basso / Medio**

**Problema.** KIE non sa a quale item appartiene un'istanza.

**Proposta.** All'avvio passare variabili di processo riservate e in sola
lettura per convenzione: `sinergiaItemId` (hex completo dell'ObjectId),
`sinergiaEntityName`, `sinergiaCollection`, `sinergiaTenantId`. Indicizzare
sull'item `processInstanceId` + `containerId` (già presenti nel task summary)
per trovare l'item partendo da un'istanza.

**Traccia.** `startProcessInstance` con mappa di variabili; il BPMN deve
dichiararle (l'Admin può aggiungerle automaticamente in creazione bozza, o il
server segnalarne l'assenza come avviso). Ricerca inversa: le collection sono
per entità, quindi serve l'entità oppure un indice di correlazione separato
(collection `workflowCorrelation` per tenant).

**Rischi.** Mai fidarsi delle variabili per l'autorizzazione: servono solo a
ritrovare l'item; l'identità resta decisa da Sinergia. ObjectId sempre come
hex ai confini.

### F2 — Riallineamento dello stato — **Medio (riconciliazione) / Alto (eventi da KIE)**

**Problema.** Timer, segnali, errori e rami paralleli fanno avanzare KIE senza
che l'item lo sappia.

**Opzioni.**

| Opzione | Come | Complessità | Note |
|---|---|---|---|
| A. Riconciliazione alla lettura | Quando si apre o si cerca un item con istanza attiva, l'engine rilegge da KIE i nodi attivi e aggiorna `taskSummary` se diverso | Medio | Semplice; costo di una chiamata KIE per apertura; non genera notifiche tempestive |
| B. Riconciliazione periodica | Attività pianificata nell'engine che, per tenant, confronta istanze attive e item | Medio | Ritardo pari al periodo; da coordinare con più istanze dell'engine |
| C. Eventi da KIE | `ProcessEventListener` installato in KIE che chiama l'engine su F5 a ogni ingresso/uscita di nodo | Alto | Tempestivo; codice dentro KIE, descriptor, autenticazione, ritentativi |

**Raccomandazione.** A subito (rende affidabile la visualizzazione), C quando
servono notifiche o automatismi all'ingresso dei nodi. B solo se C non è
possibile.

### F3 — Stato di workflow multiplo — **Alto**

**Problema.** L'item ha un solo `taskSummary`. Gateway paralleli,
multi-istanza e call activity producono più nodi attivi contemporaneamente.

**Proposta.** Aggiungere all'item una lista di "punti attivi" (task umani e
attese non umane: timer, segnale, messaggio), ognuno con nodo, policy, stato e
assegnatario. Le autorizzazioni diventano: unione dei permessi delle policy dei
punti attivi **a cui l'utente partecipa**, e `signal` deve indicare quale task
completa. Il `taskSummary` attuale resta come "punto principale" per
compatibilità con Client, ricerca (`workflow_ended`) e API.

**Rischi.** Cambio del modello dati con migrazione, filtri di ricerca da
rivedere, regole esistenti che leggono `taskSummary`. L'unione dei permessi va
progettata con attenzione: non deve dare a chi lavora su un ramo i permessi di
un altro ramo.

### F4 — Servizi governati dentro KIE (work item handler) — **Alto**

**Problema.** Service task e task personalizzati richiedono handler; oggi il
descriptor è vietato per evitare codice arbitrario.

**Proposta.** Un piccolo catalogo di handler **scritti e firmati da Sinergia**,
installati sul server KIE una volta sola e abilitati nel KJAR da un descriptor
**generato dal server** (mai caricato dall'utente). Ogni handler non fa lavoro
applicativo: chiama l'engine su F5 e completa il work item con la risposta.

| Handler | Effetto in Sinergia |
|---|---|
| `SinergiaRule` | Esegue una regola del tenant per nome, con item e variabili di input |
| `SinergiaNotify` | Notifica interna a profili risolti dall'organigramma |
| `SinergiaEmail` | Email con template tramite communicator |
| `SinergiaUpdateItem` | Aggiorna proprietà dell'item (solo quelle dichiarate) |
| `SinergiaHistory` | Scrive una voce nello storico dell'item (sostituisce "Log") |
| `SinergiaOutbound` | Chiamata verso l'esterno tramite connettore di `sinergia-api` (F7) |

`BpmnElementPolicy` ammetterebbe `task`/`serviceTask` solo se il nome
dell'handler è nel catalogo e i parametri obbligatori sono presenti.

**Rischi.** Esecuzione sincrona dentro la transazione KIE: un handler lento
blocca l'istanza. Usare completamento asincrono (l'handler registra la
richiesta, l'engine completa il work item quando ha finito). Idempotenza con
chiave `workItemId`. L'avvio di prova non deve eseguire handler con effetti
(modalità simulata).

### F5 — Canale autenticato KIE → engine — **Alto**

**Problema.** Handler e listener devono chiamare l'engine; `/ws-impl/**` oggi
non è autenticato.

**Proposta.** Endpoint interno dedicato (es. `/internal/workflow/callback`)
con credenziale tecnica per tenant e verifica che il tenant dichiarato
coincida con il container chiamante. L'identità applicativa dell'operazione
(chi "agisce") è un profilo tecnico di sistema configurato per entità o per
processo, non l'utente dell'ultimo `signal`.

**Rischi.** Credenziali nel server KIE da gestire come segreti; ripetizioni
in caso di errore di rete; ordine degli eventi.

### F6 — Policy per nodo generalizzata — **Medio**

**Proposta.**

1. Correggere la scheda di fine: applicare la policy del nodo di fine
   raggiunto, non quella dell'ultimo task. La policy è obbligatoria; se manca,
   segnalare l'errore di configurazione e negare l'accesso. La policy finale
   può concedere permessi di scrittura e azioni: la sola chiusura del processo
   non rende l'item automaticamente di sola lettura. Complessità **Basso**,
   ma cambia i permessi dei nuovi item chiusi.
2. Per i processi annullati senza un End raggiunto, applicare la policy di un
   End configurato. Se il workflow ha più End con policy diverse, va indicato
   esplicitamente quale End è il riferimento per l'annullamento; mai ereditare
   la policy del task precedente.
3. Gli item già chiusi mantengono i permessi attualmente persistiti finché
   non viene approvata una bonifica esplicita. Non ricalcolare la policy
   storica automaticamente alla lettura.
4. Nell'Admin mostrare il selettore di policy solo sui nodi dove ha effetto
   (inizio, task umani, fine e, dopo F2/F3, attese non umane), con una nota
   per gli altri. **Basso**.
5. Dopo F2/F3: policy per le attese non umane (cosa si può fare mentre il
   processo aspetta un timer o una risposta esterna). **Medio**.

### F7 — Confine esterno con `sinergia-api` — **Alto**

**Ingresso.** Nuova operazione su `sinergia-api`, ad esempio
`POST /users/profiles/items/workflow/events/`, con item, nome evento
(messaggio o segnale) e dati. Controlli: JWT o `X-API-Key` con permesso
esplicito per evento ed entità; il nome evento deve essere fra quelli che il
nodo attivo dell'item sta aspettando; dimensione e schema dei dati limitati;
chiave di idempotenza obbligatoria; esito distinto (accettato / non in attesa /
già ricevuto).

**Uscita.** Decisione da prendere (vedi [sezione 13](#rischi-trasversali-e-decisioni-aperte)):
se `sinergia-api` è il confine anche in uscita, servono "connettori" dichiarati
in configurazione (URL di destinazione in allow-list, credenziali come
segreti, tempi massimi, registro delle chiamate). Gli handler F4 e le regole
chiamerebbero il connettore per nome, non un URL libero.

<a id="attivita-task"></a>
## 5. Attività (task)

### 5.1 User task

**BPMN.** Lavoro svolto da una persona; il processo aspetta il completamento.

**Oggi.** Ammesso e funzionante per processi sequenziali. Policy del nodo →
ACE → Job: decide chi vede l'item, quali campi può modificare e quali azioni
può eseguire. Completamento con `signal` (da azione o regola).

**Proposte.**

| # | Proposta | Collegamento Sinergia | Complessità |
|---|---|---|---|
| U1 | Notifica all'ingresso nel task | Quando `signal` produce un nuovo task pronto, l'engine notifica i profili che la policy del nodo abilita (ACE risolte sull'organigramma) | Basso / Medio |
| U2 | Assegnatario esplicito dall'organigramma | Proprietà "assegnatario" sul nodo (gruppo, ruolo, profilo o regola `principal`), usata da `assignTask` automatico; visibile come "in carico a" nel Client | Medio |
| U3 | Scadenza del task | Timer di bordo non interrompente → notifica/email; interrompente → passaggio di fase. Richiede F2 | Medio (non interrompente con F2-A) / Alto (con F2-C) |
| U4 | Esito come variabile | Parametro configurabile per azione ("esito = APPROVATO") passato a `signal` e usato dai gateway | Basso |
| U5 | Più task contemporanei | Rami paralleli e multi-istanza | Alto (F3) |

**Rischi.** U1 deve calcolare i destinatari con le stesse regole delle ACE
(incluse sorgenti `RULE`) senza duplicare la logica. U2 non deve diventare un
secondo canale autorizzativo: l'assegnatario indica chi lavora, la policy
resta chi può.

### 5.2 Business Rule task

**BPMN.** Esegue regole (in jBPM: un gruppo di regole DRL o una decisione DMN
contenuti nel KJAR).

**Oggi.** Ammesso in pubblicazione. **[Prova KIE]** Funziona se il KJAR
contiene le regole DRL. **[Codice]** Il KJAR pubblicato da Sinergia contiene
solo il BPMN: **[Ipotesi]** con DRL il nodo attraversa senza effetti; con DMN
l'avvio potrebbe fallire. Le regole di Sinergia sono classi Java Janino
eseguite nell'engine, non DRL.

**Proposte.**

| # | Proposta | Complessità |
|---|---|---|
| B1 | In pubblicazione: avviso (o errore) quando un Business Rule task non ha regole nel pacchetto | Basso |
| B2 | Task "Regola Sinergia" (handler `SinergiaRule`, F4/F5): esegue una regola del tenant per nome, con l'item (F1) e le variabili di input; l'output torna come variabili per i gateway. Nuovo utilizzo di regola `workflow` con contratto `Map → Map` | Alto |
| B3 | Ammettere DRL/DMN scritti nell'Admin dentro il KJAR | Alto, sconsigliato: secondo linguaggio di regole, senza accesso ai dati Sinergia |

**Rischi.** B2 eredita il rischio già noto delle regole Janino (codice Java
arbitrario nell'engine). La regola deve girare con un profilo tecnico
dichiarato, con lo SDK che rispetta le policy, e mai durante l'avvio di prova.

### 5.3 Script task

**BPMN.** Codice eseguito dal motore.

**Oggi.** Ammesso e funzionante. Gira **nella JVM di KIE**, con i permessi del
server KIE, senza accesso a Sinergia. Viene eseguito anche dall'avvio di prova
se si trova prima del primo stato di attesa.

**Proposte.**

| # | Proposta | Complessità |
|---|---|---|
| S1 | Linea guida: script solo per calcoli su variabili di processo (preparare variabili per i gateway, normalizzare valori) | Basso |
| S2 | Controllo statico in pubblicazione: avviso se lo script usa I/O, reflection, `Runtime`, `System`, rete | Medio (euristico, non è una garanzia) |
| S3 | Per tutto ciò che tocca dati Sinergia usare la "Regola Sinergia" (B2), non lo script | — |

**Rischi.** Chi può pubblicare un BPMN può eseguire codice nel server KIE: il
permesso di pubblicazione va trattato come permesso amministrativo forte.

### 5.4 Service task (scheda ingranaggi)

**BPMN.** Chiama un servizio applicativo.

**Oggi.** Bloccato (`UNSUPPORTED_ELEMENT`). **[Prova KIE]** Con descriptor e
handler registrato funziona.

**Proposta.** Ammettere solo i servizi del catalogo F4. Nell'editor l'utente
sceglie il servizio e compila i parametri; il server verifica che il servizio
esista e che il descriptor generato contenga solo handler del catalogo.

**Complessità.** **Alto** (F1, F4, F5; F7 per i servizi esterni).

### 5.5 Task personalizzati (scheda cubo)

Escono dall'editor come `task` con `drools:taskName`. Oggi bloccati; con
descriptor **[Prova KIE]** Log e Rest funzionano, Email e WebService non
provati.

| Task | Collegamento proposto | Complessità |
|---|---|---|
| Email | `SinergiaEmail`: template del communicator, destinatari risolti da organigramma o proprietà dell'item; mai indirizzi liberi da variabili non controllate | Alto (F4) |
| Log | `SinergiaHistory`: voce nello storico dell'item, visibile nel Client | Medio (con F4 già pronto) |
| Rest | `SinergiaOutbound` tramite connettore di `sinergia-api` (F7). L'handler Rest standard di jBPM resta vietato: chiama URL liberi dal server KIE | Alto |
| WebService | Come Rest; SOAP solo se un connettore lo prevede | Alto |

### 5.6 Send task, Receive task, Manual task

* **Send task** = invio di un messaggio: come "Fine/Intermedio messaggio" in
  uscita (F4 + F7). **Alto**.
* **Receive task** = attesa di un messaggio: come "Intermedio messaggio" in
  attesa (F7 ingresso). **Alto**.
* **Manual task** = lavoro fuori sistema, senza interazione: in Sinergia
  equivale a uno User task con policy di sola lettura e azione "Fatto".
  Proposta: non ammetterlo e documentare l'alternativa. **Basso**.

<a id="eventi-di-inizio"></a>
## 6. Eventi di inizio

In Sinergia l'istanza nasce **dalla creazione di un item**. Ogni evento di
inizio che crea istanze "da sole" produrrebbe un processo senza item. Per
questo, a livello di processo principale, la proposta è di mantenere solo
l'inizio semplice e spostare il "perché nasce" su meccanismi Sinergia.

| Evento | Significato BPMN | Oggi | Proposta Sinergia | Complessità |
|---|---|---|---|---|
| **Inizio** (semplice) | Avvio esplicito | Ammesso; usato dalla creazione item; policy del nodo `StartNode` governa la creazione | Nessuna modifica; aggiungere variabili F1 | Basso |
| **Messaggio** | Istanza creata da un messaggio | Bloccato | Il sistema esterno **crea l'item** via `sinergia-api` (operazione già esistente); la creazione avvia il processo. Variante BPMN: un "Inizio messaggio" dichiara solo il nome del messaggio accettato, che `sinergia-api` usa per autorizzare la creazione | Medio (solo creazione via API, nome messaggio come metadato) / Alto (correlazione e deduplicazione) |
| **Segnale** | Avvio di tutte le definizioni in ascolto | Bloccato | Sconsigliato: un segnale potrebbe avviare istanze di più entità/tenant sullo stesso server KIE, senza item | — |
| **Timer** | Avvio pianificato | Bloccato | "Pianificazione" Sinergia per entità: regola di creazione eseguita a orari definiti, che crea item (e quindi istanze). Nome diverso da "Job" per non confonderlo con il Job autorizzativo | Alto |
| **Errore** | Solo in sottoprocesso evento | Ammesso lì | Vedi [9.3](#93-sottoprocesso-evento) | — |
| **Escalation** | Solo in sottoprocesso evento | Bloccato | Vedi escalation in [7](#eventi-intermedi) | Medio → Alto |
| **Compensazione** | Solo in sottoprocesso evento | Bloccato | Vedi compensazione | Alto |
| **Condizionale** | Avvio quando una condizione diventa vera | Bloccato | **[Ipotesi]** in jBPM valuta fatti/variabili di sessione che Sinergia non fornisce. Sostituire con regola eseguita al salvataggio di un item che ne crea un altro | Alto |

**Rischi comuni.** Ogni creazione automatica deve avere un profilo tecnico
con policy di inizio esplicita, rispettare quote e tenant, ed essere
idempotente (non creare due item per lo stesso messaggio o la stessa
scadenza).

<a id="eventi-intermedi"></a>
## 7. Eventi intermedi

### 7.1 Problema comune delle attese

**[Codice]** Se dopo un `signal` il processo si ferma su un'attesa non umana
(timer, segnale, messaggio) Sinergia non trova task pronti e restituisce
errore, anche se KIE ha già completato il task. Se l'attesa è subito dopo
l'inizio, la creazione dell'item fallisce lasciando l'item salvato senza
stato. Qualunque attesa non umana richiede quindi **F2** e la
rappresentazione dell'attesa sull'item (**F3** in forma ridotta: un punto
attivo di tipo "attesa").

### 7.2 Eventi in attesa (catch)

| Evento | Significato | Oggi | Proposta Sinergia | Complessità |
|---|---|---|---|---|
| **Timer** | Aspetta una durata/data | Ammesso, **[Prova KIE]** funziona; item non aggiornato | Fase "In attesa fino al…" visibile sull'item; durata da proprietà dell'item (variabile F1, es. data scadenza); al termine riallineamento F2 e notifica U1 | Medio (con F2-A) / Alto (con F2-C) |
| **Timer di bordo** | Scadenza su un task | Ammesso; **[Prova KIE]** funziona | Scadenze e solleciti (U3). Interrompente: il task scade, l'item passa alla fase successiva; le azioni sul task vecchio devono dare un errore chiaro, non un errore generico di stato | Medio → Alto |
| **Messaggio** | Aspetta un messaggio correlato | Bloccato | Risposta di un sistema esterno all'item tramite F7 ingresso. Nella stessa istanza jBPM riceve il messaggio come segnale `Message-<nome>` | Alto |
| **Segnale** | Aspetta un segnale | Ammesso; **[Prova KIE]** funziona; nessun modo Sinergia di inviarlo | Nuovo `sdk.sendSignal(item, nome, dati)` e azione Custom "Invia segnale" (es. "Riapri", "Sospendi"). Distinguere dal `sdk.signal` attuale, che **completa il task** | Medio |
| **Collegamento** (link) | Salto grafico nello stesso livello | Bloccato | Nessun significato applicativo. Provare su KIE 7.74; se funziona, ammetterlo | Basso |
| **Errore** (solo bordo) | Cattura un errore | Ammesso; **[Prova KIE]** funziona | Ramo di gestione per errori di regole e servizi (F4): l'eccezione di una "Regola Sinergia" con codice dichiarato diventa errore BPMN con lo stesso codice | Medio |
| **Escalation** (bordo / attesa) | Segnalazione a un livello superiore senza fermare | Bloccato | Escalation = notifica al **responsabile** del gruppo nell'organigramma (o a un ruolo configurato), più eventuale cambio di assegnatario. Richiede che l'organigramma esprima il "responsabile" | Medio (notifica) / Alto (riassegnazione) |
| **Compensazione** (bordo) | Collega un'attività di annullamento | Bloccato | Regola di annullamento associata a un'attività con effetti (es. annullare una prenotazione inviata) | Alto |
| **Condizionale** | Aspetta che una condizione diventi vera | Bloccato | **[Ipotesi]** servirebbe sincronizzare i dati dell'item come variabili a ogni salvataggio. Più semplice: una regola al salvataggio invia un segnale quando la condizione è vera | Alto (sconsigliato) |

### 7.3 Eventi di invio (throw)

| Evento | Significato | Oggi | Proposta Sinergia | Complessità |
|---|---|---|---|---|
| **Segnale** | Invia un segnale | Ammesso; **[Prova KIE]** funziona | Coordinare item collegati: segnale a un'altra istanza (es. item padre nella gerarchia). Limitare l'ambito all'istanza o a istanze correlate dall'engine; mai segnali globali, che su un server KIE condiviso potrebbero raggiungere altri tenant **[Ipotesi]** | Medio (ambito istanza) / Alto (fra item, via F2-C/F5) |
| **Collegamento** | Salto grafico | Bloccato | Come sopra | Basso |
| **Messaggio** | Invia un messaggio | Bloccato | Messaggio verso sistema esterno tramite connettore F7, con dati scelti esplicitamente (mai l'item intero) | Alto |
| **Escalation** | Solleva un'escalation | Bloccato | Come escalation in attesa: notifica al responsabile; la cattura nel processo decide la reazione | Medio → Alto |
| **Compensazione** | Avvia le compensazioni | Bloccato | Esegue le regole di annullamento registrate | Alto |

<a id="eventi-di-fine"></a>
## 8. Eventi di fine

**[Codice]** A fine processo Sinergia scrive una scheda di fine con stato
`Completed` o `Aborted` e il nome del nodo di fine raggiunto. La policy resta
quella dell'ultimo task (vedi [3.1](#31-modello-autorizzativo)).

**Decisione Fase 0.** Per `Completed` si applica la policy obbligatoria del
nodo End raggiunto; se manca, configurazione non valida e accesso negato. La
policy può concedere anche scrittura e azioni: la modalità sola lettura non è
implicita. Per `Aborted`, in assenza di un End raggiunto, si usa la policy di
un End configurato; se ce ne sono più di uno con policy diverse, il riferimento
va dichiarato esplicitamente. In nessun caso si eredita la policy dell'ultimo
task. Gli item già chiusi prima della correzione mantengono i permessi
persistiti, finché non viene approvata una bonifica.

| Evento | Significato | Oggi | Proposta Sinergia | Complessità |
|---|---|---|---|---|
| **Fine** | Il percorso termina | Ammesso | Policy del nodo di fine applicata (F6.1); **esito** del processo (nome del nodo di fine o variabile) scritto in una proprietà dell'item, filtrabile in ricerca | Basso (policy) / Medio (esito in proprietà) |
| **Terminazione** | Termina l'intera istanza, anche i rami paralleli | Ammesso; **[Prova KIE]** funziona | Uguale a Fine; con F3 deve chiudere tutti i punti attivi dell'item | Basso (oggi) / Medio (con F3) |
| **Errore** | Termina con un errore | Ammesso | Nel processo principale: esito "errore" sull'item, notifica all'amministratore dell'entità. **[Ipotesi]** l'istanza può risultare interrotta: verificare come la vede `isProcessInstanceAborted` | Medio |
| **Segnale** | Termina inviando un segnale | Ammesso | Avvisa altri item collegati (es. il padre chiude quando tutti i figli finiscono) | Medio → Alto |
| **Messaggio** | Termina inviando un messaggio | Bloccato | Esito comunicato al sistema esterno che ha originato l'item (F7 uscita) | Alto |
| **Escalation** | Termina con escalation | Bloccato | Notifica al responsabile (come 7.2) | Medio → Alto |
| **Compensazione** | Termina avviando compensazioni | Bloccato | Annullamenti (come 7.2) | Alto |

<a id="sottoprocessi"></a>
## 9. Sottoprocessi

### 9.1 Incorporato (embedded)

**Oggi.** Ammesso; **[Prova KIE]** funziona. Deve avere un flusso uscente
anche se termina sempre con un errore.

**Punto da verificare.** **[Ipotesi]** Se l'elenco dei nodi letto da KIE per la
configurazione dell'entità non include i nodi interni al sottoprocesso, gli
User task interni non hanno una policy configurabile e l'avanzamento fallisce
con "Node Definition not found". Va provato prima di promuoverne l'uso.

**Proposta.** Usarlo per raggruppare fasi e per gli eventi di bordo (scadenza
o annullamento di un intero blocco di task). Nell'Admin mostrare i nodi
interni con il nome del sottoprocesso come prefisso. **Basso** (se la verifica
è positiva), **Medio** altrimenti.

### 9.2 Riutilizzabile (call activity)

**Oggi.** Ammesso; **[Prova KIE]** funziona nella prova.

**Rischi rilevati.**

* **[Codice]** Sinergia cerca i task pronti solo per l'id dell'istanza
  principale: i task del processo chiamato **non sono visibili**, quindi
  l'item resta bloccato o va in errore.
* **[Ipotesi]** Ogni versione pubblicata è un container separato con un solo
  processo: un processo che ne chiama un altro pubblicato in un altro
  container potrebbe non trovarlo. Da verificare.

**Proposta.** Modello Sinergia "**processo figlio su item figlio**": la call
activity crea un item figlio (gerarchia esistente) di un'entità configurata,
il cui processo è quello chiamato; il padre attende la fine del figlio
(segnale di fine o F2). In alternativa, impacchettare nel KJAR i processi
chiamati come dipendenze e gestire padre/figlio con F3.

**Complessità.** **Alto**. Fino ad allora conviene **bloccarla** in
pubblicazione o almeno segnalarla con un avviso esplicito.

### 9.3 Sottoprocesso evento

**Oggi.** Ammesso se il suo evento di inizio è timer, segnale o errore.

**Proposte.**

| Caso | Collegamento Sinergia | Complessità |
|---|---|---|
| "Annulla pratica" in qualunque fase | Azione Custom con `sdk.sendSignal` (7.2) → sottoprocesso evento interrompente → fine | Medio |
| Scadenza globale della pratica | Timer non interrompente → notifica al responsabile | Medio (con F2) |
| Gestione centralizzata degli errori | Errore da regola/servizio → notifica e fase "Da verificare" | Medio |

### 9.4 Ad hoc

**Oggi.** Bloccato.

**Analisi.** Un sottoprocesso ad hoc contiene attività senza ordine, avviate a
scelta. In Sinergia questo è già il comportamento di un **nodo con più azioni
nel Job**: l'utente sceglie cosa fare finché resta nella fase. Ammetterlo
richiederebbe di attivare i frammenti via API KIE e di seguirne più task
contemporaneamente (F3).

**Proposta.** Non ammetterlo; documentare l'alternativa (azioni Custom nel Job
del nodo). Complessità se richiesto comunque: **Alto**.

### 9.5 Istanza multipla

**Oggi.** Ammesso solo sul sottoprocesso; **[Prova KIE]** funziona. In
parallelo crea più task pronti: Sinergia ne segue uno solo.

**Proposta.** "Revisione da parte di più persone": la collezione di ingresso
sono i profili di un gruppo o ruolo dell'organigramma (calcolati
dall'engine e passati come variabile), ogni istanza crea un task assegnato a
un profilo (U2), la condizione di completamento decide quando basta (tutti,
maggioranza, il primo).

| Variante | Complessità |
|---|---|
| Sequenziale (un task alla volta) | Medio: compatibile con il modello a task unico, serve U2 |
| Parallela | Alto: richiede F3 e permessi per task |

<a id="gateway"></a>
## 10. Gateway

| Gateway | Oggi | Proposta Sinergia | Complessità |
|---|---|---|---|
| **Esclusivo** | Ammesso; **[Prova KIE]** funziona con condizioni Java e flusso di default; il server normalizza `default`/`drools:dg` | Condizioni sull'**esito** passato da `signal` (U4) o su valori dell'item copiati come variabili (F1/oggetto dati). Nell'Admin: elenco delle variabili disponibili per le condizioni | Basso |
| **Parallelo** | Ammesso; **[Prova KIE]** funziona | Fasi contemporanee (es. parere tecnico e parere legale). In Sinergia richiede F3; fino ad allora pubblicazione con avviso esplicito | Alto |
| **Inclusivo** | Bloccato; **[Prova KIE]** deploy fallito | Sconsigliato. Si ottiene con parallelo + esclusivi | — |
| **Basato su eventi** | Bloccato | "Aspetta la risposta esterna **oppure** la scadenza": primo fra messaggio (F7), segnale (`sendSignal`) e timer. Richiede F2 e lo stato di attesa | Alto |
| **Complesso** | Bloccato | Sconsigliato: semantica difficile da spiegare e da verificare | — |

<a id="contenitore-milestone-dati-e-artefatti"></a>
## 11. Contenitore, Milestone, dati e artefatti

### 11.1 Contenitore (corsia)

**[Ipotesi]** Nella palette italiana "Contenitore" corrisponde alla corsia
(lane). Non ha effetti di esecuzione in KIE.

**Proposta.** Corsia = unità dell'organigramma (gruppo o ruolo). In
configurazione dell'entità l'Admin propone come policy predefinita dei task
nella corsia quella associata all'unità con lo stesso nome, e segnala i task
la cui policy è incoerente con la corsia. Non diventa un controllo
autorizzativo: la policy resta l'unica fonte. **Basso** (solo suggerimento) /
**Medio** (associazione corsia ↔ unità salvata).

### 11.2 Milestone

**BPMN/jBPM.** Task personalizzato dei "case" jBPM: un traguardo raggiunto
quando una condizione diventa vera. Esce come `task` con `taskName`
Milestone: oggi bloccato.

**Proposta.** Traguardo Sinergia: nodo che, quando attraversato, scrive sulla
proprietà "traguardi" dell'item un valore visibile nel Client e filtrabile
(es. "Documentazione completa"). Senza handler: un evento intermedio "none"
con nome convenzionale, rilevato da F2. Con handler: `SinergiaUpdateItem`.
**Medio**.

### 11.3 Oggetto dati

**BPMN/jBPM.** Rappresenta un dato; in jBPM è una variabile di processo.

**Proposta.** Legare un oggetto dati a una **proprietà dell'entità**:
all'avvio e prima di ogni `signal` l'engine copia i valori delle proprietà
legate nelle variabili (solo lettura per il processo); i task in uscita
possono riscrivere solo le proprietà dichiarate scrivibili dal nodo
corrente. Rende i gateway leggibili ("importo > 10.000"). **Medio**.

**Rischi.** Copiare solo proprietà dichiarate, mai l'item intero; rispettare i
permessi di lettura del nodo; tipi e date convertiti in modo esplicito.

### 11.4 Annotazione e gruppo

Solo documentazione. Proposta: mostrare le annotazioni nell'anteprima del
processo e nel pannello del nodo in configurazione dell'entità. **Basso**.

<a id="percorso-di-realizzazione-proposto"></a>
## 12. Percorso di realizzazione proposto

Ordine consigliato, dal minore al maggiore rischio. Ogni fase si appoggia
alle precedenti.

| Fase | Contenuto | Complessità | Valore |
|---|---|---|---|
| 1. Correzioni e chiarezza | F6.1 policy di fine; F6.2 selettore policy solo dove ha effetto; B1 avviso Business Rule task vuoto; avviso su call activity, gateway parallelo e multi-istanza parallela; ammettere link se la prova riesce; verifica nodi interni al sottoprocesso | Basso | Evita configurazioni che sembrano funzionare ma non hanno effetto |
| 2. Dati ed esiti | F1 correlazione; U4 esito come variabile; 11.3 oggetto dati ↔ proprietà; esito finale sull'item | Medio | Gateway e fine processo leggibili e collegati ai dati |
| 3. Persone e organigramma | U1 notifica all'ingresso; U2 assegnatario; corsie (11.1); multi-istanza sequenziale | Medio | Il workflow "chiama" le persone giuste |
| 4. Attese e segnali | F2-A riconciliazione; attesa non umana sull'item; `sdk.sendSignal` e azione "Invia segnale"; timer e scadenze; sottoprocessi evento | Medio → Alto | Scadenze, annullamenti, riaperture |
| 5. Servizi governati | F4 + F5: Regola Sinergia, Notifica, Email, Storico, Aggiorna item; F2-C eventi da KIE; escalation | Alto | Automatismi senza script nella JVM di KIE |
| 6. Confine esterno | F7 ingresso (messaggi all'item) e uscita (connettori); messaggi in attesa/invio; gateway basato su eventi; send/receive task | Alto | Integrazione con sistemi esterni controllata |
| 7. Parallelismo | F3 punti attivi multipli; gateway parallelo; multi-istanza parallela; call activity come item figlio | Alto | Processi complessi |

Compensazione, gateway inclusivo e complesso, ad hoc, inizio condizionale e
inizio segnale restano fuori, salvo una richiesta specifica.

<a id="rischi-trasversali-e-decisioni-aperte"></a>
## 13. Rischi trasversali e decisioni aperte

### Rischi

* **Istanze attive e versioni.** Ogni versione pubblicata è un container
  separato; le istanze già avviate restano sulla versione vecchia. Ogni
  elemento nuovo deve funzionare anche con item creati prima, senza variabili
  F1 (riconoscerli e trattarli come "modello vecchio").
* **Tenant.** Mai un fallback sul tenant tecnico; segnali e messaggi devono
  raggiungere solo istanze del tenant che li invia. Con più tenant sullo
  stesso server KIE i segnali globali vanno esclusi.
* **Idempotenza.** Messaggi esterni, callback di handler e riconciliazioni
  possono arrivare più volte: chiave di idempotenza per evento e per work item.
* **Avvio di prova.** Esegue già gli script; non deve mai eseguire handler con
  effetti reali (email, chiamate esterne, scritture).
* **Codice eseguibile.** Script task (JVM di KIE) e regole Janino (engine) sono
  già esecuzione di codice arbitrario da parte di chi li configura. Le nuove
  funzioni non devono allargare questa superficie a utenti non amministrativi
  né a sistemi esterni.
* **Confine esterno.** Ogni nuova operazione su `sinergia-api` richiede
  autenticazione, permesso esplicito per entità/evento, limiti di quota e
  stati di errore distinti. Il logging attuale di `sinergia-api` può
  registrare contenuti: i dati dei messaggi vanno considerati esposti nei log
  finché non si interviene.
* **Errori parziali.** Oggi creazione e `signal` possono lasciare KIE avanti e
  l'item indietro. Ogni fase che introduce attese deve definire cosa succede
  se KIE avanza e l'aggiornamento dell'item fallisce.

### Decisioni fissate (Fase 0)

1. **Policy End.** Obbligatoria; End senza policy è un errore di configurazione
   e non concede accesso.
2. **Processo annullato.** Usare la policy di un End configurato; se la scelta
   non è univoca, indicare l'End di riferimento.
3. **Item già chiusi.** Lasciarli invariati finché non viene approvata una
   bonifica; niente ricalcolo automatico alla lettura.
4. **Permessi dopo la chiusura.** La policy End può concedere scrittura e
   azioni; la sola lettura non è un vincolo implicito.

### Decisioni ancora aperte

1. **Uscita verso l'esterno.** `sinergia-api` è il confine anche in uscita
   (connettori centralizzati) oppure resta solo ingresso e le uscite hanno un
   componente dedicato? Le regole Janino oggi possono chiamare URL liberi.
2. **Riallineamento.** Solo riconciliazione alla lettura (Medio) o anche
   eventi da KIE con codice installato nel server KIE (Alto)?
3. **Profilo tecnico.** Chi risulta autore delle modifiche fatte da timer,
   handler e messaggi esterni: un profilo di sistema per entità, per processo
   o per tenant?
4. **"Responsabile" nell'organigramma.** Per escalation e solleciti serve
   sapere chi è il responsabile di un gruppo: esiste già un dato utilizzabile
   o va aggiunto?

<a id="fonti-verificate"></a>
## 14. Fonti verificate

Sorgenti letti per questa analisi (engine: `sinergia-engine/src/main/java/it/csa/sinergia/engine/`):

| Fonte | Fatti ricavati |
|---|---|
| `domain/service/bpmn/BpmnElementPolicy.java` | Elementi e definizioni di evento ammessi/bloccati, avviso User task senza attore, descriptor vietato |
| `domain/service/bpmn/BpmnKjarBuilder.java` | Contenuto del KJAR: un BPMN, `kmodule.xml` vuoto, POM, SVG |
| `domain/service/SinergiaWorkflowService.java` | Avvio, primo task pronto, `signal`, errori in assenza di task pronti, scheda di fine |
| `infrastructure/workflow/JbpmWorkflowEngine.java` | Avvio senza variabili, query task per istanza, ricerca nodo di fine |
| `infrastructure/persistence/entity/TaskSummaryDocument.java` | `asEndCard` conserva il `policyId` del nodo precedente |
| `domain/service/ActionService.java`, `domain/service/ItemService.java` | Policy dal nodo persistito o dal `StartNode` |
| `domain/service/SinergiaSDKService.java` | Creazione item prima dell'avvio; `signal`, `assignTask`, `executeRule` |
| `domain/model/SinergiaPrincipalType.java`, `SinergiaPolicySourceType.java` | Principal e sorgenti delle ACE |
| `infrastructure/config/SecurityConfig.java` | `/ws-impl/**` senza autenticazione |
| `sinergia-admin-ui/.../widget-workflow-form` | Selettore policy su ogni nodo |
| `communicator` | Coda email e invio pianificato |
| [Prova di compatibilità](prova-compatibilita-editor-bpmn.md) | Esiti reali su KIE 7.74 |
| [Manuale workflow](manuale-workflow-sinergia.md), [Regole](manuale-regole.md), [Notifiche](manuale-notifiche.md), [API esterna](api-esterna-guida.md), [sinergia-api.openapi.json](sinergia-api.openapi.json) | Comportamento documentato e superfici esistenti |

Le prove su KIE reale delle Fasi 1 e 2 sono riportate nello «Stato di realizzazione»;
gli altri punti **[Ipotesi]** vanno verificati prima di progettare le relative fasi.


## Business rule task: esecuzione della regola assegnata al nodo

Nell'Admin, sui nodi Business rule task del workflow dell'entità si assegna una **Regola** (obbligatoria; la policy resta facoltativa).

- Il processo **attende** la regola: il nodo si completa solo a regola riuscita. Se la regola restituisce un testo, questo diventa la variabile `esito` (usabile nelle condizioni dei gateway; il processo deve dichiararla).
- La regola gira con un **profilo tecnico** di sistema, configurato nel server con `WORKFLOW_RULE_TASK_USER_ID` e `WORKFLOW_RULE_TASK_PROFILE_ID`. Senza configurazione il nodo resta fermo con errore visibile sull'item. Su Replit i due valori sono variabili d'ambiente di sviluppo (utente `admin`, profilo ADMIN). L'entità dell'item si ricava dal nome salvato nei dati, perché l'id di versione smette di risolvere dopo una modifica di configurazione.
- Se la regola fallisce il processo **resta fermo** sul nodo e l'item mostra lo stato "RuleError" ("Regola non riuscita") con il messaggio d'errore.
- L'item si ricava dalle variabili di correlazione `sinergiaItemId`, `sinergiaCollection`, `sinergiaTenantId` e deve risultare collegato a quel container e a quell'istanza.
- Funziona solo per KJAR generati dal server con il tenant (stessa condizione dei callback: proprietà `sinergia.callback.url` e `sinergia.callback.token` in KIE).
- Senza policy sul nodo l'item non è visibile durante l'esecuzione: assegnare una policy di sola lettura se serve.
- Limite noto: non esiste ancora un comando di ripetizione dalla UI; dopo un errore la ripetizione richiede un nuovo avvio della richiesta dal server.
