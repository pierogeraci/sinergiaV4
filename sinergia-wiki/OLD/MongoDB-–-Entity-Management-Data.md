# Modello Dati – Entity Management Data (
# Contesto architetturale

Il meta-modello di dominio di ZoonEngine è progettato per descrivere in modo dichiarativo:

- le entità di business configurabili (ZoonEntity), organizzate in gerarchie N-livello;
- le proprietà (semplici e strutturate), i contenuti, i layout, i workflow, le policy, i job, i permessi e le azioni associati alle entità;
- i legami di utilizzo tra questi oggetti (es. quali entità usano questa property, quali workflow usano questa policy, quali job usano questa policy, ecc.), tracciati tramite le classi *2* (ad esempio Property2Entity, Policy2Workflow, Job2Policy, Permission2Job, Action2Job, Job2ApplicationRole, Property2Structured…);
- la transizione tra meta-modello (ZoonEntity) e istanze runtime (Item / ItemDocument) secondo uno schema CQRS light, orchestrato da ItemService.

Il meta-modello è persistito in MongoDB (un database per tenant). Ogni tenant ha:

- una collection principale per le entità (ZoonEntityCollection / ZoonEntityDocument);

- collection di supporto per:
  - gerarchie (ZoonEntityHierarchyCollection);
  - mapping di utilizzo (Property2EntityCollection, Content2EntityCollection, Layout2EntityCollection, Workflow2EntityCollection, Policy2EntityCollection, Job2EntityCollection, Permission2EntityCollection, Action2EntityCollection, Property2StructuredCollection, Policy2WorkflowCollection, Job2PolicyCollection, Permission2JobCollection, Action2JobCollection, Job2ApplicationRoleCollection, …);

- collection per gli Item runtime (<entityName>Instances, ad esempio CustomerInstances, TicketInstances, …), rappresentati da ItemDocument.

Il motore di dominio è centrato su due servizi:

- **ZoonEntityService**: gestione completa del meta-modello (create, update, versioning, gerarchia, legami *2*, cancellazione logica).
- **ItemService**: applicazione runtime del meta-modello su Item, gestione delle ricerche, dei DTO verso la UI e dell’applicazione delle policy/permessi.

# Responsabilità del meta-modello

Il modello dati del meta-modello entità ha le seguenti responsabilità principali:

- rappresentare ogni entità configurabile come aggregate root (ZoonEntity), con dentro:

  - proprietà semplici (ZoonProperty) e strutturate (ZoonStructuredProperty);
  - contenuti (ZoonContent);
  - layout (ZoonLayout);
  - workflow (ZoonWorkflow);
  - policy (ZoonPolicy);
  - job (ZoonJob);
  - permessi (ZoonPermission);
  - azioni (ZoonAction);

- modellare l’ereditarietà N-livello tra entità, tramite:

  - parentId sull’entità figlia;
  - documenti ZoonEntityHierarchyList che mappano ogni entità con la sua lista di figli (childrenIds);

- tracciare per ogni oggetto riusabile (property, structured property, content, layout, workflow, policy, job, permission, action) dove viene usato, attraverso le classi *2*, aggiornate automaticamente in caso di:

  - creazione di nuove entità;
  - ereditarietà da entità padre;
  - versioning di entità PUBLISHED;
  - modifiche a oggetti versionabili (es. policy, workflow, job);

- supportare uno schema CQRS light:

  - ZoonEntity = modello di configurazione (read-side della configurazione);
  - Item / ItemDocument = istanza runtime dati di business, persistita in collection dedicate per entità;

- mantenere coerente nel tempo il grafo di:

  - composizione (ZoonEntity → properties / contents / layout / workflow / policy / job / permissions / actions);
  - utilizzo (*2* → “chi usa cosa”);
  - gerarchie (ZoonEntityHierarchy → albero N-livello).

# Dettagli implementativi

## 1. ZoonEntityCollection – ZoonEntityDocument

La collection principale contiene i documenti ZoonEntityDocument, rappresentazione persistente dell’aggregate root ZoonEntity. Ogni documento include, in sintesi:

### Identità e metadati

_id (ObjectId): identificativo univoco della versione di entità.

entityName: nome tecnico dell’entità.

labelSingle / labelMulti (Multilingual): etichette utente single/multi entity.

status (ZoonEntityStatus): tipicamente DRAFT o PUBLISHED.

version (int): numero di versione dell’entità.

latestVersion (boolean): flag che identifica l’ultima versione attiva.

tenantId: identificativo del tenant.

campi di audit: creationUser, creationDate, modificationUser, modificationDate.

### Ereditarietà e gerarchia

parentId (ObjectId | null):

null → entità di root nella gerarchia.

valorizzato → entità che estende un’altra entità.

templateHtml (ZoonEntityTemplate): template di rendering (es. ENTITY, DOC, NOTE).

### Componenti di modello

properties (ArrayList<ZoonProperty>): proprietà semplici (campi primari).

structuredProperties (ArrayList<ZoonStructuredProperty>): proprietà composte a record.

contents (ArrayList<ZoonContent>): collegamento a entità contenuto (asset, documenti).

layouts (ArrayList<ZoonLayout>): definizioni di layout UI associati all’entità.

workflows (ArrayList<ZoonWorkflow>), defaultWorkflowId: processi di stato associati.

policies (ArrayList<ZoonPolicy>): policy di autorizzazione / comportamento.

jobs (ArrayList<ZoonJob>): job/ruoli applicativi di dominio specifici dell’entità.

permissions (ArrayList<ZoonPermission>): permessi logici su componenti.

actions (ArrayList<ZoonAction>): azioni disponibili (con label, icone, condizioni).

tasks, layouts, policies e altre liste collegate secondo il modello di dominio.

In termini concettuali, ZoonEntityDocument è il “contratto” dell’entità: definisce cosa può esistere e come deve essere rappresentato e governato, ma non contiene i dati di runtime (che vivono negli ItemDocument).

## 2. Gerarchia delle entità – ZoonEntityHierarchyCollection

La gerarchia tra entità è modellata con un albero N-livello, usando una struttura di tipo adjacency list nella collection ZoonEntityHierarchyCollection, popolata con documenti ZoonEntityHierarchyListDocument:

entityId (ObjectId): id dell’entità a cui il nodo di gerarchia fa capo.

childrenIds (List<ObjectId>): lista di entityId figli diretti.

### Caratteristiche chiave:

Root: una entità root è l’unica ad avere parentId = null nel proprio ZoonEntityDocument. In ZoonEntityHierarchy avrà un documento con childrenIds contenente eventuali figli (se esistono).

Profondità arbitraria (N-livello):

ogni entità ha sempre un proprio documento in ZoonEntityHierarchy:

se non ha figli → childrenIds vuota;

se viene estesa → il suo childrenIds si popola con i nuovi figli.

Esempio:

entity1 è root.

entity2 estende entity1.

entity3 estende entity2.

In ZoonEntityHierarchy avremo:

documento A: entityId = entity1, childrenIds = [entity2]

documento B: entityId = entity2, childrenIds = [entity3]

documento C: entityId = entity3, childrenIds = []

### Gestione del versioning in gerarchia

Quando una entità PUBLISHED viene aggiornata e versionata (ZoonEntityService.update), il metodo updateEntityHierarchy(...) garantisce che:

- tutti i figli diretti che avevano parentId = oldEntityId vengano aggiornati con parentId = newEntityId;
- tutti i documenti ZoonEntityHierarchyListDocument che contenevano oldEntityId in childrenIds rimpiazzino tale valore con newEntityId;
- il documento di gerarchia con entityId = oldEntityId venga aggiornato a entityId = newEntityId.

In questo modo, anche quando cambia la versione dell’entità, la struttura dell’albero rimane coerente e continua a rappresentare correttamente la gerarchia logica.

## 3. Classi *2Entity e 2 – Tracciamento “chi usa cosa”

L’ecosistema delle classi *2* ha un ruolo coerente e trasversale: tutte servono a tracciare i legami di utilizzo tra oggetti, e vengono aggiornate automaticamente in caso di creazione, ereditarietà o versioning.

### 3.1. Mapping entità–componenti (*2Entity)

Questa famiglia di classi collega una singola entità (o più entità) a componenti riusabili.

Esempi principali:

Property2Entity  
Content2Entity  
Layout2Entity  
Workflow2Entity  
Policy2Entity  
Job2Entity  
Permission2Entity  
Action2Entity  

Ogni documento di queste collection esprime il concetto:

“L’oggetto X (property, content, layout, workflow, policy, job, permission, action) è utilizzato da queste entità [E1, E2, …]”.

Sono quindi indici inversi rispetto alle liste embedded in ZoonEntity e sono utilizzati da ZoonEntityService principalmente per:

- **ereditarietà**:
  quando una entità figlia eredita elementi dal padre, i *2Entity vengono aggiornati per includere anche l’id della nuova entità;

- **versioning**:
  quando una entità PUBLISHED viene versionata e si generano nuovi id per alcuni componenti (es. copie di proprietà), vengono creati nuovi documenti di mapping e “puliti” i vecchi legami non più validi;

- **delete**:
  quando una entità viene cancellata (logicamente), il servizio rimuove l’id dell’entità da tutte le *2Entity pertinenti, o elimina mapping non più necessari.

