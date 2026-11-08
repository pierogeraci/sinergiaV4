# MongoDB – Gestione della persistenza

La gestione della persistenza dei documenti MongoDB all’interno del framework ZoonEngine è centralizzata nel package:

`it.hndigee.zoonengine.infrastructure.persistence`

Questo layer implementa il port di persistenza definito dallo strato applicativo ed è responsabile di tutte le operazioni sui documenti memorizzati nelle collezioni MongoDB.

L’obiettivo principale è fornire un accesso coerente, multi-tenant e allineato alle regole architetturali del motore, mascherando completamente i dettagli di MongoDB alle parti centrali del sistema (domain e application layer).

---

## 1. Ruolo generale dello strato di persistenza

Lo strato di persistenza ha le seguenti responsabilità:

- fornire un adapter generico (`MongoDbAdapter<T>`) per la gestione di tutte le entità annotate come `@Document`;
- nascondere logica e dettagli di `MongoTemplate` e delle query Mongo;
- garantire un modello robusto di multi-tenancy basato su database per tenant;
- applicare un modello uniforme di soft delete tramite campo `endDate`;
- esporre un sistema di ricerca paginata e filtrata basato sul modello di dominio `SearchCriteria`;
- gestire operazioni avanzate su array e documenti embedded tramite update atomici;
- centralizzare naming e costanti tramite `PersistenceConstant`.

Lo strato di persistenza non prende decisioni di business:  
quando una query non restituisce risultati o restituisce un Optional vuoto, è compito dello strato di dominio decidere come interpretare la situazione (errore, fallback, valore predefinito).

## 2. Multi-tenancy basato su TenantContext

ZoonEngine adotta un modello **multi-tenant database-per-tenant**, in cui ogni tenant possiede un proprio database MongoDB separato.

Ogni operazione di persistenza richiede esplicitamente il parametro `databaseName`.  
Questo valore viene intercettato da un wrapper interno che imposta il database corretto nel `TenantContext`.

Il comportamento concettuale è il seguente:

1. viene eseguita una validazione su `databaseName`;
2. `TenantContext.setDatabase(databaseName)` imposta il database del tenant;
3. viene eseguita l’operazione di persistenza (`action.get()`);
4. alla fine viene ripristinato il database precedente o pulito il contesto.

Esempio concettuale semplificato:

```java
private <R> R inDb(String databaseName, Supplier<R> action) {
    String previous = TenantContext.getDatabase();
    TenantContext.setDatabase(databaseName);
    try {
        return action.get();
    } finally {
        if (previous == null) {
            TenantContext.clear();
        } else {
            TenantContext.setDatabase(previous);
        }
    }
}
```

Caratteristiche chiave:

- ogni metodo pubblico dello strato di persistenza passa attraverso inDb;
- dominio e application layer non contengono logica multi-tenant;
- un unico MongoTemplate può eseguire operazioni su database differenti;

l’isolamento dei dati tra tenant è garantito dallo strato infrastructure.

Questo approccio riduce la complessità negli strati centrali del framework e garantisce un comportamento coerente in contesti multi-tenant.

## 3. Gestione dei naming e delle costanti (`PersistenceConstant`)

Il file `PersistenceConstant` centralizza tutte le costanti utilizzate dallo strato di persistenza per garantire naming uniforme tra codice, query, script e strumenti di amministrazione.

Le costanti definite includono:

- il nome del database principale utilizzato da ZoonEngine;
- i nomi delle collezioni applicative più comuni;
- i nomi dei campi standard utilizzati nei documenti MongoDB;
- i nomi delle collezioni utilizzate da GridFS per la gestione dei file binari.

---

### 3.1 Nome del database master

Il database principale del framework ZoonEngine è:ZoonEngine

Questo database contiene configurazioni e dati comuni non legati a singoli tenant.

---

### 3.2 Collezioni applicative principali

`PersistenceConstant` definisce i nomi delle principali collezioni applicative, tra cui:

- `ZOON_USER_COLLECTION`
- `ZOON_ROLE_COLLECTION`
- `ZOON_GROUP_COLLECTION`
- `ZOON_PROFILE_COLLECTION`
- collezioni di configurazione di KIE Server  
- collezioni di configurazione di Business Central

