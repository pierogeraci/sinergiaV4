# 1. JBPM – Workflow Engine Integration

## 2. Scopo
Fornire una descrizione strutturata del modulo di integrazione tra ZoonEngine e JBPM/Business Central per la gestione degli utenti del motore di workflow, evidenziando ruoli, responsabilità tecniche, configurazione multi-tenant e interazioni REST.

## 3. Contesto architetturale
L’integrazione JBPM è collocata nell’Infrastructure Layer, nel package `infrastructure.jbpmn`, e implementa il pattern Port/Adapter:

- **Output Port**: `JbpmnOutputPort`, definito nell’application layer.
- **Adapter**: `JbpmnAdapter`, che realizza l’integrazione REST con JBPM/Business Central.
- **Factory di configurazione**: `BusinessCentralClientFactory`, incaricata di fornire per ogni tenant la configurazione del server JBPM e gestire il caching delle configurazioni.

L’interazione con JBPM avviene tramite API REST basate su `HttpClient` Java 11, autenticazione Basic costruita runtime e formati JSON gestiti tramite `ObjectMapper`. La configurazione per tenant è rappresentata da `JbpmServerConfigDocument`.

## 4. Responsabilità

### 4.1 BusinessCentralClientFactory
- Recupera la configurazione JBPM per un tenant attraverso il servizio `ZoonWorkflowManagerConfigService`.
- Mantiene una cache interna per evitare accessi ripetuti al database di configurazione.
- Fornisce all’adapter informazioni su:
  - URL dell’istanza JBPM/Business Central per tenant,
  - credenziali di accesso,
  - parametri tecnici necessari alle chiamate REST.

### 4.2 JbpmnAdapter
- Implementa `JbpmnOutputPort`.
- Gestisce il ciclo di vita degli utenti lato JBPM attraverso tre operazioni principali:
  - **createUser**: provisioning utente sul motore JBPM del tenant.
  - **deleteUser**: rimozione dell’utente dal motore.
  - **getAllUsers**: recupero della lista utenti registrati sul motore.
- Esegue richieste HTTP verso gli endpoint `/users` dell’istanza JBPM del tenant.
- Traduce errori HTTP in eccezioni applicative tramite `HttpExceptionTranslator`.
- Applica codici di errore dedicati per errore tecnico di creazione, cancellazione e recupero.

## 5. Dettagli implementativi
- L’adapter utilizza `BusinessCentralClientFactory` per ottenere la configurazione JBPM associata al tenant.
- Le chiamate verso JBPM sono effettuate tramite:
  - `HttpClient.newHttpClient()`,
  - header `Authorization: Basic <base64(username:password)>`,
  - formato JSON per input/output.
- Gli endpoint utilizzati, così come dedotti dal codice:
  - **POST** `<baseUrl>/users` per creare un utente.
  - **DELETE** `<baseUrl>users/{username}` per rimuovere un utente.
  - **GET** `<baseUrl>/users` per recuperare tutti gli utenti.
- La risposta è considerata valida esclusivamente con codice HTTP **200**.
- La lista utenti è deserializzata come `String[]`, poi convertita in `List<String>`.

## 6. Flussi

### 6.1 Flusso – Creazione utente JBPM

```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Adapter as JbpmnAdapter
    participant Factory as BusinessCentralClientFactory
    participant JBPM as JBPM/Business Central

    App->>Adapter: createUser(newUserName, tenantId)
    Adapter->>Factory: getClientForTenant(tenantId)
    Factory-->>Adapter: JbpmServerConfigDocument

    Adapter->>Adapter: build Basic Auth header
    Adapter->>JBPM: POST <baseUrl>/users { name: newUserName }
    JBPM-->>Adapter: HTTP 200

    Adapter-->>App: user created
```

### 6.2 Flusso – Cancellazione utente JBPM
```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Adapter as JbpmnAdapter
    participant Factory as BusinessCentralClientFactory
    participant JBPM as JBPM/Business Central

    App->>Adapter: deleteUser(userToDelete, tenantId)
    Adapter->>Factory: getClientForTenant(tenantId)
    Factory-->>Adapter: JbpmServerConfigDocument

    Adapter->>Adapter: build Basic Auth header
    Adapter->>JBPM: DELETE <baseUrl>/users/{userToDelete}
    JBPM-->>Adapter: HTTP 200

    Adapter-->>App: user deleted
```

### 6.3 Flusso – Recupero lista utenti JBPM
```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Adapter as JbpmnAdapter
    participant Factory as BusinessCentralClientFactory
    participant JBPM as JBPM/Business Central

    App->>Adapter: getAllUsers(tenantId)
    Adapter->>Factory: getClientForTenant(tenantId)
    Factory-->>Adapter: JbpmServerConfigDocument

    Adapter->>Adapter: build Basic Auth header
    Adapter->>JBPM: GET <baseUrl>/users
    JBPM-->>Adapter: HTTP 200 + JSON array

    Adapter-->>App: List<String> users
```