Esempio (Property2Entity, eredità e versioning)

entity1 ha property1.

Nel documento di ZoonEntity di entity1 è presente property1.

In Property2Entity esiste un documento che lega property1 a [entity1].

Si crea entity2 che estende entity1.

entity2 eredita property1 dal padre.

In Property2Entity il documento di property1 viene aggiornato a [entity1, entity2].

entity2 viene modificata in stato PUBLISHED e quindi versionata.

Il processo di update crea una nuova versione di entity2 e, ove necessario, una “copia” della proprietà (property2) specifica per la nuova entità.

A questo punto:

entity1 continua a utilizzare property1;

la nuova versione di entity2 usa property2;

Property2Entity viene aggiornato:

il documento di property1 rimane legato a [entity1];

nasce un documento per property2 legato a [entity2].

(… segue per le altre classi)

## 4. ZoonProperty, ZoonStructuredProperty, Property2Structured

Le proprietà sono gestite su due livelli:

### ZoonProperty
- tipo (es. STRING, WEAKREFERENCE, …);
- widget (es. COMBOBOX, AUTOCOMPLETE);
- opzioni (STRING, RULE, …);
- metadati (searchable, tableColumn, multiple, ecc.);

### ZoonStructuredProperty
- rappresenta un “record” composto di più proprietà;
- contiene una lista di ZoonProperty figlie.

### Property2Structured
Traccia il legame “quale proprietà fa parte di quale structured property”.

## 5. Item, ItemDocument e CQRS light

La parte di runtime dati è gestita da Item / ItemDocument e dal servizio ItemService.

### ItemDocument

vive in collection per entità (<entityName>Instances);

contiene:

- data (LinkedHashMap<String,Object>)
- zoonEntityModelId (ObjectId)
- taskSummary
- eventuali metadati (title, workflowStateMultilingualLabel, ecc.)

### Item

È il wrapper domain.

### ItemDTO

DTO verso la UI.

## 5.1. Ruolo di ItemService

ItemService:

- riceve ricerche, get, operazioni business;
- usa ZoonEntityUseCase, MongoDbOutputPort<ItemDocument>, ZoonPolicyUseCase, identity services;
- costruisce ItemDTO, InfoDTO, InfoUserDTO, ecc.;
- calcola permessi, azioni, visibilità, ecc.

Schema CQRS:

- ZoonEntity → configurazione  
- ItemDocument → runtime  
- Legame → zoonEntityModelId


```mermaid
erDiagram
    ZOON_ENTITY {
        ObjectId _id
        string entityName
        Multilingual labelSingle
        Multilingual labelMulti
        int status
        int version
        boolean latestVersion
        ObjectId parentId
        string templateHtml
        date creationDate
        string creationUser
        date modificationDate
        string modificationUser
        string tenantId
    }

    ZOON_ENTITY_HIERARCHY {
        ObjectId _id
        ObjectId entityId
        ObjectId[] childrenIds
        string _class
    }

    ZOON_PROPERTY {
        ObjectId _id
        string propertyName
        string type
        string widget
        string option
        boolean searchable
        boolean tableColumn
        boolean multiple
        string stringValue
    }

    ZOON_STRUCTURED_PROPERTY {
        ObjectId _id
        string name
        ObjectId entityId
        ZoonProperty[] properties
    }

    ZOON_CONTENT {
        ObjectId _id
        Reference content
        boolean multiple
    }

    ZOON_LAYOUT {
        ObjectId _id
        string name
    }

    ZOON_WORKFLOW {
        ObjectId _id
        string name
    }

    ZOON_POLICY {
        ObjectId _id
        string name
    }

    ZOON_JOB {
        ObjectId _id
        string name
    }

    ZOON_PERMISSION {
        ObjectId _id
        string name
    }

    ZOON_ACTION {
        ObjectId _id
        string name
        string icon
        string iconColor
    }

    ITEM_DOCUMENT {
        ObjectId _id
        ObjectId zoonEntityModelId
        map data
        string title
        string workflowStateMultilingualLabel
        TaskSummary taskSummary
    }

    PROPERTY2ENTITY {
        ObjectId _id
        ObjectId propertyId
        ObjectId[] entityIds
    }

    CONTENT2ENTITY {
        ObjectId _id
        ObjectId contentId
        ObjectId[] childrenIds
    }

    LAYOUT2ENTITY {
        ObjectId _id
        ObjectId layoutId
        ObjectId[] childrenIds
    }

    WORKFLOW2ENTITY {
        ObjectId _id
        ObjectId workflowId
        ObjectId[] childrenIds
    }

    POLICY2ENTITY {
        ObjectId _id
        ObjectId policyId
        ObjectId[] childrenIds
    }

    JOB2ENTITY {
        ObjectId _id
        ObjectId jobId
        ObjectId[] childrenIds
    }

    PERMISSION2ENTITY {
        ObjectId _id
        ObjectId permissionId
        ObjectId[] childrenIds
    }

    ACTION2ENTITY {
        ObjectId _id
        ObjectId actionId
        ObjectId[] entityIds
    }

    PROPERTY2STRUCTURED {
        ObjectId _id
        ObjectId structuredPropertyId
        ObjectId[] propertyIds
    }

    ZOON_APPLICATION_ROLE {
        ObjectId _id
        string roleName
        string description
        ZoonJob[] zoonJobs
        int version
        boolean latestVersion
    }

    JOB2APPLICATION_ROLE {
        ObjectId _id
        ObjectId jobId
        ObjectId applicationRoleId
    }

    POLICY2WORKFLOW {
        ObjectId _id
        ObjectId policyId
        ObjectId workflowId
    }

    JOB2POLICY {
        ObjectId _id
        ObjectId jobId
        ObjectId policyId
    }

    PERMISSION2JOB {
        ObjectId _id
        ObjectId permissionId
        ObjectId jobId
    }

    ACTION2JOB {
        ObjectId _id
        ObjectId actionId
        ObjectId jobId
    }

    %% Relazioni principali

    ZOON_ENTITY ||--o{ ZOON_PROPERTY : "properties"
    ZOON_ENTITY ||--o{ ZOON_STRUCTURED_PROPERTY : "structuredProperties"
    ZOON_ENTITY ||--o{ ZOON_CONTENT : "contents"
    ZOON_ENTITY ||--o{ ZOON_LAYOUT : "layouts"
    ZOON_ENTITY ||--o{ ZOON_WORKFLOW : "workflows"
    ZOON_ENTITY ||--o{ ZOON_POLICY : "policies"
    ZOON_ENTITY ||--o{ ZOON_JOB : "jobs"
    ZOON_ENTITY ||--o{ ZOON_PERMISSION : "permissions"
    ZOON_ENTITY ||--o{ ZOON_ACTION : "actions"

    ZOON_ENTITY ||--o{ ZOON_ENTITY_HIERARCHY : "entityId"
    ZOON_ENTITY_HIERARCHY }o--o{ ZOON_ENTITY : "childrenIds"

    ZOON_ENTITY ||--o{ ITEM_DOCUMENT : "zoonEntityModelId"

    ZOON_PROPERTY ||--o{ PROPERTY2ENTITY : "propertyId"
    PROPERTY2ENTITY }o--o{ ZOON_ENTITY : "entityIds"

    ZOON_STRUCTURED_PROPERTY ||--o{ PROPERTY2STRUCTURED : "structuredPropertyId"
    PROPERTY2STRUCTURED }o--o{ ZOON_PROPERTY : "propertyIds"

    ZOON_CONTENT ||--o{ CONTENT2ENTITY : "contentId"
    CONTENT2ENTITY }o--o{ ZOON_ENTITY : "childrenIds"

    ZOON_LAYOUT ||--o{ LAYOUT2ENTITY : "layoutId"
    LAYOUT2ENTITY }o--o{ ZOON_ENTITY : "childrenIds"

    ZOON_WORKFLOW ||--o{ WORKFLOW2ENTITY : "workflowId"
    WORKFLOW2ENTITY }o--o{ ZOON_ENTITY : "childrenIds"

    ZOON_POLICY ||--o{ POLICY2ENTITY : "policyId"
    POLICY2ENTITY }o--o{ ZOON_ENTITY : "childrenIds"

    ZOON_JOB ||--o{ JOB2ENTITY : "jobId"
    JOB2ENTITY }o--o{ ZOON_ENTITY : "childrenIds"

    ZOON_PERMISSION ||--o{ PERMISSION2ENTITY : "permissionId"
    PERMISSION2ENTITY }o--o{ ZOON_ENTITY : "childrenIds"

    ZOON_ACTION ||--o{ ACTION2ENTITY : "actionId"
    ACTION2ENTITY }o--o{ ZOON_ENTITY : "entityIds"

    ZOON_POLICY ||--o{ POLICY2WORKFLOW : "policyId"
    POLICY2WORKFLOW }o--o{ ZOON_WORKFLOW : "workflowId"

    ZOON_JOB ||--o{ JOB2POLICY : "jobId"
    JOB2POLICY }o--o{ ZOON_POLICY : "policyId"

    ZOON_PERMISSION ||--o{ PERMISSION2JOB : "permissionId"
    PERMISSION2JOB }o--o{ ZOON_JOB : "jobId"

    ZOON_ACTION ||--o{ ACTION2JOB : "actionId"
    ACTION2JOB }o--o{ ZOON_JOB : "jobId"

    ZOON_APPLICATION_ROLE ||--o{ JOB2APPLICATION_ROLE : "applicationRoleId"
    JOB2APPLICATION_ROLE }o--o{ ZOON_JOB : "jobId"
```