La centralizzazione evita errori di digitazione e garantisce uniformità tra tutte le operazioni CRUD.

---

### 3.3 Campi comuni dei documenti

Sono definiti campi ricorrenti utilizzati da molte entità MongoDB, come:

- `creator`
- `creationDate`
- `lastModifiedAuthor`
- `lastModifiedDate`
- `enabled`
- `label`
- `searchable`

Questi campi permettono di mantenere uno standard comune per audit e metadati sui documenti MongoDB.

---

### 3.4 Collezioni GridFS

Per la gestione dei file binari, vengono utilizzate le collezioni standard offerte da GridFS:

- `fs.files`
- `fs.chunks`

Questi nomi sono anch’essi centralizzati in `PersistenceConstant`, assicurando la coerenza tra gli adapter e il file management.

## 4. Operazioni CRUD implementate da `MongoDbAdapter<T>`

`MongoDbAdapter<T>` è l’implementazione principale del port di persistenza.  
Permette di gestire qualunque entità generica `T` annotata con `@Document`, garantendo un accesso coerente alle collezioni MongoDB nel contesto del tenant corretto.

Lo strato di persistenza **non genera eccezioni di business**:  
- una `findById` ritorna un `Optional<T>` (mai eccezioni "not found");  
- spetta a domain e application layer interpretare il risultato.

---

### 4.1 Operazioni di creazione e aggiornamento

I principali metodi esposti sono:

- **`save(entity, databaseName, collectionName)`**  
  Inserisce o aggiorna un documento in base alla presenza dell’`_id`.

- **`upsert(entity, databaseName, collectionName)`**  
  Esegue un inserimento o aggiornamento condizionato, in base all’identificativo.

- **`update(entity, databaseName, collectionName)`**  
  Esegue aggiornamenti parziali su un documento esistente, modificando solo i campi valorizzati.

**Caratteristiche comuni:**

- **validazione dei parametri** (`databaseName`, `collectionName`, entità);  
- esecuzione interna tramite `inDb`, così da lavorare nel database corretto del tenant;  
- supporto opzionale ai **campi di audit**, se presenti nella classe `@Document`;  
- gestione corretta dell’`_id`, evitando sovrascritture accidentali.

---

### 4.2 Operazioni di lettura

L’adapter espone un set completo di operazioni di lettura:

- **`findById(id, db, collection, class)`**  
  Restituisce `Optional<T>`.

- **`findDocumentByFieldEqualsTo(field, value, db, collection, class)`**

- **`findDocumentByMultiFieldEqualsTo(fields, values, db, collection, class)`**

- **`findDocumentListByFieldEqualsTo(field, value, db, collection, class)`**

- **`findAll(db, collection, class)`**

- **`findByIds(listOfIds, db, collection, class)`**

**Caratteristiche chiave:**

- le ricerche singole restituiscono sempre `Optional<T>`;  
- le ricerche multiple restituiscono `List<T>`;  
- lo strato di persistenza non solleva eccezioni:  
  è compito del dominio decidere se trattare l’assenza di risultati come errore;  
- tutte le operazioni vengono eseguite nel database corretto del tenant tramite `inDb`.

---

Questa organizzazione delle operazioni CRUD garantisce un comportamento uniforme, isolato dalla tecnologia, e facilmente estendibile in nuovi adapter.

## 5. Modello di cancellazione logica (soft delete)

ZoonEngine applica un modello di **soft delete** per la gestione della cancellazione dei documenti MongoDB.  
Questo approccio evita la rimozione fisica dei documenti e permette di mantenere uno storico completo delle informazioni.

La cancellazione logica si basa sul campo:

- `endDate = null` → documento attivo  
- `endDate != null` → documento non più attivo (soft-deleted)

Lo strato di persistenza implementa questa logica in modo centralizzato, garantendo uniformità in tutte le entità.

---

### 5.1 Principi chiave

- i documenti **non vengono eliminati fisicamente** dalla collezione;  
- i documenti "cancellati" vengono marcati impostando un valore su `endDate`;  
- la data di fine validità può essere utilizzata per audit, ricostruzione degli stati e gestione delle entità storiche;  
- il dominio non si occupa di questa logica: viene applicata dall'infrastructure.

