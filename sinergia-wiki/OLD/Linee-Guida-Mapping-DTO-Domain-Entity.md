# Linee Guida Mapping DTO – Domain – Entity

## Contesto Architetturale
ZoonEngine adotta un’architettura esagonale in cui il **Domain Layer** rappresenta il cuore applicativo, mentre i dettagli tecnologici sono confinati nell’**Infrastructure Layer**.

Nel contesto di questo documento:
- per **Domain Object** si intendono gli oggetti del dominio applicativo, definiti nel package `domain.model`;
- per **Entity** si intendono esclusivamente le **entity infrastrutturali**, annotate con `@Document` e con suffisso `Document` nel nome della classe.

Il concetto di *Entity* di dominio applicativo (ad esempio `ZoonEntity`) è parte del modello concettuale del dominio e **non deve essere confuso** con le entity infrastrutturali di persistenza.

---

## Regole Generali di Mapping

- È **vietato** eseguire mapping diretto:
  - tra DTO e entity infrastrutturali;
  - tra Domain Object e DTO di input/output.
- Ogni trasformazione deve avvenire tramite mapper dedicati, localizzati nel layer appropriato.
- Il Domain Layer non conosce né dipende da DTO o entity tecnologiche.
- I mapper definiti in ZoonEngine sono **bidirezionali**: ogni mapper espone esplicitamente la trasformazione in entrambe le direzioni.

---

## Mapping Inbound (DTO ↔ Domain)

### Posizionamento dei DTO di Input
- I DTO di input risiedono nell’**Infrastructure Layer**.
- Il Domain Layer non dipende dai DTO di input.

### Interfaccia di Mapping
Il mapping tra DTO di input e oggetti di dominio è gestito da mapper **bidirezionali** che implementano l’interfaccia:

- `InputObj2DomainObjMapper<T, U>`

Questa interfaccia espone:
- la trasformazione da DTO di input a Domain Object;
- la trasformazione inversa da Domain Object a DTO di input.

### Regola di Mapping
Il flusso di mapping inbound è il seguente:

DTO di input  
→ `InputObj2DomainObjMapper`  
→ Domain Object (`domain.model`)

Il mapping inverso può essere utilizzato per:
- ricostruzione di DTO a partire dal dominio;
- supporto a casi d’uso applicativi specifici.

### Responsabilità
- Il mapper `InputObj2DomainObjMapper`:
  - è definito nel **Domain Layer**;
  - incapsula la logica di trasformazione tra DTO e dominio;
  - non introduce dipendenze tecnologiche nel Domain Layer.

---

## Mapping Outbound (Domain ↔ Entity / Output Object)

### Interfaccia di Mapping
Il mapping tra Domain Object e oggetti infrastrutturali è gestito da mapper **bidirezionali** che implementano l’interfaccia:

- `DomainObj2OutputObjMapper<T, U>`

Questa interfaccia espone:
- la trasformazione da Domain Object a oggetto infrastrutturale;
- la trasformazione inversa da oggetto infrastrutturale a Domain Object.

### Regola di Mapping
Il flusso di mapping outbound è il seguente:

Domain Object  
→ `DomainObj2OutputObjMapper`  
→ oggetto infrastrutturale

Gli oggetti di destinazione possono essere:
- entity di persistenza MongoDB (`@Document`, suffisso `Document`);
- oggetti di integrazione (Keycloak, JBPM);
- DTO di output REST.

### Responsabilità
- Il mapper `DomainObj2OutputObjMapper`:
  - è definito nell’**Infrastructure Layer**;
  - implementa una **unica interfaccia comune**, indipendentemente dalla tecnologia di destinazione;
  - incapsula completamente la trasformazione tra dominio e rappresentazioni tecnologiche.

---

## Validazioni e Trasformazioni

- Le validazioni **sintattiche** (formato, obbligatorietà dei campi, ecc.) devono avvenire **prima** dell’ingresso nel Domain Layer.
- Le validazioni **semantiche e di business**:
  - sono responsabilità esclusiva del Domain Layer;
  - generano eccezioni di dominio.

---

## Regole di Aggiornamento e Mutabilità

### Aggiornamenti (Update / Patch)
- Il DTO di input contiene **l’oggetto completo** da modificare.
- Il flusso è il seguente:
  1. DTO di input trasformato in Domain Object tramite mapper inbound;
  2. nel **Service di dominio** vengono:
     - applicate le regole di business;
     - valorizzati eventuali campi aggiuntivi;
  3. il Domain Object viene trasformato in entity infrastrutturale tramite mapper outbound;
  4. nel **Service di dominio**, dopo la conversione `domainObj2OutputObject(...)` e prima della persistenza, vengono valorizzati i campi di audit.

### Campi di Audit
I campi di audit sono valorizzati nel **Service di dominio** nella fase compresa tra:
- trasformazione Domain → Output Object (entity/oggetto infrastrutturale),
- invocazione della persistenza.

Campi gestiti:
- `creationUser`
- `creationDate`
- `modificationUser`
- `modificationDate`
- `cancellationUser`
- `cancellationDate`