# Struttura completa di ZoonEntity (Tabella Markdown)

Questa tabella rappresenta tutti i campi dichiarati nella classe di dominio ZoonEntity

## ZoonEntity — Campi principali

| Campo             | Tipo                     | Descrizione                                           | Note                                                     |
|-------------------|---------------------------|--------------------------------------------------------|----------------------------------------------------------|
| id                | ObjectId                 | Identificativo unico MongoDB dell’entità              | Gestito dal sistema in creazione                        |
| entityName        | String                   | Nome tecnico dell’entità (univoco nel tenant)         | Usato come collection runtime per le istanze            |
| labelSingle       | Multilingual             | Etichetta singolare (IT/EN)                           | Usata in UI e API                                       |
| labelMulti        | Multilingual             | Etichetta plurale (IT/EN)                             | Usata in UI                                             |
| tenantId          | String                   | Identificatore del tenant                              | Ogni tenant ha DB separato                              |
| color             | String                   | Codice colore associato all’entità                    | Supporto visualizzazione                                 |
| icon              | String                   | Icona dell’entità                                      | Supporto visualizzazione                                 |
| templateHtml      | ZoonEntityTemplate       | Tipo rappresentazione (ENTITY / NOTE / DOC ecc.)       | Valore default = ENTITY                                  |
| parentId          | ObjectId                 | Id dell’entità padre                                   | Meccanismo base dell’ereditarietà                       |
| status            | ZoonEntityStatus         | DRAFT / PUBLISHED                                      | Gestisce il versioning                                   |
| version           | int                      | Numero versione                                        | Incrementato ad ogni update di entità PUBLISHED         |
| latestVersion     | boolean                  | Flag versione corrente                                 | La precedente diventa latestVersion=false               |
| zoonEntity        | boolean                  | Flag classificazione interna                           | Determina natura dell’entità                            |
| zoonDoc           | boolean                  | Flag per entità documento                              | Gestione contenuti                                      |
| zoonNote          | boolean                  | Flag per entità nota                                   | Specifico per note                                      |
| systemEntity      | boolean                  | Se vero, entità interna non modificabile               | Protezione dominio                                      |
| creationUser      | String                   | Utente che ha creato l’entità                          | Audit                                                    |
| creationDate      | Date                     | Data creazione                                         | Audit                                                    |
| modificationUser  | String                   | Ultimo utente che ha modificato                        | Audit                                                    |
| modificationDate  | Date                     | Ultima modifica                                        | Audit                                                    |

---

## 📘 Liste interne (aggregate components)

| Campo               | Tipo                              | Descrizione                                        | Note                                                     |
|---------------------|------------------------------------|----------------------------------------------------|----------------------------------------------------------|
| properties          | ArrayList<ZoonProperty>            | Lista delle proprietà atomiche dell’entità         | Parte integrante dell’aggregate                          |
| structuredProperties| ArrayList<ZoonStructuredProperty>  | Liste di proprietà strutturate                     | Ogni structured property contiene più property            |
| contents            | ArrayList<ZoonContent>             | Collegamenti a contenuti/asset                     | Mapping tramite Content2Entity                           |
| layouts             | ArrayList<ZoonLayout>              | Definizioni layout UI                               | Relazione *2                                             |
| workflows           | ArrayList<ZoonWorkflow>            | Workflows associati                                 | Una entità PUBLISHED deve averne almeno uno             |
| policies            | ArrayList<ZoonPolicy>              | Policy associate                                    | Determinano permessi iniziali                           |
| permissions         | ArrayList<ZoonPermission>          | Permessi granulari                                  | Derivati da policy e job                                 |
| actions             | ArrayList<ZoonAction>              | Azioni eseguibili                                   | Use-case specific actions                                |
| jobs                | ArrayList<ZoonJob>                 | Job applicativi                                     | Mapping via Job2Entity                                   |
| tasks               | ArrayList<TaskDocument> (runtime)  | Informazioni workflow attivi                        | Non versionate                                           |

---

## 📘 Workflow

| Campo             | Tipo                  | Descrizione                          |
|-------------------|------------------------|--------------------------------------|
| defaultWorkflowId | ObjectId              | Identificativo workflow predefinito  |
| workflows         | ArrayList<ZoonWorkflow> | Lista dei workflow dell’entità        |

**Condizioni di validazione imposte da ZoonEntityService:**

- un’entità **PUBLISHED** deve avere almeno **1 workflow**
- `defaultWorkflowId` deve riferirsi a un workflow della lista

---

## 📘 Flag e classificazioni

| Campo         | Tipo      | Descrizione                      |
|---------------|-----------|----------------------------------|
| zoonEntity    | boolean   | Indica un’entità core            |
| zoonDoc       | boolean   | Entità di tipo documento         |
| zoonNote      | boolean   | Entità di tipo nota              |
| systemEntity  | boolean   | Entità di sistema non modificabile|

---

# Spiegazione approfondita del modello ZoonEntity (Aggregate Root)

ZoonEntity rappresenta l’aggregate root centrale dell’intero dominio ZoonEngine.  
Tutti i meccanismi del motore — versioning, ereditarietà, workflow, policy, permessi, mapping CQRS-light — convergono su questo modello.

## 🔷 Concetto di Aggregate Root

Un’entità Zoon è un modello applicativo configurabile, definito tramite AdminUI.

Essa rappresenta:

- la struttura dati (properties, structured properties)
- il comportamento (workflow, actions)
- le regole di accesso (policy, permission)
- la semantica di presentazione (layouts, template)
- la collocazione nel dominio (parentId e gerarchie)

Tutto è persistito in **un singolo documento MongoDB**, che costituisce la “foto” completa dell’entità per quella specifica versione.

---

# Ereditarietà tra entità

L’ereditarietà è modellata tramite due strutture:

### A) `parentId` in ZoonEntity  
Indica l’entità da cui quella corrente eredita.

### B) `ZoonEntityHierarchyListDocument`  
Permette di:

- individuare il padre
- individuare tutti i figli
- supportare gerarchie N-livello

### Esempio reale

entity1
└── entity2
└── entity3
└── entity4

Ogni livello è indipendente e versionabile.

---

# Versioning profondo delle entità

Quando una entità PUBLISHED viene modificata:

- la versione attuale diventa `latestVersion = false`
- si crea un nuovo documento con `version = oldVersion + 1`

Si aggiornano:

- parentId dei figli
- ZoonEntityHierarchyList
- tutte le relazioni *2 (Property2Entity, Job2Entity…)
- le property embedded e struttured vengono ricopiate con nuovo id

Il risultato è un meccanismo **transactional-like**, che mantiene la storia coerente.

---

# 1.5 Relazioni *2 e gestione del riuso tra entità

Le classi:

- Property2Entity  
- Job2Entity  
- Action2Entity  
- Permission2Entity  
- Workflow2Entity  
- Layout2Entity  
- Policy2Entity  
- Content2Entity  

Servono a:

✔️ tracciare quali componenti sono usati da quali entità  
✔️ preservare la relazione durante il versioning  
✔️ gestire ereditarietà multipla degli oggetti riutilizzati  

Un oggetto può essere:

- creato nella root entity  
- ereditato dai children  
- sostituito solo nel child (nuova versione)  

È **il cuore del dominio**.

---

# Metadati e configurazione di base di ZoonEntity

ZoonEntity rappresenta l’aggregate root del dominio Zoon: descrive un tipo di oggetto di business (pratica, documento, nota, anagrafica, ecc.) e ne governa comportamento, presentazione e sicurezza.

I principali campi di configurazione “base” sono:

## Campi base

| Campo       | Descrizione |
|-------------|-------------|
| tenantId    | Identificatore del tenant a cui appartiene l’entità. È ridondante rispetto al database/namespace in cui risiede la collection, ma rende esplicita l’appartenenza multi-tenant nel modello. |
| entityName  | Nome tecnico dell’entità. Viene utilizzato dinamicamente per determinare il nome della collection in cui saranno persistite le istanze (item) di questa ZoonEntity. È un identificatore stabile nel tempo. |
| parentId    | Identificatore dell’eventuale entità padre. Serve a modellare l’ereditarietà multi-livello tra entità, gestita tramite ZoonEntityHierarchyList. |
| custom      | Indica se l’entità è stata creata come entità “custom” dall’utente/amministratore, in contrapposizione a entità standard predefinite di sistema. |
| labelSingle | Etichetta multilingua usata per rappresentare l’entità al singolare nell’interfaccia utente (es. “Pratica”, “Documento”). |
| labelMulti  | Etichetta multilingua usata per rappresentare l’entità al plurale (es. “Pratiche”, “Documenti”), tipicamente nelle liste, ricerche e menù. |
| icon        | Nome o riferimento all’icona associata all’entità sul client. Serve a dare una rappresentazione visiva coerente nella UI (liste, tab, card, ecc.). |
| color       | Colore associato all’entità, utilizzato dal client per enfatizzare elementi grafici (badge, header, bordi). |
| searchable  | Indica se le istanze dell’entità (gli item) sono oggetto di ricerca lato client. Se impostato a false, l’entità non viene esposta nei meccanismi di ricerca generica. |

