# 1. Mongock – Gestione dei dati di configurazione

## 2. Scopo
Descrivere il funzionamento di Mongock all’interno di ZoonEngine, il modo in cui esegue le migrazioni di configurazione, le tipologie di dati inizializzati dai change unit e le collezioni interne utilizzate dal framework.

## 3. Contesto architetturale
Mongock è integrato nell’Infrastructure Layer come framework di migration per MongoDB.  
I change unit risiedono nel package `it.hndigee.zoonengine.infrastructure.changelog` e vengono eseguiti automaticamente all’avvio dell’applicazione.  
Le migrazioni popolano le collezioni di configurazione necessarie al funzionamento degli adapter ZoonEngine, in particolare nel database master.

## 4. Responsabilità

### 4.1 Mongock
- Identifica ed esegue i change unit annotati con `@ChangeUnit`.  
- Garantisce ordine di esecuzione tramite l’attributo `order`.  
- Assicura idempotenza delle migrazioni.  
- Registra lo stato delle migrazioni e previene esecuzioni concorrenti tramite lock.

### 4.2 Configurazioni gestite
- **Associazione proprietà**  
  Configurazioni Boolean, Date, Double, Long, String, WeakReference tramite `AssociationConfigDocument`.

- **Regole applicative**  
  Configurazioni Creation, Action, EntityAction, Principal, Title, Validation, Values tramite `RuleConfigurationDocument`.

- **Configurazioni JBPM/KIE**  
  Documenti di tipo `JbpmServerConfigDocument` per Business Central e KIE Server.

## 5. Dettagli implementativi
- Ogni change unit include:  
  `@ChangeUnit` (id, order, author), `@Execution`, `@RollbackExecution` (vuoto).  
- I documenti vengono creati e valorizzati in memoria e salvati tramite `MongoDbOutputPort` nel database master.  
- I change unit delle regole caricano i sorgenti Java dal classpath tramite `getResourceAsStream`.  
- Le configurazioni JBPM/KIE includono URL, credenziali e tenant.

## 6. Collezioni interne Mongock

### 6.1 mongockChangeLog
- Registra ogni change unit eseguito.  
- Contiene changeId, autore, timestamp, order, executionId, stato.  
- Impedisce la riesecuzione degli stessi change unit.

### 6.2 mongockLock
- Mantiene un singolo documento di lock distribuito.  
- Evita esecuzioni concorrenti delle migrazioni.  
- Contiene chiave lock, stato, owner e scadenza.

## 7. Flussi

### 7.1 Flusso – Bootstrap Mongock

```mermaid
sequenceDiagram
    participant Spring as Spring Boot
    participant Mongock as Mongock Runner
    participant Lock as mongockLock
    participant Log as mongockChangeLog
    participant Mongo as MongoDB

    Spring->>Mongock: inizializzazione framework
    Mongock->>Mongo: verifica stato lock
    Mongo-->>Mongock: lock attuale

    Mongock->>Lock: acquisizione lock
    Lock-->>Mongock: lock acquisito

    Mongock->>Log: lettura migrazioni eseguite
    Log-->>Mongock: elenco change unit già applicati

    Mongock->>Mongo: esecuzione change unit mancanti
    Mongo-->>Mongock: configurazioni salvate

    Mongock->>Log: registrazione esecuzione
    Mongock->>Lock: rilascio lock
```