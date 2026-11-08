# 1. JBPM – Workflow Engine Integration (Workflow Management)

## 2. Scopo
Descrivere il modulo di integrazione tra ZoonEngine e il motore JBPM/KIE Server per la gestione dei workflow: avvio processi, interrogazione dello stato, gestione task, analisi delle definizioni di processo, recupero nodi e immagini.  
La documentazione riflette fedelmente il comportamento osservabile nelle classi `JbpmWorkflowEngine` e `KieServicesClientFactory`.

## 3. Contesto architetturale
La gestione workflow è collocata nell’Infrastructure Layer all’interno del package `infrastructure.workflow`.  
Segue il paradigma Port/Adapter:

- **Output Port**: `WorkflowEngineOutputPort`
- **Adapter**: `JbpmWorkflowEngine`
- **Factory multitenant**: `KieServicesClientFactory`

Per ogni richiesta, l’adapter ottiene un’istanza di `KieServicesClient` specifica per tenant, configurata tramite `JbpmServerConfigDocument`.  
Il client fornisce accesso ai servizi REST nativi di JBPM:

- `ProcessServicesClient`
- `UserTaskServicesClient`
- `QueryServicesClient`
- `UIServicesClient`

La configurazione per tenant è caricata tramite `ZoonWorkflowManagerConfigService` e cache-izzata in modo thread-safe.

## 4. Responsabilità

### 4.1 KieServicesClientFactory
- Recupero della configurazione JBPM per tenant.
- Costruzione del `KieServicesClient` tramite configurazione REST (URL e credenziali).
- Memorizzazione in cache del client per evitare creazioni ripetute.
- Impostazione del marshaller JSON per la serializzazione/deserializzazione delle entità JBPM.

### 4.2 JbpmWorkflowEngine
Implementa tutte le funzioni offerte da `WorkflowEngineOutputPort`:

#### Avvio e interrogazione delle istanze
- **startProcess**: avvia una nuova istanza e restituisce l’ID.
- **getProcessInstance**: recupera un’istanza tramite ID, con `Optional` in caso di assenza.
- **isProcessCompleted** / **isProcessAborted**: verifica lo stato dell’istanza confrontandolo con le costanti del motore.

#### Task Management
- **getReadyTasks**: task in stato *Ready* per una specifica istanza.
- **getReservedTasks**: task in stato *Reserved*.
- **getTaskById**: recupero task tramite ID.

#### Workflow Analysis
- **getProcessDefinitionNodes**: restituisce i nodi della process definition.
- **getProcessInstanceImage**: immagine della specifica istanza (diagramma runtime).
- **getProcessImage**: immagine della definizione del processo.
- **getDeployedProcesses**: elenco delle definizioni deployate, con selezione automatica della versione più recente e mappatura in `ProcessDefinitionModel`.

## 5. Dettagli implementativi
- Ogni operazione parte dal recupero del `KieServicesClient` tramite factory, basato sul valore `tenantId`.
- I client specializzati (ProcessServices, UserTaskServices, QueryServices, UI Services) sono ottenuti direttamente dal `KieServicesClient`.
- Le risposte del motore sono restituite come modelli JBPM nativi oppure come `Optional<T>`.
- Gli errori in ogni operazione generano `TechnicalException` con codici specifici per la tipologia di funzione.
- Le immagini dei processi sono fornite come stringhe (tipicamente Base64 o SVG), senza interpretazione da parte del modulo.

## 6. Flussi

### 6.1 Flusso – Avvio di un processo

```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Engine as JbpmWorkflowEngine
    participant Factory as KieServicesClientFactory
    participant Kie as KieServicesClient
    participant Proc as ProcessServicesClient

    App->>Engine: startProcess(containerId, processId, params, tenantId)
    Engine->>Factory: getClientForTenant(tenantId)
    Factory-->>Engine: KieServicesClient
    Engine->>Kie: getServicesClient(ProcessServicesClient.class)
    Kie-->>Engine: ProcessServicesClient
    Engine->>Proc: startProcess(containerId, processId, params)
    Proc-->>Engine: processInstanceId
    Engine-->>App: processInstanceId
```