---

## Campi di classificazione funzionale

| Campo        | Descrizione |
|--------------|-------------|
| zoonEntity   | Indica che l’oggetto rappresenta una entità “standard” (core) del dominio, distinta da note e documenti specializzati. |
| zoonNote     | Indica che l’entità rappresenta una nota (es. appunti, commenti, annotazioni) con comportamento specializzato lato UI e, tipicamente, struttura più leggera. |
| zoonDoc      | Indica che l’entità rappresenta un documento (es. allegati, file, documentazione), con regole specifiche legate alla gestione documentale. |
| systemEntity | Indica che l’entità è di sistema: non è modificabile dall’admin UI e fa parte del modello base fornito dalla piattaforma. Serve a proteggere elementi core da modifiche accidentali. |

---

## Stato dell’entità

| Campo  | Descrizione |
|--------|-------------|
| status | Stato di vita dell’entità (es. DRAFT, PUBLISHED). In stato DRAFT l’entità è in fase di definizione; in stato PUBLISHED è utilizzabile a runtime (creazione item, workflow di default attivo, ecc.). Lo stato governa anche alcune logiche, come l’uso del workflow di default. |

---

## In sintesi

Questi campi definiscono:

- identità tecnica (**entityName, tenantId**)  
- collocazione gerarchica (**parentId**)  
- natura funzionale (**zoonEntity, zoonNote, zoonDoc, systemEntity, custom**)  
- rappresentazione UI (**labelSingle, labelMulti, icon, color, searchable**)  
- stato operativo (**status**)  

---

# Template, layout e workflow di default dell’entità

## Template HTML e script client

ZoonEntity include alcuni campi che influenzano il rendering lato client:

| Campo        | Descrizione |
|--------------|-------------|
| templateHtml | Indica quale template HTML deve essere usato dal client per renderizzare gli item dell’entità. I valori tipici sono, ad esempio, NOTE e ENTITY, per distinguere layout di rendering specializzati. |
| jsScript     | Contiene eventuale script custom da eseguire sul client per estendere o personalizzare il comportamento UI/UX associato a questa entità (logiche dynamic UI, validazioni lato client, interazioni custom). |

Questi elementi non modificano il modello dati, ma consentono alla piattaforma di adattare dinamicamente la presentazione e il comportamento dell’entità nel front-end.

---

## Layout di default

| Campo            | Descrizione |
|------------------|-------------|
| defaultLayoutId  | Identificatore del layout predefinito da utilizzare per la visualizzazione dell’entità. Deve corrispondere a uno dei layout presenti nella lista layouts dell’entità. |

Il layout di default definisce “come” l’entità viene presentata in assenza di scelte esplicite.

Relazione:

- ZoonEntity contiene una collezione di **layouts**
- defaultLayoutId indica quale layout è quello “primario”

---
## Workflow di default

L’entità può avere più workflow definiti nella lista workflows. Il campo:

| Campo             | Descrizione |
|-------------------|-------------|
| defaultWorkflowId | Identificatore del workflow da considerare come processo di business principale associato all’entità. |

### Regole principali:

- una ZoonEntity può avere più workflow, ma **solo uno** è il workflow di default  
- per poter essere pubblicata (**PUBLISHED**), deve avere almeno un workflow valido  
- il workflow di default è considerato attivo **solo in stato PUBLISHED**

### Collegamento con le azioni

- le azioni (ZoonAction) eseguono sempre una **rule**
- la rule, tramite ZoonSDK, decide se l’azione:
  - scatena un trigger sul workflow (avanzamento, cambio di stato)
  - oppure esegue solo persistenza o logiche applicative

---

# Ruolo dei componenti principali dell’aggregate

# 🔶 ZoonProperty

Proprietà atomiche dell’entità.

Rappresentano campi singoli (testo, numero, data, booleano, reference ad altre entità, ecc.).

Sono definite nella lista **properties** della ZoonEntity.

L’associazione fra proprietà ed entità è mantenuta anche tramite **Property2Entity**, necessaria per la gestione dell’ereditarietà e del versionamento.

Quando una entità viene versionata, le relazioni Property2Entity vengono aggiornate di conseguenza, garantendo coerenza tra versioni.

---

# 🔶 ZoonStructuredProperty

Proprietà strutturate, cioè record composti da più proprietà figlie.

Sono contenute nella lista **structuredProperties**.

Le proprietà figlie **non sono embedded**: la relazione viene tracciata tramite **Property2Structured**, che consente:

- ereditarietà multi-livello delle structured property,
- versionamento corretto senza perdita dello storico,
- composizione dinamica dei record strutturati.

---

# 🔶 ZoonContent

Collezione di contenuti o asset associati all’entità.

Contiene riferimenti a file, immagini, documenti o altri contenuti multimediali.

Usata per modellare allegati, risorse esterne o contenuti richiamati dal front-end.

Le relazioni aggiuntive sono gestite tramite **Content2Entity** quando necessario per ereditarietà/versioning.

---

# 🔶 ZoonWorkflow / ZoonNode / ZoonProcess

Modellano il processo di business associato all’entità.

Una entità può definire **più workflow**.

Solo uno è il workflow di **default**, usato per l'automazione del ciclo di vita degli item.

Ogni workflow include:

- un **ZoonProcess** che rappresenta il processo JBPM (container, processId, lista nodi),
- una lista di **ZoonNode** che rappresentano stati o attività.

Le azioni dell’entità possono attivare transizioni tramite regole (rule),  
ma **il workflow non dipende dai job**:  
viene orchestrato indirettamente tramite **ZoonSDK**.

---

# 🔶 ZoonPolicy

Definisce la politica di autorizzazione per l’entità.

Le policy sono direttamente contenute nella lista **policies** dell’entità.

Ogni policy contiene una lista di **ZoonAce**, che modellano chi può fare cosa.

Le relazioni di ereditarietà e versionamento sono gestite tramite:

- **Policy2Entity** (policy → entity)
- **Policy2Workflow** (policy → workflow)

---

# 🔶 ZoonAce

Rappresenta una singola *Access Control Entry* all’interno di una policy.

Determina **quali application role** possono compiere determinate operazioni sul dominio dell’entità.

Contiene riferimenti a job, permessi e azioni che l’application role è autorizzato a utilizzare.

Concetti fondamentali:

- **ACE NON determina cosa i job possono fare.**
- **ACE determina chi può invocare quei job / azioni / permessi.**

---

# 🔶 ZoonPermission

Determina quali componenti dell’entità sono accessibili e in che modo.

Inclusa nella lista **permissions** della ZoonEntity.

I permessi si applicano a:

- `Component.readable`
- `Component.writable`
- `Component.addable`
- `Component.removable`

Tramite ZoonPermission l’app definisce:

- quali proprietà sono visibili,
- quali sono editabili,
- quali structured property possono essere ampliate,
- quali contenuti possono essere aggiunti o rimossi.

Relazioni derivate:

- **Permission2Entity** registra i permessi assegnati all’entità.
- **Permission2Job** stabilisce quali permessi si attivano in un job.

---

# 🔶 ZoonJob

Rappresenta un compito applicativo associato all’entità.

Contenuto nella lista **jobs** della ZoonEntity.

Ogni job possiede:

- una lista di **ZoonPermission** attivati in quel contesto operativo,
- una lista di **ZoonAction** invocabili durante il job.

Il job **NON definisce workflow**, ma:

- stabilisce cosa è permesso all’utente in quello stato operativo,
- viene associato ad application role tramite **Job2ApplicationRole**.

### Ereditarietà/versioning

Le relazioni job–entità sono tracciate tramite:

- **Job2Entity** (job → entità)
- **ZoonEntity.jobs** (embedding strutturale)

Quando una entità viene versionata:

- i job della vecchia versione **non vengono alterati**,
- alla nuova versione vengono assegnati **nuovi job** con nuovi id,
- tutte le relazioni (**Job2Entity, Job2Policy, Job2ApplicationRole**) vengono riallineate.

---

# 🔶 ZoonAction

Azione invocabile dal front-end.

Le azioni sono contenute nella lista **actions** della ZoonEntity.

Possono essere anche incluse nei job (**ZoonJob.actions**).

Una action contiene:

- riferimento a una *rule* compilata a runtime (Janino),
- metadati visuali (label, icon, css class),
- condizioni dinamiche (hiddenIf, disabledIf),
- pre/post execution script.

### Ruolo effettivo

ZoonAction **non modifica dati da sola**.  
È la **rule** associata che può:

- modificare l’item,
- invocare trigger di workflow tramite ZoonSDK,
- eseguire operazioni applicative,
- effettuare validazioni,
- compiere transizioni di stato.

---

# 🔶 ZoonLayout / ZoonAccordion / ZoonAccordionComponent

Definiscono la presentazione visiva dell’entità sul client UI.

- **ZoonLayout** è un layout completo composto da più accordion.
- Ogni **ZoonAccordion** può avere configurazioni diverse per device:
  - mobile
  - tablet
  - laptop
  - desktop
