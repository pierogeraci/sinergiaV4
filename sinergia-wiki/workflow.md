# Workflow: servizi e configurazione

[Indice](README.md) · [Manuale operativo completo](manuale-workflow-sinergia.html)

## Due integrazioni distinte

Business Central progetta/builda/distribuisce BPMN/KJAR e offre
API amministrative utenti. KIE Server esegue processi e task.
Namespace engine: `it.csa.sinergia.engine`.
Non confondere l'amministrazione `/users` con avvio `/processes`.

| Port | Adapter | Factory |
| --- | --- | --- |
| WorkflowEngineOutputPort | JbpmWorkflowEngine | KieServicesClientFactory |
| JbpmnOutputPort | JbpmnAdapter | BusinessCentralClientFactory |

Configurazioni correnti: `KieServerConfig`, `BusinessCentralServerConfig`
nel database `SinergiaEngine`, per tenant esplicito.
URL server REST, credenziali, container/process ID e utente tecnico
provengono da configurazione sicura. Niente fallback al tenant tecnico.
Factory usa caching per tenant: dopo variazioni verificare invalidazione,
non presumere aggiornamento immediato del client.

## KIE Server

La factory costruisce `KieServicesClient` con REST e marshaller JSON.
Client specializzati: ProcessServicesClient, UserTaskServicesClient,
QueryServicesClient, UIServicesClient.

| Funzione | Contratto |
| --- | --- |
| `startProcess(containerId, processId, params, tenantId)` | Restituisce ID istanza |
| `getProcessInstance` | Optional dell'istanza secondo disponibilità |
| `isProcessCompleted`, `isProcessAborted` | Confronto con stato tecnico KIE |
| `getReadyTasks` | Task Ready per istanza |
| `getReservedTasks` | Task Reserved per istanza |
| `getTaskById` | Dettaglio task |
| `getProcessDefinitionNodes` | Nodi della definizione distribuita |
| `getProcessInstanceImage` | Immagine runtime dell'istanza |
| `getProcessImage` | Immagine definizione |
| `getDeployedProcesses` | Definizioni deployate, selezione della versione più recente e mapping a ProcessDefinitionModel |

Flusso per operazione: tenant→factory→client specializzato→REST KIE→
modello nativo/Optional o TechnicalException con codice dedicato.
Le immagini sono String restituite dal servizio, normalmente SVG/
formato previsto dal client: non decodificare come Base64 senza
verificarne il formato.

HTTP 200 può contenere `type=FAILURE`, per esempio container assente.
La verifica deve includere catalogo container, avvio del container,
Process ID, deploy e istanza reale; healthcheck o sola porta non basta.

Su Replit istanze, task e timer KIE sono persistiti in PostgreSQL
(`sinergia_jbpm`) e sopravvivono al riavvio: vedi
[Persistenza delle istanze KIE](persistenza-kie.md).

## Business Central: gestione utenti

JbpmnAdapter usa `java.net.http.HttpClient`, ObjectMapper e Basic Auth:
header `Authorization: Basic <credenziali-codificate>` costruito
a runtime, mai pubblicato.

| Metodo | Endpoint relativo | Input/output |
| --- | --- | --- |
| `createUser(String newUserName, String tenantId)` | POST `/users` | JSON con nome utente, void/esito errore |
| `deleteUser(String userToDelete, String tenantId)` | DELETE `/users/{username}` | void/esito errore |
| `getAllUsers(String tenantId)` | GET `/users` | String[] convertito in List<String> |

L'adapter considera successo HTTP 200 nei percorsi descritti.
Base URL e slash devono essere normalizzati: una composizione
`baseUrl + "users/"` senza slash produce endpoint invalido.
Verificare il base path REST della distribuzione Business Central;
questi percorsi non sono URL aziendali.

Errori HTTP→WebApplicationException→HttpExceptionTranslator;
I/O, parsing e runtime→TechnicalException, codici per create/delete/list.
Il provisioning utente non prova che possa eseguire qualsiasi task:
actor/group KIE e ACE applicative restano due livelli.