### 6.2 Flusso – Recupero istanza di processo
```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Engine as JbpmWorkflowEngine
    participant Factory as KieServicesClientFactory
    participant Kie as KieServicesClient
    participant Proc as ProcessServicesClient

    App->>Engine: getProcessInstance(instanceId, tenantId)
    Engine->>Factory: getClientForTenant(tenantId)
    Factory-->>Engine: KieServicesClient
    Engine->>Kie: getServicesClient(ProcessServicesClient.class)
    Kie-->>Engine: ProcessServicesClient
    Engine->>Proc: getProcessInstance(containerId, instanceId)
    Proc-->>Engine: ProcessInstance?
    Engine-->>App: Optional<ProcessInstance>
```

### 6.3 Flusso – Recupero task Ready / Reserved
```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Engine as JbpmWorkflowEngine
    participant Factory as KieServicesClientFactory
    participant Kie as KieServicesClient
    participant Tasks as UserTaskServicesClient

    App->>Engine: getReadyTasks(processInstanceId, tenantId)
    Engine->>Factory: getClientForTenant(tenantId)
    Factory-->>Engine: KieServicesClient
    Engine->>Kie: getServicesClient(UserTaskServicesClient.class)
    Kie-->>Engine: UserTaskServicesClient
    Engine->>Tasks: findTasksByStatusByProcessInstanceId(...)
    Tasks-->>Engine: List<TaskSummary>
    Engine-->>App: List<TaskSummary>

```
### 6.4 Flusso – Recupero nodi della process definition
```mermaid
sequenceDiagram
    participant App
    participant Engine as JbpmWorkflowEngine
    participant Factory as KieServicesClientFactory
    participant Kie as KieServicesClient
    participant Proc as ProcessServicesClient

    App->>Engine: getProcessDefinitionNodes(containerId, processId, tenantId)
    Engine->>Factory: getClientForTenant(tenantId)
    Factory-->>Engine: KieServicesClient
    Engine->>Kie: getServicesClient(ProcessServicesClient.class)
    Kie-->>Engine: ProcessServicesClient
    Engine->>Proc: getProcessDefinition(containerId, processId)
    Proc-->>Engine: ProcessDefinition
    Engine-->>App: List<NodeDefinition>
```

### 6.5 Flusso – Recupero immagine processo / istanza

```mermaid
sequenceDiagram
    participant App
    participant Engine as JbpmWorkflowEngine
    participant Factory as KieServicesClientFactory
    participant Kie as KieServicesClient
    participant UI as UIServicesClient

    App->>Engine: getProcessInstanceImage(containerId, instanceId, tenantId)
    Engine->>Factory: getClientForTenant(tenantId)
    Factory-->>Engine: KieServicesClient
    Engine->>Kie: getServicesClient(UIServicesClient.class)
    Kie-->>Engine: UIServicesClient
    Engine->>UI: getProcessInstanceImage(containerId, instanceId)
    UI-->>Engine: imageString?
    Engine-->>App: Optional<String>
```

### 6.6 Flusso – Recupero processi deployati
```mermaid
sequenceDiagram
    participant App
    participant Engine as JbpmWorkflowEngine
    participant Factory as KieServicesClientFactory
    participant Kie as KieServicesClient
    participant Query as QueryServicesClient

    App->>Engine: getDeployedProcesses(tenantId)
    Engine->>Factory: getClientForTenant(tenantId)
    Factory-->>Engine: KieServicesClient
    Engine->>Kie: getServicesClient(QueryServicesClient.class)
    Kie-->>Engine: QueryServicesClient
    Engine->>Query: findProcesses(...)
    Query-->>Engine: List<ProcessDefinition>
    Engine->>Engine: selezione versione più recente + mapping
    Engine-->>App: List<ProcessDefinitionModel>
```