- Ogni **ZoonAccordionComponent** rappresenta un singolo elemento UI posizionato in una griglia.

### Legame con i permessi:

- il **layout** determina cosa mostrare e come
- i **permessi** determinano cosa l’utente può modificare o vedere

---

# Concetto chiave: ZoonEntity come "Meta-Modello Applicativo"

ZoonEntity **non rappresenta un record**, ma il *modello del record*.

Il cliente definisce un tipo di oggetto (es. “Pratica”, “Progetto”, “Atto”, “Segnalazione”).

ZoonEngine lo trasforma in:

- un modello dati persistito
- un workflow
- un set di permessi
- un layout dinamico
- un sistema di regole
- un insieme di proprietà (sia che semplici che strutturate)

È la base del **low-code ZoonEngine**.

# 📘 Modello Dati – Property, Structured Property e Relazioni di Composizione

Questa sezione descrive in modo completo il modello dati relativo alle proprietà di una ZoonEntity:

- ZoonProperty (proprietà elementare)
- ZoonStructuredProperty (proprietà composta)
- Relazioni tra proprietà ed entità (Property2Entity)
- Relazioni tra proprietà e structured property (Property2Structured)

Il modello rappresenta uno dei pilastri fondamentali di ZoonEngine, essendo alla base:

- della descrizione dei modelli di dominio configurati dall’admin,
- dell’ereditarietà tra entità,
- del versionamento,
- della generazione dinamica di UI e permessi,
- della trasformazione delle ZoonEntity in ItemDTO.

---

# ZoonProperty

## Ruolo nel dominio

ZoonProperty rappresenta una proprietà elementare di un’entità: un attributo singolo, non strutturato, che può essere letto, scritto o validato dagli utenti e dai workflow.

È:

- embedded nel documento ZoonEntityDocument;
- tracciata esternamente tramite:
  - Property2Entity,
  - Property2Structured,
  - Component2Permission,
  - Component2Layout.

## Tabella completa dei campi (ZoonProperty)

| Campo                 | Tipo                      | Descrizione                                                   |
|-----------------------|---------------------------|---------------------------------------------------------------|
| id                    | ObjectId                  | Identificativo della property.                               |
| name                  | String                    | Nome tecnico della property.                                 |
| labelSingle           | LabelTranslationDTO       | Etichetta multilingua.                                       |
| type                  | String                    | Tipo del valore (string, number, date, ecc.).                |
| content               | boolean                   | Indica se è una property di tipo contenuto file.             |
| properties            | boolean                   | Indica se è una proprietà semplice.                          |
| structuredProperties  | boolean                   | Indica se fa parte di una structured property.               |
| required              | boolean                   | Flag per obbligatorietà.                                     |
| unique                | boolean                   | Indica se il valore deve essere univoco.                     |
| validators            | List<Rule>                | Regole di validazione.                                       |
| options               | List<String>              | Lista di valori ammessi (enum).                              |
| representation        | ZoonPropertyRepresentation| Metadati di rappresentazione UI.                             |
| contentCfg            | ZoonContent               | Configurazione per contenuti (file).                         |
| assetConfig           | ZoonAssetModel            | Configurazione asset.                                        |
| policyIds             | List<ObjectId>            | Policy collegate alla property.                              |
| parentId              | ObjectId                  | Per strutture gerarchiche della property (se previste).      |

(Campi basati sulla classe Java completa da te fornita.)

## Invarianti semantici

- Una property appartiene sempre ad almeno una entità → relazione Property2Entity.
- Può essere contenuta in zero o più ZoonStructuredProperty → relazione Property2Structured.
- Può avere permessi dedicati (read/write/create/remove) tramite Component2Permission.
- Può comparire in uno o più layout tramite Component2Layout.

---

# ZoonStructuredProperty

## Ruolo nel dominio

ZoonStructuredProperty rappresenta una proprietà composta (record), contenente un insieme di ZoonProperty figlie.

È:

- embedded nel documento ZoonEntityDocument,
- collegata alle sue property figlie tramite Property2Structured,
- gestita come “componente UI” tramite Component2Permission e Component2Layout,
- versionata insieme all’entità.

## Tabella completa dei campi (ZoonStructuredProperty)

| Campo         | Tipo                       | Descrizione                               |
|---------------|----------------------------|-------------------------------------------|
| id            | ObjectId                   | Identificativo della structured property. |
| name          | String                     | Nome tecnico.                             |
| labelSingle   | LabelTranslationDTO        | Etichetta multilingua.                    |
| validators    | List<Rule>                 | Validazioni sul blocco.                   |
| representation| ZoonPropertyRepresentation | Configurazione UI del blocco.             |
| properties    | List<ZoonProperty>         | Lista di proprietà figlie.                |
| policyIds     | List<ObjectId>             | Policy applicate al blocco.               |

## Invarianti semantici

- Una structured property può contenere N proprietà figlie.
- Le relazioni property ↔ structured sono registrate in Property2Structured.
- In caso di versionamento dell’entità, la structured property viene clonata e ottiene un nuovo ID.
- Component2Permission e Component2Layout possono riferirsi alla structured property come unità UI.

---

# Relazione Property2Entity

## Ruolo nel dominio

Property2Entity rappresenta tutte le entità che utilizzano una specifica property o structured property.

Questa collection è fondamentale per:

- ereditarietà delle proprietà tra entità,
- versionamento delle entità,
- rinumerazione delle proprietà in caso di aggiornamento,
- ricostruzione del modello dati.

La relazione è univoca per propertyId:

> Un singolo documento contiene l’elenco completo delle entità che usano quella property.

## Tabella completa dei campi (Property2EntityDocument)

| Campo             | Tipo        | Descrizione                     |
|-------------------|------------|---------------------------------|
| _id               | ObjectId    | Identificativo relazione.       |
| propertyId        | ObjectId    | Property di riferimento.        |
| entityIds         | List<ObjectId> | Entità che usano la property.|
| creationUser      | String      | Utente che ha creato la relazione. |
| creationDate      | Date        | Timestamp creazione.            |
| modificationUser  | String      | Ultimo utente che ha modificato. |
| modificationDate  | Date        | Timestamp modifica.             |
| _class            | String      | Nome della classe Spring Data.  |

## Invarianti e comportamenti applicativi

- Un solo record per property → impedisce inconsistenze.
- entityIds può contenere N entità (ereditarietà multipla).
- In caso di versionamento:
  - la property clonata ottiene un nuovo propertyId,
  - viene generato un nuovo documento Property2Entity,
  - entityIds viene ricalcolato sulla nuova versione dell’entità.

---

# Relazione Property2Structured

## Ruolo nel dominio

Property2Structured registra:

> tutte le structured property che includono una specifica property.

È il meccanismo attraverso cui:

- si tracciano i blocchi composti,
- si gestisce il versionamento delle structured property,
- si propaga la property in caso di ereditarietà o refactoring.

## Tabella completa dei campi (Property2StructuredDocument)

| Campo        | Tipo        | Descrizione                                 |
|--------------|-------------|---------------------------------------------|
| _id          | ObjectId    | Identificativo documento.                   |
| propertyId   | ObjectId    | Property figlia.                            |
| childrenIds  | List<ObjectId> | Structured property che contengono la property. |
| entityId     | ObjectId (opzionale) | Entità a cui è riferita la relazione. |
| _class       | String      | Nome della classe Spring Data.             |

## Invarianti semantici

- Per ogni property esiste al massimo un documento Property2Structured.
- childrenIds rappresenta tutte le structured property che includono quella property.
- In caso di versionamento:
  - la nuova structured property riceve un nuovo ID,
  - il documento viene aggiornato per riflettere i nuovi legami.

---

# Visione integrata del modello

| Elemento               | È embedded in | Ha relazioni esterne                                               | Versionato                     | Usato da                                     |
|------------------------|--------------|---------------------------------------------------------------------|--------------------------------|----------------------------------------------|
| ZoonProperty           | ZoonEntity   | Property2Entity, Property2Structured, Component2Permission, Component2Layout | Sì                             | Entità, Structured Property, UI, Permessi    |
| ZoonStructuredProperty | ZoonEntity   | Property2Entity, Property2Structured, Component2Permission, Component2Layout | Sì                             | Entità, UI, Permessi                         |
| Property2Entity        | —            | Property ↔ Entity                                                  | Implicito (su rinumerazione)   | Servizi, ereditarietà, versionamento         |
| Property2Structured    | —            | Property ↔ StructuredProperty                                      | Implicito (su rinumerazione)   | Ricostruzione strutture, aggiornamenti       |

---

# Comportamenti di Business 

## Property2EntityService

- Creazione relazione property ↔ entity.
- Aggiunta/rimozione di una entity da una property.
- Eliminazione sicura con publish-event.
- Recupero rapido per:
  - propertyId
  - entityId
  - elenco completo.

## Property2StructuredService

- Creazione relazione property ↔ structured.
- Aggiunta/rimozione child structured property.
- Verifica presenza della property in una structured property.
- Recupero per:
  - propertyId
  - childId
  - entityId.

# ZoonJob

## Descrizione

ZoonJob rappresenta un compito applicativo legato a una ZoonEntity.  
È l’unità logica che aggrega:

