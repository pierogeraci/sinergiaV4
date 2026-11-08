# 1. Event-Driven Integration

## 2. Scopo
Descrivere il modello di integrazione basato su eventi utilizzato da ZoonEngine per propagare cambiamenti del dominio verso componenti esterni e servizi dell’ecosistema, garantendo coerenza e allineamento applicativo.

## 3. Contesto architetturale
ZoonEngine adotta un meccanismo di integrazione interna fondato sulla pubblicazione di eventi applicativi e sulla loro gestione tramite listener di dominio.  
Il modello segue i principi dell’architettura esagonale:

- Il dominio genera eventi che rappresentano cambiamenti significativi di stato.  
- Un output port dedicato astrae la pubblicazione degli eventi.  
- L’infrastruttura implementa il port tramite un adapter che utilizza Spring Event Publisher e un event store.  
- I listener di dominio reagiscono in modo sincrono o asincrono agli eventi pubblicati.

Il sistema opera come un Pub/Sub interno alla JVM, mantenendo disaccoppiati produttori e consumatori di eventi.

## 4. Responsabilità

### 4.1 Pubblicazione eventi
- Ricezione dell’evento dal dominio tramite output port.  
- Persistenza dell’evento nell’event store associato al tenant.  
- Pubblicazione nel sistema Spring tramite `publishEvent`.  
- Tracciamento del ciclo di vita dell’evento (creato, processato, errore).

### 4.2 Listener di dominio
- Componenti Spring posizionati nel dominio.  
- Implementano uno dei due contratti:
  - **ZoonSyncEventListener** → gestione sincrona;  
  - **ZoonAsyncEventListener** → gestione asincrona.  
- Ricevono notifiche degli eventi applicativi pubblicati.  
- Deserializzano il payload in oggetti di dominio.  
- Valutano il tipo evento e applicano la logica elaborativa prevista.  
- Aggiornano lo stato dell’evento nell’event store.

### 4.3 Event Store
- Traccia ogni evento pubblicato.  
- Aggiorna lo stato dell’elaborazione (processato o errore).  
- Supporta scenari di rielaborazione o gestione asincrona.

## 5. Dettagli implementativi
- L’output port di gestione eventi è implementato da un adapter di infrastruttura.  
- Il sistema Spring Events funge da meccanismo di dispatch locale.  
- La deserializzazione utilizza `ObjectMapper` e payload standardizzati.  
- La gestione dello stato è delegata a `EventStoreOutputPort`.  
- La logica dei listener è disaccoppiata dalla generazione degli eventi.

## 6. Flussi

### 6.1 Flusso – Event-Driven Integration

```mermaid
sequenceDiagram
    participant Domain as Domain
    participant Adapter as EventHandlerAdapter
    participant Store as EventStoreOutputPort
    participant Spring as Spring Event Publisher
    participant Listener as Domain Event Listener

    Domain->>Adapter: publishAndPersist(event)
    Adapter->>Store: persist(eventDocument)
    Store-->>Adapter: OK

    Adapter->>Spring: publishEvent(event)
    Spring-->>Listener: dispatch event

    Listener->>Listener: deserialize + process
    Listener->>Store: update status (processed | error)
```