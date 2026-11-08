# JBPM – Business-Central Integration

## Scopo
Descrivere il modulo di integrazione tra **ZoonEngine** e **JBPM Business Central**, utilizzato per la gestione amministrativa degli utenti JBPM (creazione, cancellazione, interrogazione).  
La documentazione riflette fedelmente il comportamento osservabile nelle classi `JbpmnAdapter` e `BusinessCentralClientFactory`.

---

## Contesto architetturale
L’integrazione con **JBPM Business Central** è collocata nell’**Infrastructure Layer**, nel package:

- `it.hndigee.zoonengine.infrastructure.jbpmn`

Segue il paradigma **Port / Adapter**:

- **Output Port**: `JbpmnOutputPort`
- **Adapter**: `JbpmnAdapter`
- **Factory multitenant**: `BusinessCentralClientFactory`

L’integrazione utilizza **API REST di Business Central** tramite client HTTP standard (`java.net.http.HttpClient`), con autenticazione **Basic Auth**.

La configurazione per tenant è recuperata tramite documenti di configurazione:
- `JbpmServerConfigDocument`

---

## Responsabilità

### BusinessCentralClientFactory
- Recupero della configurazione Business Central per tenant.
- Fornitura di:
  - URL base del servizio Business Central;
  - credenziali di accesso (username/password).
- Isolamento della logica di configurazione multitenant dall’adapter.

---

### JbpmnAdapter
Implementa tutte le funzioni esposte da `JbpmnOutputPort` e rappresenta l’unico punto di integrazione tra ZoonEngine e Business Central.

Responsabilità principali:
- costruzione delle richieste HTTP REST verso Business Central;
- gestione dell’autenticazione Basic;
- gestione delle risposte HTTP;
- traduzione degli errori HTTP in eccezioni di dominio/tecniche.

---

## Funzionalità esposte

### Gestione utenti JBPM

#### Creazione utente
- **Metodo**: `createUser(String newUserName, String tenantId)`
- **Endpoint Business Central**: `POST /users`
- **Payload**: JSON con nome utente
- **Comportamento**:
  - invio richiesta HTTP POST;
  - verifica `statusCode == 200`;
  - in caso di errore HTTP → traduzione in eccezione.

---

#### Cancellazione utente
- **Metodo**: `deleteUser(String userToDelete, String tenantId)`
- **Endpoint Business Central**: `DELETE /users/{username}`
- **Comportamento**:
  - invio richiesta HTTP DELETE;
  - verifica `statusCode == 200`;
  - in caso di errore HTTP → traduzione in eccezione.

---

#### Recupero lista utenti
- **Metodo**: `getAllUsers(String tenantId)`
- **Endpoint Business Central**: `GET /users`
- **Response**: lista di stringhe (nomi utenti)
- **Comportamento**:
  - invio richiesta HTTP GET;
  - parsing della risposta JSON in `List<String>`;
  - in caso di errore HTTP → traduzione in eccezione.

---

## Gestione autenticazione
L’autenticazione verso Business Central avviene tramite:
- **Basic Authentication**
- Header `Authorization: Basic <base64(username:password)>`

La costruzione dell’header di autenticazione è centralizzata all’interno dell’adapter.

---

## Gestione degli errori

### Errori HTTP
Gli errori HTTP restituiti da Business Central:
- generano una `WebApplicationException`;
- vengono intercettati e tradotti tramite `HttpExceptionTranslator`.

La traduzione produce:
- eccezioni coerenti con il modello di error handling di ZoonEngine;
- messaggi contestualizzati all’operazione eseguita.

---

### Errori tecnici
Errori non HTTP (I/O, parsing, runtime):
- generano una `TechnicalException`;
- includono un **error code** specifico, ad esempio:
  - `TECHNICAL_ERROR_CREATING_USER_ERROR_CODE`
  - `TECHNICAL_ERROR_DELETING_USER_ERROR_CODE`
  - `TECHNICAL_ERROR_RETRIEVING_USER_ERROR_CODE`

---

## Flussi

### Flusso – Creazione utente JBPM

```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Adapter as JbpmnAdapter
    participant Factory as BusinessCentralClientFactory
    participant BC as Business Central REST API

    App->>Adapter: createUser(username, tenantId)
    Adapter->>Factory: getClientForTenant(tenantId)
    Factory-->>Adapter: JbpmServerConfigDocument
    Adapter->>BC: POST /users (Basic Auth)
    BC-->>Adapter: HTTP 200 / error
    Adapter-->>App: void / exception
```

### Flusso – Cancellazione utente JBPM
```mermaid
sequenceDiagram
    participant App
    participant Adapter as JbpmnAdapter
    participant Factory as BusinessCentralClientFactory
    participant BC as Business Central REST API

    App->>Adapter: deleteUser(username, tenantId)
    Adapter->>Factory: getClientForTenant(tenantId)
    Factory-->>Adapter: JbpmServerConfigDocument
    Adapter->>BC: DELETE /users/{username}
    BC-->>Adapter: HTTP 200 / error
    Adapter-->>App: void / exception
```

### Flusso – Recupero lista utenti JBPM
```mermaid
sequenceDiagram
    participant App
    participant Adapter as JbpmnAdapter
    participant Factory as BusinessCentralClientFactory
    participant BC as Business Central REST API

    App->>Adapter: getAllUsers(tenantId)
    Adapter->>Factory: getClientForTenant(tenantId)
    Factory-->>Adapter: JbpmServerConfigDocument
    Adapter->>BC: GET /users
    BC-->>Adapter: JSON array / error
    Adapter-->>App: List<String> / exception
```