- le azioni disponibili in un certo contesto (bottoni, operazioni)
- i permessi sui componenti dell’entità (cosa si può leggere/scrivere/aggiungere/rimuovere)

Ogni ZoonEntity contiene sempre la propria lista di job nella proprietà **jobs**.  
La collezione di relazione **Job2Entity** mantiene allineata, in modo tecnico, l’associazione tra job ed entità, soprattutto in presenza di versione ed ereditarietà.

## Campi principali

| Campo       | Tipo                     | Descrizione                                        |
|-------------|---------------------------|----------------------------------------------------|
| id          | ObjectId                 | Identificativo del job                             |
| jobName     | String                   | Nome tecnico del job, univoco nello scope dell’entità |
| label       | String                   | Etichetta leggibile del job                        |
| entityId    | ObjectId                 | Identificativo dell’entità a cui il job è associato |
| permissions | ArrayList<ZoonPermission> | Permessi operativi legati a questo job             |
| actions     | ArrayList<ZoonAction>     | Azioni eseguibili nel contesto del job             |

## Relazioni di alto livello

- **ZoonEntity.jobs** → definizione logica dei job disponibili per l’entità
- **Job2Entity** → mapping tecnico job ↔ entità, usato in:
  - propagazione a entità figlie
  - gestione del versionamento
- **ZoonJob.permissions** → permessi applicati in quel job
- **ZoonJob.actions** → azioni eseguibili nel job
- **Job2ApplicationRole** → associa job a ruoli applicativi
- **Job2Policy + ACE** → collegano job alle regole di autorizzazione

---

# Job2Entity (relazione Job ↔ Entity)

## Descrizione

Job2Entity è il documento che mappa un job su una o più entità.

Pur essendoci sempre la lista dei job dentro la ZoonEntity, questa collezione:

- è la fonte tecnica per sapere su quali entità un job è effettivamente attivo  
- viene utilizzata intensivamente per:
  - propagare job lungo gerarchie di entità
  - gestire correttamente duplicazioni/versionamenti dell’entità
  - aggiornare e pulire le associazioni durante update e delete di job

## Campi principali

| Campo             | Tipo        | Descrizione                        |
|-------------------|-------------|------------------------------------|
| id                | ObjectId    | Identificativo del documento di relazione |
| jobId             | ObjectId    | Identificativo del job             |
| childrenIds       | List<ObjectId> | Entità che referenziano quel job |
| creationUser      | String      | Utente che ha creato la relazione  |
| creationDate      | Date        | Data creazione della relazione     |
| modificationUser  | String      | Utente ultima modifica             |
| modificationDate  | Date        | Data ultima modifica               |

---

# ZoonPermission

## Descrizione

ZoonPermission definisce cosa un job può fare su determinati componenti dell’entità:

- quale contenuto può essere letto/scritto
- quali proprietà possono essere modificate
- quali structured properties possono essere aggiunte/rimosse

È presente:

- **a livello di entità** (ZoonEntity.permissions) → catalogo dei permessi definiti per quell’entità
- **a livello di job** (ZoonJob.permissions) → permessi effettivamente applicati per quel job

I permessi sono dettagliati in termini di **Component** (vedi sotto).

## Relazioni

- **Permission2Entity** → associa permessi all’entità
- **Permission2Job** → associa permessi ai job
- **ZoonJob.permissions** → configurazione per job

---

# Component

## Descrizione

Component rappresenta la porzione di entità su cui permessi e azioni operano.  
Un component può riferirsi a:

- contenuto (content)
- proprietà “flat” (properties)
- structured properties (structuredProperties)
- un elemento figlio di una structured property (structuredPropertyParentId)

È il **target** dei permessi e, in molti casi, anche delle azioni.

## Campi principali

| Campo                       | Tipo        | Descrizione                                      |
|-----------------------------|-------------|--------------------------------------------------|
| id                          | ObjectId    | Identificativo del componente                    |
| entityId                    | ObjectId    | Identificativo dell’entità a cui il componente appartiene |
| content                     | boolean     | Indica se rappresenta il contenuto principale    |
| properties                  | boolean     | Indica se riguarda le proprietà non strutturate  |
| structuredProperties        | boolean     | Indica se riguarda le structured properties      |
| name                        | String      | Nome logico del componente                       |
| subName                     | String      | Sotto-nome/dettaglio                              |
| enLabel                     | String      | Etichetta in inglese                              |
| structuredPropertyParentId  | ObjectId    | Parent per elementi strutturati (se presente)    |

---

# Permission2Entity e Permission2Job

## Descrizione

Collezioni tecniche di relazione:

- **Permission2Entity** → indica quali permessi sono definiti per una certa entità
- **Permission2Job** → indica quali permessi sono effettivamente collegati a un dato job

Servono a:

- alimentare ZoonEntity.permissions e ZoonJob.permissions
- supportare propagazione, aggiornamenti e versionamento dei permessi

---

# ZoonAction

## Descrizione

ZoonAction rappresenta l’azione applicativa visibile al client UI (es. bottone).  
È il wrapper semantico/operativo di una **Rule**:

- definisce come l’azione si presenta (label, icona, colore, CSS)
- definisce quando è visibile o abilitata (condizioni)
- definisce su cosa agisce (lista di Component)
- collega l’azione alla rule che verrà eseguita

L’azione viene poi associata ai job tramite **ZoonJob.actions** e supportata da **Action2Job**.

## Campi principali

| Campo                | Tipo          | Descrizione                                  |
|----------------------|---------------|----------------------------------------------|
| id                   | ObjectId      | Identificativo dell’azione                   |
| name                 | String        | Nome tecnico                                  |
| entityId             | ObjectId      | Entità su cui l’azione è definita            |
| label                | Multilingual  | Etichetta multilingua                         |
| ruleId               | ObjectId      | Identificativo della rule associata          |
| ruleDisplayName      | String        | Nome leggibile della rule                     |
| components           | List<Component> | Componenti coinvolti                         |
| type                 | Enum          | Tipo azione (SALVA, ELIMINA, …)              |
| preExecutionScript   | String        | Script pre-esecuzione                         |
| postExecutionScript  | String        | Script post-esecuzione                        |
| hidingCondition      | String        | Condizione di nascondimento                  |
| disabledCondition    | String        | Condizione di disabilitazione                |
| confirmationMessage  | String        | Messaggio di conferma                         |
| cssClass             | String        | Classi CSS aggiuntive                         |
| icon                 | String        | Icona UI                                      |
| iconColor            | String        | Colore dell’icona                             |

---

# Action2Entity e Action2Job

## Descrizione

Relazioni tecniche che supportano le azioni:

- **Action2Entity** → associa le azioni dichiarate a livello di entità
- **Action2Job** → associa le azioni ai job che possono eseguirle

Permettono di:

- sapere quali azioni sono disponibili su una certa entità  
- sapere quali job possono usarle  
- gestire propagazioni e versionamenti mantenendo coerente il grafo

---

# Rule e motore di regole

## Descrizione

La **Rule** è un blocco di codice Java dinamico associato a una ZoonAction tramite ruleId.  
È eseguita da un motore di regole (Janino) e riceve parametri derivati dall’Item e dal contesto.

Attraverso ZoonSDK, la rule può:

- leggere e modificare l’item
- eseguirne il persist
- interagire col workflow (avvio/avanzamento/completamento)
- eseguire logiche custom (notifiche, validazioni, side effect)

Importante:

- **il workflow non usa i job direttamente**
- **è la rule**, invocata tramite una ZoonAction,
  che decide se e come interagire con il processo o con il persist.

---

# ZoonPolicy

## Descrizione

ZoonPolicy è direttamente contenuta nella ZoonEntity (proprietà policies).  
Definisce le **regole di autorizzazione** attraverso una lista di **ACE** (Access Control Entry).

Una policy **non aggrega direttamente** azioni o permessi.  
La policy, tramite ACE, stabilisce quali job un certo principal può usare.

---

# ACE (Access Control Entry)

## Descrizione

L’ACE rappresenta l’unità base di autorizzazione.

Ogni ACE definisce:

- **chi**: un principal (utente, gruppo, application role…)  
- **cosa**: l’insieme di ZoonJob che quel principal può utilizzare

Poiché il job aggrega permessi e azioni:

- l’ACE non deve conoscere permessi o azioni
- l’ACE abilita l’uso del job → e quindi delle sue azioni e permessi

**In sintesi:**

> l’ACE determina chi può fare quali job.  
> Il job determina cosa si può fare (permissions + actions).

---

# Policy2Entity e Policy2Workflow

## Descrizione

Collezioni di relazione relative alle policy:

- **Policy2Entity** → associa policy alle entità
- **Policy2Workflow** → associa policy ai workflow (se previsto)

Servono a:

- gestire modifiche, duplicazioni, versionamenti dell’entità
- mantenere coerente l’associazione policy ↔ entità ↔ workflow

---

# ZoonApplicationRole

## Descrizione

ZoonApplicationRole rappresenta un ruolo applicativo (es. “Istruttore”, “Responsabile”, “Admin”).  
Contiene:

- l’elenco dei **ZoonJob** che quel ruolo può svolgere

Define **compiti applicativi** assegnati a un ruolo.

## Campi principali