---

### 5.2 Comportamento dell'adapter

Il metodo principale utilizzato è:

**`logicalDelete(ObjectId id, String databaseName, String collectionName, String username)`**

La logica applicata è la seguente:

1. seleziona il documento tramite `_id`;
2. applica la condizione `endDate == null` per evitare duplicazioni di cancellazione;
3. aggiorna:
   - `endDate` con la data corrente;
   - eventuali campi di audit relativi alla modifica o cancellazione;
4. restituisce `true` se è stato aggiornato almeno un documento.

Se nessun documento è stato aggiornato:

- potrebbe significare che il documento non esiste,
- oppure che è già stato cancellato,
- oppure che appartiene a un altro tenant.

La responsabilità di interpretare questi casi è dello strato di dominio.

---

### 5.3 Effetti sulla ricerca

Tutte le ricerche standard effettuate da `MongoDbAdapter<T>` includono automaticamente il filtro:
endDate == null


Questo significa che:

- i documenti soft-deleted sono **esclusi** dalle ricerche normali;
- è possibile implementare ricerche che includono anche i documenti "storici", ma deve essere esplicito a livello applicativo.

Questo comportamento garantisce consistenza e previene errori applicativi nella gestione degli stati attivi/inattivi dei documenti.

## 6. Ricerca avanzata con `SearchCriteria` e `SearchResults<T>`

Lo strato di persistenza implementa un sistema di ricerca generico e flessibile basato sul modello applicativo definito nel dominio.  
Le ricerche sono completamente astratte dalla tecnologia utilizzata (MongoDB) e applicano filtri, ordinamenti e paginazione tramite oggetti del dominio.

---

### 6.1 Modello di ricerca

La ricerca si basa su tre elementi principali:

- **`SearchCriteria`**  
  Contiene:
  - pagina richiesta
  - dimensione della pagina
  - filtri (`SearchFilter`)
  - ordinamenti (`SearchSortOrder`)
  - searchType (es. `AND`, `OR`)

- **`SearchFilter`**  
  Rappresenta un vincolo di ricerca su un campo:
  - campo
  - valore
  - tipo di confronto (equals, contains, startsWith, ecc.)

- **`SearchSortOrder`**  
  Definisce:
  - campo
  - direzione (ASC/DESC)

- **`SearchResults<T>`**  
  Risultato della ricerca paginata contenente:
  - lista di risultati
  - totale elementi complessivi
  - pagina corrente
  - numero di pagine disponibili

---

### 6.2 Costruzione dei filtri MongoDB

Il sistema effettua la traduzione dei filtri applicativi in criteri MongoDB utilizzando:

- istanze di `Criteria`
- combinazione tramite `andOperator` o `orOperator`
- conversioni di tipi
- gestione automatica del campo `endDate == null` (per escludere documenti soft-deleted)

Esempi di traduzioni tipiche:

- `equals` → `{ "campo": valore }`
- `contains` → `{ "campo": /valore/i }`
- `startsWith` → `{ "campo": /^valore/i }`

---

### 6.3 Paginazione

Lo strato di persistenza applica:

- `skip((page - 1) * pageSize)`
- `limit(pageSize)`
- ordinamento tramite `Sort.by(...)`

Tutta la logica di paginazione è completamente trasparente al dominio.

---

### 6.4 Diagramma PlantUML – Flusso della ricerca paginata

```mermaid
sequenceDiagram
    actor UI
    participant APP as Application Layer
    participant ADAPTER as MongoDbAdapter
    participant MONGO as MongoDB (Tenant DB)

    UI ->> APP: richiesta ricerca(SearchCriteria)
    APP ->> ADAPTER: search(criteria, db, collection, type)
    ADAPTER ->> ADAPTER: costruzione Criteria + Pageable\naggiunta filtro endDate == null
    ADAPTER ->> MONGO: find(query + pageable)
    MONGO -->> ADAPTER: lista risultati
    ADAPTER ->> MONGO: count(query senza paginazione)
    MONGO -->> ADAPTER: totale elementi
    ADAPTER -->> APP: SearchResults<T>
    APP -->> UI: risultati paginati
```

