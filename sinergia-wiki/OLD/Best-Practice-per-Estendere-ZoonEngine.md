# Best Practice per Estendere ZoonEngine

## Contesto architetturale
ZoonEngine è strutturato in:
- **Application Layer**: Input Port, Output Port, orchestrazione use case, TxFacade.
- **Domain Layer**: modello di dominio applicativo (`domain.model`) e logiche di business nei service di dominio.
- **Infrastructure Layer**: Adapter tecnologici (REST, MongoDB, Keycloak, JBPM, ecc.) e entity infrastrutturali (`*Document` annotate con `@Document`).
- **Config Layer**: wiring dei bean e composizione, mantenendo il Domain Layer privo di dipendenze da framework.

## Responsabilità
L’estensione del prodotto deve rispettare le seguenti responsabilità:
- **Controller REST (Infrastructure)**: esposizione endpoint, gestione request/response e oggetti di input/output.
- **Input Port (Application)**: definizione dei casi d’uso applicativi esposti verso l’esterno.
- **Service di dominio (Domain)**: implementazione delle regole di business e orchestrazione delle regole sul modello di dominio.
- **Output Port (Application)**: astrazione di componenti esterni e tecnologie.
- **Adapter (Infrastructure)**: implementazione degli Output Port verso le tecnologie reali (MongoDB, Keycloak, JBPM, ecc.).
- **Mapper**: conversioni bidirezionali tra DTO ↔ Domain e Domain ↔ Output Object / Document.

---

## Percorsi standard di estensione

### A. Estensione di funzionalità di dominio esposta via REST
Quando si introduce una nuova funzionalità di dominio esposta come servizio REST, il percorso standard è:

1. **Nuovo REST Controller** nello strato `infrastructure.rest`.
2. **Definizione oggetti di input/output** (DTO request/response) nello strato Infrastructure.
3. **Definizione/estensione oggetti di dominio** nel package `domain.model`.
4. **Definizione/estensione entity infrastrutturali di persistenza** (`*Document` annotate con `@Document`).
5. **Implementazione dei mapper**:
   - inbound: DTO → Domain (mapper bidirezionali `InputObj2DomainObjMapper`)
   - outbound: Domain → Document / output object (mapper bidirezionali `DomainObj2OutputObjMapper`)
6. **Implementazione logiche di business** nel **Service di dominio**.
7. **Definizione (o estensione) dell’Input Port** (Use Case) nello strato Application.

---

### B. Introduzione di un nuovo componente esterno
Quando si integra un nuovo componente esterno (es. nuovo sistema IDM, nuovo workflow engine, nuovo storage), il percorso standard è:

1. **Definizione di un Output Port** nello strato Application.
2. **Implementazione di un Adapter** nello strato Infrastructure che implementa l’Output Port.
3. **Eventuali oggetti di dialogo** (request/response/DTO tecnici) confinati nello strato Infrastructure.
4. **Wiring in Config** per esporre l’Adapter come implementazione del relativo Output Port.

---

### C. Sostituzione di un componente esterno (es. Keycloak o JBPM)
Quando si sostituisce un componente esterno (ad esempio JBPM o Keycloak), l’estensione deve limitarsi a:

- **riscrivere l’implementazione dell’Output Port** (Adapter),
- adeguare, se necessario, i **relativi oggetti di dialogo**.

Il Domain Layer e l’Application Layer (Input Port e use case) non devono essere modificati per effetto della sostituzione tecnologica.

---

## Regole Ports & Adapters per integrazioni esterne
È **vietato**:
- invocare direttamente librerie o client tecnologici nel **Domain Layer** o nell’**Application Layer**.

È **obbligatorio**:
- definire un **Output Port** nello strato Application,
- implementare un **Adapter** nello strato Infrastructure che implementa l’Output Port.

---

## Best practice per estendere la persistenza MongoDB

### MongoDB Adapter Port e primitive disponibili
L’Output Port di persistenza MongoDB espone primitive che wrappano `MongoTemplate` (Spring) e gestiscono:
- selezione dinamica del `databaseName` (multi-tenancy applicativo),
- selezione dinamica del `collectionName`,
- possibilità di determinare il `collectionName` in base a regole di business codificate.

### Estensione del comportamento di persistenza
Qualora sia necessario introdurre nuove funzionalità di persistenza:
- le nuove primitive devono essere implementate nella classe **`MongoDbAdapter`**;
- tali primitive devono essere esposte verso il Domain/Application tramite l’**interfaccia di Output Port già presente**;
- la logica di business che determina quale collezione utilizzare rimane nel perimetro applicativo/dominio, mentre l’Adapter si limita a fornire primitive tecnologiche e capacità di selezione dinamica già previste.

---

## Strategie di estensione del Domain Model

### Posizionamento delle regole di business
Le regole di business devono essere implementate nei **Domain Service**.

Le validazioni **sintattiche** devono essere applicate sugli oggetti di input mediante annotazioni (constraint/validation) e gestite prima della trasformazione definitiva in oggetti di dominio.

---

## Versioning e compatibilità

### Mongock
Mongock viene utilizzato esclusivamente per:
- popolamento di dati di configurazione comuni a tutti i tenant;
- popolamento di configurazioni specifiche di un tenant (es. configurazione per istanza JBPM dedicata).

Le evoluzioni dei dati di configurazione devono essere implementate tramite changelog Mongock, mantenendo la coerenza tra ambiente e tenant.

### GridFS
La gestione dei file su MongoDB tramite GridFS è incapsulata in un adapter dedicato.  
Le estensioni relative alla gestione dei file devono essere implementate attraverso tale adapter, senza introdurre accessi diretti a GridFS al di fuori dell’Infrastructure Layer.

