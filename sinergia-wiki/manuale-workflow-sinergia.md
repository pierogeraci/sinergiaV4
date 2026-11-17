[Indice del wiki](README.md) · [Adapter e configurazione workflow](workflow.md)

Manuale operativo · Sinergia · 3 ottobre 2026

# Creare e utilizzare un workflow

Guida alla creazione di un nuovo processo, alla configurazione di azioni e permessi e all’esecuzione a runtime. Gli esempi utilizzano l’entità **progetto**. I nomi proposti sono esempi: questo documento non installa né modifica configurazioni.

**Ambito della verifica.** Le indicazioni sui comportamenti Sinergia sono state ricavate dall’Admin UI e dal codice del motore attuali. Il processo BPMN di esempio e la regola di avanzamento qui riportati non sono stati installati né eseguiti su un progetto reale.

**Indice**

1. [Concetti e responsabilità](#concetti)
2. [Progettare il processo](#progetto)
3. [Creare il BPMN in Business Central](#bpmn)
4. [Preparare azioni e accessi](#accessi)
5. [Configurare il workflow nell’Admin](#admin)
6. [Avviare una nuova istanza](#avvio)
7. [Cambiare stato a runtime](#cambio)
8. [Eseguire un’azione nello stato corrente](#diretta)
9. [Azioni automatiche all’ingresso](#automatiche)
10. [Collaudo e diagnosi](#collaudo)
11. [Limiti e modifiche successive](#limiti)

<a id="concetti"></a>

## 1. Concetti e responsabilità

| Oggetto | Responsabilità |
| --- | --- |
| Processo BPMN | Definisce il percorso, i task, le condizioni, i gateway e la fine. Viene eseguito da jBPM/KIE Server. |
| Workflow Sinergia | Collega l’entità a un processo distribuito in un container KIE. Associa policy ed etichette ai nodi. |
| Nodo operativo | Un Human Task rappresenta normalmente una fase in cui l’utente può lavorare, per esempio “Bozza”. Start, End e gateway non sono normali fasi di lavoro umano. |
| Azione | È un comando dell’entità: Salva, Elimina oppure Custom. Una Custom esegue una regola Java. |
| Permesso | Definisce quali componenti sono leggibili, scrivibili e quali altre capacità sono concesse. |
| Job | Raggruppa permessi e azioni. Non è il task BPMN e non è, di per sé, un’attività pianificata. |
| ACE | Associa un criterio sul soggetto, per esempio un ruolo o profilo, a uno o più Job. |
| Policy | Raccoglie le ACE. Assegnandola a un nodo, si stabilisce chi può operare in quella fase e con quali Job. |

```
Nodo corrente → Policy → ACE applicabili all’utente → Job
                                                    ├─ Permessi sui componenti
                                                    └─ Azioni disponibili
```

Durante l’esecuzione di una normale azione dell’item, il motore verifica le azioni consentite dalla policy del nodo corrente persistito. Se l’item non ha uno stato jBPM, usa l’ambito della policy del nodo Start; quando lo Start non ha ACE configurate esiste un fallback alle policy dell’entità.

**Non confondere tre “stati”.** “Bozza” è una fase del processo; `Reserved` o `InProgress` sono stati tecnici del task; una proprietà applicativa chiamata `stato` è soltanto un dato. Modificare quel dato o un’etichetta non sposta il processo.

<a id="progetto"></a>

## 2. Progettare il processo prima di configurarlo

Per un primo workflow usa un percorso semplice e un solo task umano attivo alla volta:

```
Start → Bozza → In revisione → Gateway di decisione
                                  ├─ APPROVA → End “Approvato”
                                  └─ RIFIUTA → End “Rifiutato”
```

Definisci prima chi lavora in ciascuna fase:

| Nodo | Policy proposta | Job | Azioni | Campi |
| --- | --- | --- | --- | --- |
| Start | policy\_progetto\_start | job\_progetto\_creatore | Azione di creazione con workflow | Campi necessari alla creazione |
| Bozza | policy\_progetto\_bozza | job\_progetto\_redattore | Salva, Invia in revisione, eventualmente Acquisisci temperatura | Campi di progetto leggibili e scrivibili |
| In revisione | policy\_progetto\_revisione | job\_progetto\_revisore | Approva, Rifiuta, eventuale Salva | Dati principali leggibili; eventuali note scrivibili |
| End Approvato/Rifiutato | policy\_progetto\_chiuso | job\_progetto\_lettore | Nessuna modifica, se vuoi sola consultazione | Sola lettura |

Le ACE devono riferirsi ai ruoli o profili realmente presenti nel tuo ambiente. “Redattore” e “Revisore” sono esempi, non ruoli che il manuale crea automaticamente.

Un End conclude il processo. Se dopo l’approvazione vuoi consentire altre transizioni, usa invece un Human Task “Approvato” prima dell’End. L’eventuale riapertura deve avere un percorso BPMN esplicito.

<a id="bpmn"></a>

## 3. Creare il processo in Business Central

**L’Admin Sinergia non è un disegnatore BPMN.** La sua schermata Workflow seleziona container e processo già disponibili, ne mostra il diagramma e configura i nodi restituiti dal motore.

1. Apri Business Central e accedi con un utente autorizzato a progettare e distribuire processi.
2. Apri lo Space e il progetto KIE appropriati, oppure creane uno dedicato alla prova.
3. Crea un asset **Business Process/BPMN**. Imposta un Process ID stabile, per esempio `progetto.approvazione`, e un nome leggibile.
4. Aggiungi Start, Human Task “Bozza”, Human Task “In revisione”, gateway esclusivo e due End.
5. Collega i nodi con le sequenze indicate sopra. Per ogni Human Task configura Task Name e gli attori/gruppi necessari per il runtime KIE.
6. Definisci una variabile di processo String chiamata `esito`. Nel task “In revisione”, configura l’output String `esito` e la sua associazione alla variabile di processo.
7. Configura le condizioni del gateway: `esito == "APPROVA"` e `esito == "RIFIUTA"`, secondo il linguaggio di condizione scelto nell’editor. Prevedi la gestione di valori mancanti/non validi senza approvazione automatica.
8. Valida il diagramma e salva l’asset. Correggi errori di connessione, assegnazione o variabili prima di proseguire.
9. Esegui Build e distribuisci la versione del progetto su KIE Server. Le voci esatte possono essere “Build & Deploy” o distribuzione tramite il container, secondo la versione dell’interfaccia.
10. Verifica che il container sia avviato e che esponga il Process ID corretto.

**Due livelli di assegnazione:** la configurazione actor/group del task KIE non sostituisce le ACE Sinergia. Il servizio Sinergia usa anche un utente tecnico KIE per assegnare, avviare e completare i task, e conserva il proprietario applicativo come profilo Sinergia. Configura entrambi i livelli in modo coerente. Per i processi pubblicati dall’editor BPMN dell’Admin, il gruppo tecnico (predefinito `kie-server`) viene aggiunto automaticamente a ogni task umano nella versione pubblicata: non serve scriverlo nel diagramma, ma vale solo per le nuove pubblicazioni.

I parametri passati da una regola al completamento sono output del task. Non basta scrivere `esito` nel codice Java: l’output e il relativo mapping devono esistere nel BPMN, altrimenti il gateway può non ricevere il valore atteso.

<a id="accessi"></a>

## 4. Preparare azioni, permessi, Job e policy nell’Admin

Apri **Entità → progetto** dalla lista corrente. Evita vecchie schede lasciate aperte durante aggiornamenti della configurazione.

### 4.1 Regole e azioni

1. Crea le regole Java per Invia in revisione, Approva e Rifiuta. L’utilizzo delle regole associate ai pulsanti dell’item è **Azione**, valore tecnico `action`.
2. In “Azioni”, crea tre azioni di tipo **Custom** e collega ciascuna alla sua regola.
3. Usa nomi tecnici distinti, per esempio `inviaInRevisione`, `approvaProgetto`, `rifiutaProgetto`, e le corrispondenti etichette per il Client.
4. Se serve, seleziona i componenti obbligatori per l’azione. Questa impostazione non salva i dati e non completa il task da sola; implementa nella regola anche i controlli necessari per la decisione.

**Salva** senza regola usa il salvataggio standard; **Elimina** senza regola usa l’eliminazione standard. Una **Custom richiede una regola**. La regola collegata a Salva prevale sulla regola di creazione/salvataggio dell’entità (`securityRuleId`) e sostituisce il built-in: non usarla per una transizione se vuoi mantenere Salva come semplice persistenza.

### 4.2 Permessi e Job

1. Crea i permessi per redattore, revisore e lettore, selezionando i componenti leggibili e scrivibili.
2. Non rendere scrivibili tutti i campi al revisore se deve solo decidere l’esito.
3. Crea i Job: ciascuno deve includere sia i permessi necessari sia le azioni consentite.
4. Nel Job del redattore inserisci Invia in revisione, non Approva; in quello del revisore inserisci Approva e Rifiuta.
5. Se vuoi mantenere Salva o Elimina in una fase, includili esplicitamente nel Job di quella fase.

### 4.3 Policy e ACE

1. Crea una policy per ciascuna fase con accessi distinti.
2. Dentro ogni policy aggiungi le ACE: scegli il tipo di soggetto e il ruolo/profilo previsto, quindi associa il Job appropriato.
3. Usa “Chiunque” solo se l’accesso è davvero destinato a tutti i soggetti ammessi da quel contesto, non per risolvere un problema di visibilità.
4. Salva e controlla i riferimenti dopo modifiche a Job, permessi e azioni.

**Tre verifiche separate:** il campo deve essere nel layout per comparire; il permesso deve consentirne lettura/scrittura; l’azione deve essere nel Job autorizzato dalla policy corrente. Nessuna di queste configurazioni sostituisce le altre.

<a id="admin"></a>

## 5. Configurare il workflow Sinergia

1. Apri l’entità **progetto**, sezione **Workflow**, e crea un nuovo workflow.
2. Inserisci un nome tecnico, per esempio `workflow_progetto_approvazione`, e l’etichetta “Approvazione progetto”.
3. Seleziona il **Container** distribuito al passo 3.
4. Seleziona il **Processo**. Attendi il caricamento del diagramma e della sezione “Gestione dei nodi del Workflow”.
5. Per Start, Bozza, In revisione e i nodi finali seleziona la policy prevista. Configura anche etichetta italiana e inglese per i nodi rilevanti.
6. Salva il workflow.
7. Nella configurazione principale dell’entità, selezionalo nel campo **Workflow predefinito** e salva l’entità.
8. Controlla la pubblicazione corrente dell’entità e la sua disponibilità nell’applicazione Client interessata.

Per nodi tecnici che non rappresentano una fase interattiva, non inventare permessi operativi: verifica il percorso realmente eseguito. I nodi umani e lo Start devono avere una configurazione di accesso esplicita.

Cambiare soltanto l’etichetta di un nodo cambia il testo mostrato, non le transizioni. Cambiare il workflow predefinito non migra automaticamente le istanze già avviate.

<a id="avvio"></a>

## 6. Avviare una nuova istanza: attenzione al salvataggio

Nel codice attuale esistono due percorsi diversi:

| Operazione | Effetto |
| --- | --- |
| `sdk.saveItem(item)` | Salvataggio standard con validazione e gestione dei dati; non avvia il workflow e non completa un task. |
| `sdk.save(item, parameters)` su item nuovo, senza ID | Usa il percorso di creazione che salva l’item e avvia il processo, assegnando il primo task umano. |
| `sdk.save(item, parameters)` su item già esistente | Aggiorna l’item; non è un comando per avviare il workflow di un documento già salvato senza istanza. |
| `sdk.signal(item, workflowParams)` | Richiede un task valido, completa quello corrente e aggiorna lo stato persistito secondo il BPMN. |
| `sdk.sendSignal(item, "nome", null)` | Invia un segnale BPMN alla sola istanza dell'item (anche senza task umano) e riallinea subito l'item. Nome: lettere, cifre, `_`, `.`, `-`. Solo dati scalari come payload. |

**Procedura consigliata:** prepara un’azione separata di creazione con workflow, con una regola che controlli che l’item sia nuovo e utilizzi il percorso `sdk.save(item, parameters)`. L’item deve provenire dal normale form dell’entità, con contesto, container e processo valorizzati. L’azione deve essere autorizzata nella policy Start.

```
// Frammento per una regola di creazione con workflow.
// Non è una regola completa da incollare.
if (item.getId() != null) {
    throw new IllegalStateException(
        "Questa azione richiede un progetto nuovo."
    );
}
Item creato = sdk.save(item, parameters);
```

Integra questo percorso con le regole già presenti su titolo, validazione e creazione: non sostituire alla cieca una regola esistente. Il percorso di creazione `save` non è equivalente alla persistenza condivisa di `saveItem`; il titolo e gli altri comportamenti richiesti vanno verificati nel collaudo.

**Ordine importante:** se prima usi Salva/`saveItem`, l’item riceve un ID senza avviare il processo. Chiamare successivamente `save` non lo fa diventare una nuova creazione. Inoltre `signal` pubblico richiede già un task valido: non usarlo come avvio generico di un item senza workflow.

Alla creazione con workflow corretta, verifica l’esistenza dell’istanza, del task e della fase “Bozza”. Il primo avvio assegna il primo task umano; non dovrebbe saltarlo completandolo immediatamente.

<a id="cambio"></a>

## 7. Cambiare stato a runtime

Una transizione è un’azione Custom la cui regola chiama `sdk.signal`. Questo completa il task corrente; è il BPMN, non il nome del pulsante, a stabilire il nodo successivo.

### 7.1 Esempio di regola “Invia in revisione”

Crea una regola Java di utilizzo `action` chiamata esattamente `ProgettoInviaInRevisione` e collegala alla Custom omonima in etichetta. Il codice seguente presuppone un item salvato con workflow attivo e un percorso Bozza → In revisione.

```
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;

public class ProgettoInviaInRevisione {
    public Object run(Map parameters) throws Exception {
        List items = (List) parameters.get("itemList");
        if (items == null || items.size() != 1) {
            throw new IllegalStateException(
                "È richiesto un solo progetto."
            );
        }

        Item item = (Item) items.get(0);
        if (item.getId() == null
            || item.getWorkflowInstanceId() == null
            || item.getWorkflowTaskId() == null
            || item.getWorkflowTaskId().longValue() == 0L) {
            throw new IllegalStateException(
                "Il progetto non ha un task di workflow attivo."
            );
        }

        SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");

        // Salva i dati del form prima di completare il task.
        // Se la validazione fallisce, signal non viene chiamato.
        sdk.saveItem(item);

        Map workflowParams = new LinkedHashMap();
        workflowParams.put("esito", "INVIA");
        sdk.signal(item, workflowParams);

        Map result = new LinkedHashMap();
        result.put("messaggio",
            "Task completato. Riapri il progetto per verificare la fase.");
        return result;
    }
}
```

Nel percorso sequenziale Bozza → In revisione, `INVIA` non è necessario per scegliere una strada. Se vuoi conservarlo come variabile del processo, configura l’output/mapping anche sul task Bozza.

### 7.2 Approva e Rifiuta

Crea altre due regole usando lo stesso schema, ma cambia **nome della classe e nome della regola** e il valore passato:

| Classe/regola | Parametro | Risultato del BPMN di esempio |
| --- | --- | --- |
| `ProgettoApprova` | `workflowParams.put("esito", "APPROVA");` | Completa In revisione → gateway → End Approvato |
| `ProgettoRifiuta` | `workflowParams.put("esito", "RIFIUTA");` | Completa In revisione → gateway → End Rifiutato |

Autorizza queste due azioni soltanto nella policy della revisione. La stessa chiamata di completamento, eseguita su un altro task, non significa automaticamente “approva”: agisce sul task corrente e sul suo percorso.

### 7.3 Cosa avviene tecnicamente

1. Il Client richiede l’azione sull’item.
2. Il motore controlla se l’utente può eseguirla nella policy del nodo persistito.
3. La regola controlla e, se previsto, salva i dati.
4. `signal` assegna/avvia/completa il task a seconda che sia Ready, Reserved o InProgress.
5. jBPM esegue il percorso e le condizioni del BPMN.
6. Sinergia aggiorna il riepilogo del task nell’item; se il processo termina, registra una scheda finale.
7. Ricaricando l’item, si leggono fase, permessi e azioni del nuovo contesto.

**Non salvare un payload vecchio dopo signal.** Il completamento aggiorna lo stato persistito; l’oggetto Java originario e la risposta dell’azione possono non rappresentare già il nuovo task. Riapri il progetto. Salvataggio e transizione non sono una singola transazione atomica: un errore KIE dopo il salvataggio può lasciare i dati salvati senza avanzamento.

Il test della regola nell’Admin non sostituisce questa prova: manca il normale contesto di un item e il suo SDK di test è in sola lettura per le operazioni mutative. Non aspettarti che “Testa regola” completi un vero task.

<a id="diretta"></a>

## 8. Avviare direttamente un’azione nello stato corrente

Per “azione diretta” si può intendere un pulsante eseguibile mentre l’item si trova in una fase, senza cambiarla. È diverso dall’avanzamento.

### 8.1 Esempio: Acquisisci temperatura in Bozza

1. Crea la regola `ProgettoLeggiMeteo` e l’azione Custom `acquisisciTemperatura`, con una chiamata HTTP a un endpoint autorizzato, timeout e controllo degli errori; il servizio esterno deve essere configurato nel tuo ambiente.
2. Inserisci l’azione nel Job del redattore.
3. Assegna quel Job attraverso una ACE della policy del nodo Bozza.
4. Inserisci `temperaturaEsterna` nel layout e nei permessi pertinenti.
5. Nel Client apri un progetto in Bozza e premi “Acquisisci temperatura”.

Se la regola fa la chiamata REST e usa soltanto `sdk.saveItem(item)`, aggiorna il dato ma il progetto **resta in Bozza**. Per permettere la stessa azione in revisione, includila anche nel Job autorizzato dalla policy di quel nodo.

### 8.2 Richiamare un’altra regola da una regola

L’SDK espone `executeRule` e `executeAction`, ma nell’implementazione attuale `executeAction(name, item, parameters)` risolve **una regola per nome**: non equivale al click di un’azione configurata e non ripete la verifica della policy propria di quel pulsante. Non usarlo come scorciatoia per far eseguire azioni di altre fasi. L’autorizzazione e la correttezza della chiamata annidata devono essere garantite dalla regola esterna.

### 8.3 Saltare direttamente a un altro stato

`signal` non è un comando “vai al nodo X”. Per salti, ritorni in Bozza o riaperture, definisci percorsi e gateway nel BPMN, poi completa il task con i parametri previsti. Non modificare a mano `taskSummary`, task ID o nome del nodo nel database.

<a id="automatiche"></a>

## 9. Eseguire un’azione automaticamente entrando in uno stato

Associare un’azione al Job di un nodo la rende disponibile all’utente: **non la esegue automaticamente all’ingresso**.

Se vuoi un automatismo, progetta nel BPMN un’attività di servizio o script lungo il percorso, per esempio:

```
Bozza → Attività automatica “Invia notifica” → In revisione
```

Quell’attività richiede un’implementazione e un collegamento al servizio/regola da eseguire, con autenticazione e gestione degli errori. La sola schermata Workflow Sinergia non crea questo collegamento e non offre, nei campi verificati, un’associazione “esegui questa Custom all’ingresso”.

Per una prima configurazione è più semplice fare l’operazione nella regola di transizione prima di `signal`. Se l’operazione fallisce e la regola interrompe l’esecuzione, il task non viene completato. Le chiamate esterne già riuscite non vengono annullate automaticamente: per effetti reali, come invii o pagamenti, progetta idempotenza e recupero.

<a id="collaudo"></a>

## Dati ed esiti del processo

- Le variabili `sinergiaItemId`, `sinergiaEntityName`, `sinergiaCollection`, `sinergiaTenantId` ed `esito` vengono dichiarate automaticamente alla pubblicazione dall'editor, se mancano (solo nella copia inviata a KIE; quelle già presenti restano con il loro tipo). Vanno invece dichiarate a mano le variabili dei legami dati e, per processi non pubblicati dall'editor, anche queste: KIE ignora in silenzio quelle non dichiarate.
- Nel workflow, sezione «Dati del processo»: legare una proprietà dell'entità a una variabile (nomi con lettere, cifre e _; non iniziare per `sinergia`, `esito` è riservato).
- Nell'azione, campo «Esito per il workflow»: valore passato come `esito` quando la regola completa il task; usarlo nelle condizioni dei gateway.
- A processo concluso, il campo `workflowOutcome` dell'item contiene il nome del nodo End raggiunto. Per mostrarlo o filtrarlo nel Client serve una proprietà con quel nome.
- Ogni nodo End deve avere una policy: senza, l'item chiuso non è accessibile.

## Attese e segnali

- **Attese non umane**: timer, segnali e messaggi non hanno un task. L'item mostra stato «Waiting» e il nome del nodo di attesa; i permessi e le azioni vengono dalla policy configurata su quel nodo (nodo senza policy = accesso negato). Configurare nel workflow anche i nodi di attesa (timer, evento intermedio) e i nodi End.
- **Azione «Invia segnale»**: azione Custom la cui regola chiama `sdk.sendSignal(item, "riprendi", null);`. Il segnale raggiunge solo l'istanza dell'item. L'azione va concessa nella policy del nodo di attesa.
- **Riallineamento**: l'item torna allo stato reale di KIE (nuovo task, nuova attesa, chiusura) all'apertura del dettaglio e, per i processi pubblicati dall'editor, a ogni avanzamento tramite un listener nel KJAR che avvisa l'engine (`/internal/workflow/callback`). KIE deriva dal segreto condiviso `WORKFLOW_CALLBACK_TOKEN` un token specifico per il tenant; l'engine rifiuta token globali o firmati per un altro tenant. In sviluppo il segreto compare nella riga di comando di KIE. I KJAR già distribuiti con il listener precedente vanno rigenerati e ridistribuiti; nel frattempo resta il riallineamento all'apertura del dettaglio.
- **Scadenze**: un timer di confine interrompente su un task chiude l'item al nodo End collegato; un sotto-processo evento con avvio a segnale annulla il processo.
- **Vincoli BPMN verificati**: il start event del sotto-processo evento deve avere `isInterrupting="true"` esplicito (senza, il segnale non lo attiva); le variabili `sinergia*` devono essere dichiarate, altrimenti il callback non trova l'item.
- **Limiti**: le liste non riallineano gli item; i container pubblicati prima di questa funzione non hanno il listener; su Rocky servono le proprietà `sinergia.callback.url` e `sinergia.callback.token` nella JVM di KIE (non ancora configurate).

## 10. Checklist di collaudo e diagnosi

1. Usa un nuovo progetto di prova e un BPMN distribuito correttamente.
2. Avvialo con il percorso di creazione con workflow: verifica che abbia istanza e task in Bozza.
3. Come redattore verifica campi, Salva e Invia in revisione. Approva/Rifiuta non devono comparire.
4. Esegui un’azione diretta: verifica che aggiorni il dato senza cambiare fase.
5. Salva senza transizione: il progetto deve restare in Bozza.
6. Invia in revisione: riapri l’item e verifica nuova fase e nuove azioni.
7. Come revisore verifica l’accesso e il fatto che i campi non autorizzati non siano scrivibili.
8. Approva un progetto e rifiutane un altro. Verifica entrambi gli End e l’accesso finale.
9. Prova un dato non valido: la regola non deve completare il task se il salvataggio/controllo fallisce.
10. Verifica anche che una richiesta di azione non autorizzata venga respinta dal server, non soltanto nascosta dal Client.

| Problema | Controllo |
| --- | --- |
| Il processo non compare nell’Admin | Container avviato, deploy riuscito, Process ID e configurazione KIE per il tenant. |
| Il nodo non carica o non si riconosce | Nodi del processo distribuito coerenti con quelli salvati nel workflow Sinergia. |
| L’azione non compare | Fase reale, policy del nodo, ACE applicabile, Job corrente, azione nel Job, eventuali condizioni frontend. |
| Azione visibile ma negata | Stato cambiato nel frattempo, Client non ricaricato oppure ambito autorizzativo non coerente; il server usa il nodo persistito. |
| Il campo manca | Layout, permesso leggibile e definizione corrente del componente. |
| “Task ID nullo” | Item salvato senza workflow oppure mancato avvio. Un salvataggio normale non crea il task. |
| Approva non prende il ramo atteso | Nome/valore di esito, output del task, mapping alla variabile e condizione del gateway. |
| Dopo l’azione vedo ancora lo stato precedente | Riaprire l’item e controllare il dato persistito prima di ripetere la transizione. |
| Dopo una modifica a Job mancano le nuove azioni | Definizioni correnti e riferimenti della policy/ACE; evitare nomi duplicati e configurazioni aperte su versioni storiche. |

<a id="limiti"></a>

## 11. Limiti e modifiche successive

- **Preferisci processi sequenziali:** il servizio di avanzamento verificato seleziona il primo task pronto; non presumere che rami paralleli e più task umani simultanei siano gestiti correttamente senza una verifica dedicata.
- **Policy finali:** verifica l’effettiva consultabilità dopo il completamento. Non limitarti a controllare che jBPM mostri End; accesso finale e riepilogo nell’item devono essere coerenti.
- **Versioni:** conserva container/processi necessari alle istanze aperte. Il servizio usa anche la definizione corrente del workflow predefinito per risolvere nodi: sostituirla con una struttura diversa mentre ci sono istanze attive può romperne l’avanzamento.
- **Migrazione:** pianifica separatamente il passaggio dei vecchi progetti al nuovo processo. Non correggere le istanze con aggiornamenti manuali al database.
- **Retry:** prima di ripetere un’azione dopo timeout, rileggi fase e task. La richiesta potrebbe essere stata eseguita anche se il Client non ha ricevuto la risposta.

**Regola pratica finale:** il BPMN stabilisce dove si può andare; la policy del nodo stabilisce chi può operare; il Job stabilisce quali azioni e permessi sono concessi; la regola dell’azione esegue il lavoro. Solo la chiamata esplicita di avanzamento completa il task e cambia fase.Documento autosufficiente, stampabile dal browser anche in PDF. Non contiene credenziali né modifica l’applicazione.