| Campo             | Tipo        | Descrizione                 |
|-------------------|-------------|-----------------------------|
| id                | ObjectId    | Identificativo ruolo        |
| parentId          | ObjectId    | Eventuale ruolo padre       |
| roleName          | String      | Nome tecnico del ruolo      |
| description       | String      | Descrizione del ruolo       |
| zoonJobs          | List<ZoonJob> | Job associati al ruolo     |
| creationUser      | String      | Utente creazione            |
| creationDate      | Date        | Data creazione              |
| modificationUser  | String      | Utente ultima modifica      |
| modificationDate  | Date        | Data ultima modifica        |

L’associazione tecnica job ↔ application role è mantenuta tramite **Job2ApplicationRole**.  
I ruoli applicativi si collegano poi a **RoleModel / GroupModel**.

---

# Vista di insieme: chi può fare cosa, su cosa e con quali effetti

La **ZoonEntity** definisce:

- job disponibili (jobs)
- permessi (permissions)
- azioni (actions)
- policy (policies)
- workflow (defaultWorkflowId)

Il **ZoonJob** aggrega:

- azioni (actions)
- permessi (permissions)

I **permessi** definiscono:

- quali componenti dell’entità (content/properties/structuredProperties)
- con quali diritti (read, write, add, remove)

Le **azioni**:

- sono trigger UI associati a una Rule
- operano sui Component definiti
- eseguono logica tramite rule

Le **policy**, tramite ACE:

- decidono quali principal possono utilizzare quali job

Le **rule** determinano:

- validazioni
- persistenza
- interazioni col workflow
- effetti applicativi aggiuntivi

**In questo modello:**

- il job è la “capsula funzionale”
- le policy/ACE dicono chi può usarla
- i permessi dicono su cosa può agire
- le azioni + rule definiscono cosa accade davvero


---

# ZoonLayout

## Descrizione generale

Il modello ZoonLayout rappresenta la definizione completa della presentazione di una ZoonEntity nel ClientUI.  
È il componente dell’aggregate deputato a descrivere:

- quali informazioni dell’entità vengono mostrate,
- come vengono presentate,
- in quale ordine,
- con quale adattamento in base al dispositivo (mobile, tablet, laptop, desktop).

Il layout è una configurazione interamente gestita dall’AdminConsole e salvata nel dominio per l’utilizzo a runtime.

Viene referenziato dalla ZoonEntity attraverso il campo:

**defaultLayoutId**, che indica il layout predefinito da utilizzare per la visualizzazione dell’item.

---

## Struttura del modello

# ZoonLayout

Contiene:

| Campo                       | Descrizione                                                   |
|-----------------------------|---------------------------------------------------------------|
| id                          | Identificativo univoco del layout                            |
| name                        | Nome del layout configurato dall’admin                       |
| entityId                    | ID dell’entità a cui il layout appartiene                    |
| entityName                  | Nome dell’entità (ridondante ma funzionale per lookup rapidi)|
| accordions                  | Lista di ZoonAccordion che compongono il layout              |
| creationDate / modificationDate | Campi di audit                                           |

Un layout può contenere uno o più accordion.

---

# ZoonAccordion

Un accordion rappresenta una **sezione logica** della schermata visualizzata dal ClientUI.

| Campo       | Descrizione |
|-------------|-------------|
| id          | Identificativo univoco |
| name        | Nome tecnico dell'accordion |
| label       | Etichetta Multilingual visualizzata sul client |
| row         | Posizionamento verticale dell'accordion nel layout |
| mobile / tablet / laptop / desktop | Liste di componenti (ZoonAccordionComponent) che definiscono la struttura per ciascun device |

Ogni elenco (mobile/tablet/laptop/desktop) rappresenta una **griglia autonoma**, facilitando l’adattamento responsive dell’interfaccia.

---

# ZoonAccordionComponent

Rappresenta un singolo componente UI posizionato in una griglia.

| Campo        | Descrizione |
|--------------|-------------|
| id           | Identificativo univoco |
| componentId  | Riferimento al componente funzionale (property, structured property, content…) |
| componentName| Nome del componente referenziato |
| row          | Posizione verticale nella griglia dell’accordion |
| startingCol / endingCol | Definiscono l’ingombro del componente nella griglia |
| content      | Flag: questo componente rappresenta un contenuto (ZoonContent) |
| property     | Flag: rappresenta una proprietà atomica |
| structProperty | Flag: rappresenta una structured property |

---

# Ruolo del layout nell’ecosistema

Il layout:

- **non governa l’autorizzazione**, che è demandata a permission e policy,
- **non governa la logica applicativa**, delegata ad action e rule,
- definisce l’esperienza di visualizzazione, rendendo l’entity dinamica e altamente configurabile lato UI.

È parte integrante dell’aggregate e viene gestito in fase di versionamento insieme alla ZoonEntity, garantendo che:

- versioni diverse dell’entità abbiano layout coerenti alla loro struttura dati,
- modifiche al layout non impattino entità già pubblicate.

---

# 📌 ZoonWorkflow

## Descrizione generale

Il modello ZoonWorkflow rappresenta il processo di business associato all’entità.

Una ZoonEntity può contenere:

- più workflow, ognuno configurabile dall’AdminConsole,
- ma solo **uno è il workflow di default** (campo defaultWorkflowId).

Il workflow non è un automa statico codificato nel dominio, ma un **wrapper semantico** che:

- collega la ZoonEntity a un processo JBPM,
- espone al front-end l’elenco di stati e transizioni configurati dall’admin,
- consente a regole e azioni di attivare transizioni tramite ZoonSDK.

---

## Struttura del modello

# ZoonWorkflow

| Campo     | Descrizione |
|-----------|-------------|
| id        | Identificativo univoco del workflow |
| name      | Nome del workflow |
| label     | Etichetta Multilingual |
| entityId  | Riferimento all’entità proprietaria |
| process   | Oggetto ZoonProcess contenente le informazioni del processo JBPM |

---

# ZoonProcess

Rappresenta il processo JBPM associato.

| Campo     | Descrizione |
|-----------|-------------|
| container | Nome del container JBPM |
| id        | ID MongoDB del processo nel dominio |
| jbpmId    | Process ID definito nel progetto KJAR |
| nodes     | Lista di ZoonNode che rappresentano gli stati o task del workflow |

---

# ZoonNode

Rappresenta uno stato o task di workflow.

Campi tipici:

- id del nodo  
- nome  
- tipo (es. human-task, script-task, start, end)  
- metadati vari utilizzati dal client UI e dalle regole  

---

# Ruolo operativo nel dominio

## Il workflow NON dipende dai job

I job **non** definiscono stati o transizioni.  
È la **regola dell’azione** a decidere se:

- attivare una transizione JBPM,
- eseguire solo logica applicativa,
- persistere modifiche,
- validare, notificare o inviare eventi.

Il workflow è dunque:

- **reattivo**, non prescrittivo,
- **integrato**, non incorporato nei job,
- **attivabile tramite rule** quando configurato dall’amministratore.

---

# Coerenza con versionamento ed ereditarietà

Una entità **PUBLISHED** può avere workflow attivi.

Durante il versionamento:

- la nuova entità eredita i workflow dalla precedente,
- i riferimenti vengono riallineati tramite i document *2 (es. Policy2Workflow),
- i workflow **non vengono ricreati** se non necessario, ma referenziati correttamente.

Il workflow **non vive fuori** dalle entità:  
fa parte del loro aggregate e segue il loro ciclo di vita.

---

# Ruolo dei workflow nel rendering e comportamento

I workflow:

- espongono al client UI lo stato corrente dell’item,
- consentono all’interfaccia di:
  - mostrare lo stato attuale,
  - abilitare/disabilitare azioni in base al contesto,
  - mostrare breadcrumb o timeline del processo.

Il client **non** esegue logica di processo:  
la logica è **esclusivamente** nel motore JBPM e nelle rule.

# ZoonItem – Modello runtime dell’istanza e CQRS light

## Scopo

L’Item è l’istanza runtime di una ZoonEntity pubblicata.

Rappresenta “la pratica”, “il documento”, “il ticket” che l’utente vede e modifica nella UI.  
È il dato che viene:

- mostrato nel client,
- controllato dalle policy dell’entità,
- salvato, modificato o cancellato dalle regole associate alle action,
- usato per innescare, muovere e aggiornare il workflow di processo,
- reso ricercabile, referenziabile (weak reference), collegabile ad altri item e a contenuti (asset).

L’Item è modellato con un approccio CQRS light:

- da un lato esiste il modello di definizione (ZoonEntity, proprietà, job, policy…),
- dall’altro il modello runtime (Item / ItemDTO) che contiene solo ciò che l’utente corrente è autorizzato a vedere e manipolare.

---

## Struttura logica dell’Item

A livello concettuale un Item è composto da:

- Metadati di contesto
- Dati di business (proprietà, structured property, weak reference)
- Contenuti / asset
- Permessi calcolati (visibile/scrivibile/aggiungibile/rimovibile)
- Azioni disponibili
- Informazioni di workflow
- Informazioni di task (TaskSummary)

---

## Metadati principali

Per ogni Item esistono alcuni campi di base:

