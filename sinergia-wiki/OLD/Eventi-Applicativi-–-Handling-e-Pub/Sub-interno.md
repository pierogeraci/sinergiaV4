# 1. Eventi Applicativi – Handling e Pub/Sub interno

## 2. Scopo
Descrivere il funzionamento del sistema di eventi applicativi di ZoonEngine, la gestione della pubblicazione tramite adapter infrastrutturale e il modello dei listener di dominio, sincroni e asincroni.

## 3. Contesto architetturale
ZoonEngine utilizza un sistema di eventi interno basato su Spring.  
Il modello segue l’architettura esagonale:

- L’application layer genera eventi tramite un output port dedicato.
- L’infrastructure layer pubblica gli eventi tramite `EventHandlerAdapter`, utilizzando lo Spring Event Publisher e persistendo gli eventi nell’event store.
- Il dominio contiene listener nel package `domain.event.listener`, che reagiscono agli eventi applicativi implementando contratti dedicati.

Il sistema implementa un meccanismo di Pub/Sub locale alla JVM.

## 4. Responsabilità

### 4.1 EventHandlerAdapter
- Implementa l’output port responsabile della pubblicazione degli eventi.
- Converte un evento del dominio in documento persistibile tramite mapper interno.
- Salva l’evento nell’event store del tenant tramite `EventStoreOutputPort`.
- Pubblica l’evento nel sistema Spring tramite `ApplicationEventPublisher`.
- Fornisce un unico entrypoint per generazione, tracciamento e notifica degli eventi.

### 4.2 Listener di dominio
- Componenti Spring nel package `domain.event.listener`.
- Implementano una delle due interfacce contrattuali:
  - **ZoonSyncEventListener** → esecuzione sincrona nel thread corrente.
  - **ZoonAsyncEventListener** → esecuzione asincrona, demandata a thread separati o pipeline esterne.
- Ricevono l’evento tramite meccanismi Spring.
- Deserializzano il payload utilizzando `ObjectMapper`.
- Validano il contenuto e applicano la logica applicativa prevista dal dominio.
- Aggiornano lo stato dell’evento (processato/errore) tramite `EventStoreOutputPort`.
- Gestiscono eccezioni traducendole in errori applicativi coerenti.

## 5. Dettagli implementativi
- La pubblicazione tramite Spring Events è sincrona; l’asincronia dipende dal tipo di listener utilizzato.
- La rappresentazione persistita dell’evento è gestita come `EventDocument`.
- Il tracciamento degli stati dell’evento (created, processed, error) è delegato all’event store.
- I listener ricevono dati in formato strutturato e li convertono in oggetti di dominio tramite `ObjectMapper`.
- Le classi di evento estendono un tipo base comune con metadati come id, tipo e tenant.

## 6. Flussi

### 6.1 Flusso A – Persistenza + pubblicazione evento (publishAndPersist)

```mermaid
sequenceDiagram
    participant App as Application Layer
    participant Adapter as EventHandlerAdapter
    participant Store as EventStoreOutputPort
    participant Spring as Spring Event Publisher
    participant Listener as Domain Event Listener

    App->>Adapter: publishAndPersist(event)

    Adapter->>Adapter: map to EventDocument
    Adapter->>Store: persist(eventDocument, tenantId)
    Store-->>Adapter: OK

    Adapter->>Spring: publishEvent(event)
    Spring-->>Listener: dispatch event

    Listener->>Listener: deserialize + validate
    Listener->>Store: update status (processed | error)
```

6.2 Flusso B – Pubblicazione interna Spring (publishEvent)
```mermaid
sequenceDiagram
    participant Source as Caller (Domain or Application)
    participant Adapter as EventHandlerAdapter
    participant Spring as Spring Event Publisher
    participant Listener as Domain Event Listener

    Source->>Adapter: publishEvent(event)
    Adapter->>Spring: publishEvent(event)

    Spring-->>Listener: dispatch event

    Listener->>Listener: deserialize + validate
    Listener->>Store: update status (processed | error)
```