## Configurare e avviare un processo

La [guida HTML](manuale-workflow-sinergia.html) conserva tutta la
procedura: progettazione sequenziale, BPMN, output/mapping `esito`,
build/deploy, azioni/permessi/Job/ACE, workflow Admin, avvio,
transizioni, azioni senza cambio fase, automatismi e checklist.

L'Admin non disegna BPMN. Seleziona container/processo già distribuiti,
carica nodi e diagramma, collega policy e label. Salvare workflow e
selezionarlo come default prima della pubblicazione.
Le label cambiano testo, non grafo; default nuovo non migra istanze.

### Salvataggio e task

`saveItem` salva senza workflow. `save` su nuovo avvia il percorso
creazione e primo task; su esistente aggiorna soltanto.
`signal` richiede task valido, assegna/avvia/completa secondo stato
Ready/Reserved/InProgress e riallinea taskSummary persistito.
Il BPMN sceglie il nodo successivo. Il primo task pronto è quello
selezionato dal servizio attuale: processi paralleli richiedono
collaudo dedicato.

`assignTask` conserva proprietario applicativo come profilo,
mentre il task KIE può essere assegnato all'utente tecnico.
L'avanzamento aggiorna riepilogo/finale; ricaricare l'Item.
Save e signal non sono una transazione unica: errore KIE dopo
save può lasciare dati salvati ma fase invariata.

## Compatibilità e diagnosi

Conservare container e definizioni necessari alle istanze aperte.
Il default vale solo per le nuove pratiche: le pratiche esistenti risolvono
la configurazione tramite il proprio container e processo, senza migrazione
automatica e senza ripiego sul nuovo default.

L'Admin impedisce l'eliminazione e il salvataggio sostitutivo di un workflow
quando risultano pratiche aperte dell'entità oppure istanze KIE attive o
sospese nel container collegate a pratiche della stessa entità.
Per il solo aggiornamento che conserva **sia container sia identificativo del
processo**, le pratiche mai avviate (senza riepilogo e senza ID di istanza)
non bloccano il salvataggio: all'avvio useranno la configurazione aggiornata.
Un riepilogo parziale o un'attesa automatica non equivale a un mancato avvio
e resta protetto. Eliminazione e cambio di container o processo mantengono
il blocco anche per le pratiche non avviate.
Il controllo avviene prima di modificare configurazioni,
relazioni o eventi e non applica i filtri di visibilità dell'utente.
Anche il salvataggio in-place è protetto: il salvataggio del workflow
sostituisce la configurazione, non è una semplice modifica dell'etichetta.

Per cambiare versione, creare un workflow con un container distinto, impostarlo
come predefinito e conservare quello precedente fino alla chiusura delle
pratiche. Due configurazioni della stessa entità non possono indicare la stessa
coppia container/processo. Non riutilizzare container di versioni in uso.
Le modifiche ai workflow passano dalle rispettive schede, non dal salvataggio
aggregato dell'entità.

Dopo la chiusura o l'annullamento, la scheda terminale persistita e l'assenza
di istanze attive/sospese consentono nuovamente la rimozione o sostituzione.
Rimane il divieto di eliminare il workflow predefinito: sceglierne prima un altro.
Se MongoDB o KIE non permettono di verificare l'utilizzo, l'operazione viene
negata senza modifiche e l'Admin invita a riprovare.
Reapertura/ritorno deve avere percorso BPMN, non modifica manuale
di task ID o proprietà `stato`.

Prima di retry dopo timeout rileggere fase e task. Automatismi
richiedono service/script task e autenticazione/error handling;
un'azione nel Job non è un hook di ingresso.
Con notifiche o integrazioni esterne progettare idempotenza.

Il processo illustrativo non è stato installato o eseguito;
la descrizione dell'adapter è verifica statica, non collaudo KIE.