- **Identificativo**: id univoco dell’istanza.
- **Riferimento al modello**: id della ZoonEntity da cui deriva (zoonEntityModelId).
- **Tenant**: tenant di appartenenza (allineato a quello dell’entità).
- **Nome entità**: usato anche per determinare la collezione MongoDB delle istanze (<entityName>Instances).
- **Titolo**: valore rappresentativo dell’istanza (derivato dalle proprietà di repr / title).
- **Rappresentazione sintetica**: etichetta multilingua utilizzata nella UI (repr).
- **Stato di workflow**: etichetta multilingua dello stato corrente di processo.

Questi campi sono presenti sia nel documento persistito, sia nel DTO scambiato con il client.

---

## Campo `data`: il payload dell’istanza

Il cuore dell’Item è una mappa ordinata di chiave/valore che contiene:

- metadati di sistema,
- proprietà semplici,
- record di proprietà strutturate,
- riferimenti ad altri item (weak reference),
- contenuti e asset collegati,
- informazioni di workflow per la UI.

### Metadati nel `data`

Tipicamente sono sempre presenti chiavi logiche come:

- identificativo item,
- flag di “preferito”,
- indicatori di collaborazione (hasCollaborator, isCollaborator),
- informazioni sul container (per entità contenute / note / documenti),
- nome dell’entità e label multilingua associata,
- titolo e repr,
- informazioni minime di contesto (ruolo, gruppo, ecc. quando necessario).

Sono valori che la UI usa per presentare l’item senza doversi ricollegare ogni volta al modello dell’entità.

---

## Proprietà, structured property e weak reference

### Proprietà semplici

Le ZoonProperty autorizzate dalle policy vengono trasformate in chiavi del data:

- ogni proprietà visibile / scrivibile per il profilo corrente è inizializzata nel data,
- le proprietà non autorizzate non compaiono nella struttura dell’Item.

In questo modo il read-model dell’Item è già filtrato lato backend sulla base delle policy e dei job attivi.

### Structured property

Le ZoonStructuredProperty diventano collezioni di record strutturati:

- ogni structured property è rappresentata come lista di record,
- ogni record contiene un proprio identificativo interno e i valori delle proprietà figlie.

La UI utilizza questa struttura per costruire tabelle, righe ripetibili, sezioni dinamiche, in coerenza con i layout.

### Weak reference

Le proprietà di tipo weak reference non contengono il dato dell’altro item, ma una struttura leggera:

- id dell’item referenziato,
- nome dell’entità di destinazione,
- label multilingua dell’entità,
- rappresentazione sintetica (repr) dell’istanza referenziata.

Su questa base:

- la UI può mostrare liste di collegamenti,
- i servizi di dominio possono risalire agli item collegati (related items),
- le regole possono navigare queste relazioni senza vincolare lo schema.

---

## Contenuti (Content) e asset

I ZoonContent definiti a livello di entità vengono proiettati nell’Item come struttura logica per la gestione degli asset.

Concettualmente esiste una sezione del data che:

- elenca i tipi di contenuto previsti per l’entità (es. “Allegati”, “Documenti firmati”…),
- per ogni tipo di contenuto definisce:
  - entità logica del contenuto,
  - etichetta multilingua,
  - lista di asset (ognuno con le sue proprietà e structured property).

Questo consente:

- di pilotare a livello di modello quali tipi di contenuto un item può ospitare,
- di popolare l’Item runtime solo con i tipi di contenuto per cui il profilo corrente ha effettivamente permessi.

---

## Permessi sull’Item (ItemPermissions)

Invece di calcolare i permessi in UI, il backend costruisce un oggetto di permessi runtime per l’istanza:

- **visible**: componenti che il profilo può vedere,
- **writable**: componenti modificabili,
- **addable**: componenti che possono essere aggiunti (es. nuovi record in una structured property),
- **removable**: componenti che possono essere rimossi.

I componenti a cui ci si riferisce sono quelli derivati da:

- proprietà,
- proprietà strutturate,
- contenuti.

Questi elenchi sono costruiti a partire da:

- i Job associati all’entità,
- le policy attive,
- gli ACE coerenti con il principal (profilo, ruolo, gruppo, application role, ecc.).

Il risultato è un read-model già limitato alle capacità effettive dell’utente su quello specifico item.

---

## Azioni disponibili (ItemAction)

L’Item runtime contiene anche la lista delle azioni eseguibili sul record in quel momento:

Per ogni azione:

- nome logico,
- label multilingua,
- icona, colore,
- condizioni di visibilità (hiddenIf),
- condizioni di disabilitazione (disabledIf),
- script da eseguire prima e dopo (preAction, postAction),
- tipo di azione,
- componenti richiesti (quali campi devono essere valorizzati per poterla eseguire).

Anche queste azioni sono derivate da:

- Job,
- policy,
- ACE,
- stato del workflow.

La UI non deve “capire” la policy: si limita a eseguire ciò che il backend ha già deciso essere le azioni lecite per quel profilo, in quello stato, su quell’istanza.

---

## Workflow e task associato

Ogni Item è legato a un workflow di processo tramite:

- identificativo dell’istanza di processo,
- identificativo del task corrente,
- stato logico del nodo (label multilingua),
- eventuali metadati di task (TaskSummary: owner, stato, priorità, date di creazione / scadenza…).

Queste informazioni servono per:

- visualizzare lo stato del processo nel dettaglio item,
- consentire operazioni di assegnazione, presa in carico, avanzamento,
- mantenere la coerenza tra il documento business e il suo “percorso” di workflow.

---

## Relazione con le regole e il workflow (ZoonSDK)

Il comportamento dell’Item rispetto al workflow non è “automatico”, ma guidato dalle regole associate alle action e dal ZoonSDK.

Quando l’utente esegue un’azione sulla UI:

- il client invia l’Item (o una sua vista) e l’azione selezionata,
- lato backend viene eseguita la regola associata all’azione,
- la regola utilizza i servizi esposti dallo ZoonSDK per:
  - creare un nuovo item (prima persistenza dell’istanza),
  - aggiornare i dati dell’item esistente,
  - eseguire cancellazioni logiche,
  - aggiornare lo stato di workflow (es. avanzare al nodo successivo),
  - assegnare o riassegnare task,
  - impostare variabili di processo,
  - inviare notifiche o mail collegate a quell’Item.

In pratica:

- la regola decide se quell’azione corrisponde a un “semplice” salvataggio, a un avanzamento di stato, a una chiusura, a un annullamento, ecc.;
- nel farlo, usa l’Item come veicolo dei dati business e il workflow come contesto di processo.

L’Item quindi:

- viene creato, modificato o cancellato in base a ciò che la regola sceglie di fare,
- contemporaneamente la regola innesca o muove il workflow, impostando i valori e le variabili necessarie perché il processo segua il flusso configurato.

---

## CQRS light: definizione vs runtime

Dal punto di vista di architettura del dato:

- la ZoonEntity e tutte le sue componenti (proprietà, structured property, content, job, policy, workflow, layout) rappresentano il **modello di definizione**;
- l’Item (con il suo DTO, i permessi runtime, le azioni e lo stato di workflow) rappresenta il **modello runtime filtrato** per il profilo e per il contesto.

```mermaid
flowchart LR
%%{ init: { "flowchart": { "htmlLabels": false, "nodeSpacing": 50, "rankSpacing": 100 }}}%%

  %% --- SEZIONE MODELLO DI DEFINIZIONE ---
  subgraph DEF
    direction TB
    E["ZoonEntity\n- proprieta\n- structuredProperty\n- content\n- policy\n- job\n- action\n- workflow\n- layout"]
    P["Policy e ACE\n(filtrano cio che un profilo puo fare)"]
    J["Job\n(azioni e permessi)"]
    W["Workflow\n(nodi, transizioni, default workflow)"]
  end

  %% --- SEZIONE PROIEZIONE RUNTIME ---
  subgraph RUN
    direction TB
    I["ZoonItem (istanza)\n- id\n- tenant\n- data\n- workflow\n- taskSummary"]
    D["ItemDTO\n(proiezione filtrata per la UI)"]
    PERM["ItemPermissions\n(visible / writable / addable / removable)"]
    ACT["ItemActions\n(azioni eseguibili)"]
  end

  %% --- SEZIONE ESECUZIONE REGOLA/AZIONE ---
  subgraph ACTR
    direction TB
    R["Regola (Java / Janino)\nLogica custom dell'azione"]
  end

  %% --- SEZIONE PERSISTENZA + WORKFLOW ---
  subgraph SYS
    direction TB
    DB["MongoDB\nItemDocument"]
    WF["Motore Workflow\n(kie-server)"]
  end

  %% COLLEGAMENTI MODELLO -> RUNTIME
  E --> P
  P --> J
  J --> ACT
  E --> W
  E --> I

  %% Costruzione del Read Model
  I -->|trasformato da| D
  P -->|calcolo permessi| PERM
  J -->|azioni disponibili| ACT

  %% Regole e command handling
  ACT -->|utente esegue azione| R
  R -->|legge e modifica| I
  R -->|update / insert| DB
  R -->|signal / advance task| WF

  %% Workflow aggiorna l'Item
  WF -->|taskSummary e state| I

  %% UI loop
  D -->|mostrato in UI| UI["Client UI"]
  UI -->|submit form e action| ACT
```