### 6.4 Comportamento in caso di risultati vuoti ### 

Se non esistono risultati:

results = []
total = 0

pagina corrente valida (mai eccezioni)

È lo strato applicativo/business a decidere se:

ritornare una pagina vuota,
restituire un errore,
applicare fallback,
riproporre una ricerca più ampia.

## 7. Operazioni su array e documenti embedded

Oltre alle operazioni CRUD e di ricerca, `MongoDbAdapter<T>` supporta una serie di operazioni pensate per gestire in modo **atomico** campi complessi, come array e documenti embedded.  
Queste operazioni sfruttano direttamente le capacità di aggiornamento di MongoDB, evitando il pattern “read–modify–write” sul documento completo.

---

### 7.1 Operazioni sugli array

Lo strato di persistenza espone metodi che consentono di:

- aggiungere un identificativo (es. `ObjectId`) a un campo array di un documento;
- rimuovere un identificativo da un array;
- aggiornare in modo selettivo il contenuto di un campo lista.

Concetti chiave:

- utilizzo di operatori MongoDB come:
  - `$addToSet` per aggiungere un valore ad un array **evitando duplicati**;
  - `$push` per aggiungere un elemento in coda all’array;
  - `$pull` per rimuovere un valore dall’array;
- aggiornamento dei campi di audit (es. ultimo autore/modifica) contestualmente alla modifica dell’array;
- applicazione di eventuali filtri sugli elementi dell’array tramite `arrayFilters` (nei casi più complessi).

Queste operazioni sono particolarmente utili per gestire:

- liste di relazioni (es. lista di ruoli associati a un gruppo);
- associazioni n–n modellate tramite array di ID;
- collezioni di riferimenti interni ad altri documenti.

---

### 7.2 Operazioni su documenti embedded

L’adapter supporta anche aggiornamenti mirati su **documenti embedded**, ad esempio:

- aggiunta di un documento embedded a una lista interna;
- rimozione di un documento embedded identificato da una chiave (es. un campo `id` interno);
- aggiornamento di uno o più campi di un documento embedded tramite update selettivi.

Benefici:

- non è necessario leggere l’intero documento, deserializzarlo in Java, modificarlo e riscriverlo;
- l’operazione è **atomica** e viene delegata direttamente a MongoDB;
- si riduce il rischio di condizioni di race su documenti molto acceduti.

---

### 7.3 Vantaggi delle operazioni atomiche

L’uso di operatori MongoDB per l’aggiornamento mirato di array e embedded document permette di:

- ridurre il numero di round-trip verso il database;
- minimizzare il payload trasferito (non si sposta l’intero documento);
- migliorare le performance complessive;
- evitare inconsistenze dovute a scritture concorrenti;
- mantenere lo strato di persistenza coerente con l’idea di **adapter tecnologico**: la logica di come aggiornare è demandata a Mongo, mentre il **quando** e il **perché** viene deciso dal dominio.

---

## 8. Considerazioni importanti per gli sviluppatori

Alcuni punti chiave da tenere presenti quando si interagisce con lo strato di persistenza:

- lo strato di persistenza **non deve generare eccezioni di business** (es. `NotFound`):  
  espone `Optional<T>`, boolean di ritorno o risultati vuoti;  
  è il dominio che decide se tradurre questi casi in errori applicativi;
- il soft delete basato su `endDate` è parte integrante del modello:  
  quando si progettano nuove query o strutture dati, bisogna valutare se includere o escludere i documenti storici;
- per nuove entità MongoDB è raccomandato:
  - seguire il naming standard definito in `PersistenceConstant`;
  - riutilizzare i campi comuni di audit e metadati;
  - utilizzare sempre l’adapter (`MongoDbAdapter<T>`) invece di accedere direttamente a `MongoTemplate`;
- quando si introducono nuove operazioni complesse su array o embedded document:
  - verificare se siano esprimibili come update atomici;
  - mantenere il dominio libero da dettagli implementativi di MongoDB.

Questo insieme di regole e pattern rende lo strato di persistenza estendibile, coerente e allineato ai principi dell’architettura esagonale adottata da ZoonEngine.
