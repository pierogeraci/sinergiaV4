# Linee Guida di Sviluppo

## Contesto Architetturale
ZoonEngine adotta un’**Architettura Esagonale (Ports & Adapters)** con separazione rigorosa dei layer:
- Application Layer
- Domain Layer
- Infrastructure Layer
- Config Layer

Ogni layer ha responsabilità precise e **non sovrapponibili**.  
La violazione delle regole di separazione dei layer è considerata un errore architetturale.

---

## Regole di Separazione dei Layer

### Domain Layer
È **vietato** che il Domain Layer:
- contenga dipendenze da framework o librerie esterne (Spring, MongoDB, REST, Security, Workflow, ecc.);
- contenga annotazioni di framework;
- conosca dettagli tecnologici o infrastrutturali.

Il Domain Layer:
- è composto esclusivamente da **codice Java puro**;
- contiene entità, value object, domain service, eventi ed eccezioni di dominio;
- rappresenta l’unica fonte di verità delle regole di business.

---

### Application Layer
È **vietato** che l’Application Layer:
- contenga logica di persistenza;
- contenga logica tecnologica o di integrazione.

L’Application Layer:
- espone le funzionalità applicative tramite **Input Port (Use Case)**;
- astrae i componenti esterni tramite **Output Port**;
- orchestra i casi d’uso e coordina il Domain Layer;
- espone i servizi transazionali tramite **TxFacade**, annotate a livello applicativo per evitare qualsiasi dipendenza da framework nel Domain Layer.

---

### Infrastructure Layer
È **vietato** che l’Infrastructure Layer:
- contenga regole di business;
- contenga validazioni di dominio.

L’Infrastructure Layer:
- implementa gli **Output Port** definiti dall’Application Layer;
- gestisce esclusivamente aspetti tecnologici (persistenza, integrazioni, sicurezza, workflow, comunicazioni);
- restituisce dati sotto forma di oggetti, collezioni (anche vuote) o `Optional`.

---

## Gestione delle Transazioni

La gestione delle transazioni **deve risiedere esclusivamente nell’Application Layer**.

Regole:
- le transazioni sono definite tramite annotazioni applicate alle **TxFacade**;
- una TxFacade implementa la stessa interfaccia dell’Input Port del relativo servizio applicativo;
- ogni metodo transazionale rappresenta un **caso d’uso applicativo**;
- il Domain Layer non è a conoscenza del concetto di transazione.

---

## Uso delle Eccezioni (Linee Guida Generali)

- Le **eccezioni di business** sono definite ed emesse **esclusivamente dal Domain Layer**.
- L’Infrastructure Layer:
  - non lancia eccezioni di business;
  - restituisce risultati sotto forma di collezioni (eventualmente vuote) o `Optional`;
  - può propagare eccezioni runtime non gestibili a livello infrastrutturale.
- La decisione se un dato mancante, vuoto o nullo costituisca un errore di business è responsabilità del **Domain Layer**.

---

## Naming e Responsabilità delle Classi

### Service
- `Service`: esclusivamente **service di business** nel Domain Layer.

### Port
- `UseCase`: Input Port (Application Layer).
- `OutputPort`: Output Port (Application Layer).

### Transaction Facade
- `TxFacade`: interfacce e implementazioni dei servizi transazionali (Application Layer).

### Adapter
- `Adapter`: implementazioni degli Output Port (Infrastructure Layer), ad esempio:
  - `MongoDbAdapter`
  - `JbpmnAdapter`
  - `KeycloakAdapter`

### Mapper
- `InputObj2DomainObjMapper<T, V>`:
  - definiti nel **Domain Layer**;
  - mappano oggetti di input in oggetti di dominio.
- `DomainObj2OutputObjMapper<V, D>`:
  - definiti nell’**Infrastructure Layer**;
  - mappano oggetti di dominio in oggetti tecnologici (documenti MongoDB, oggetti Keycloak, JBPM, ecc.).

È **vietato** introdurre classi generiche prive di responsabilità chiara (es. `Manager`, `Helper`, `GenericUtils`).

---

## Evoluzione del Codice

- Il Domain Layer **non deve essere modificato** per esigenze infrastrutturali.
- Le nuove integrazioni devono essere introdotte tramite:
  - nuovi Output Port;
  - nuovi Adapter nell’Infrastructure Layer.
- Le estensioni devono preservare la **compatibilità semantica** del dominio esistente.
