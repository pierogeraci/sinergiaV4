# Package – Application Layer (`it.hndigee.zoonengine.application`)

Il package `it.hndigee.zoonengine.application` rappresenta lo **strato applicativo** del framework ZoonEngine.  
È responsabile dell’orchestrazione dei casi d’uso, dell’esposizione delle funzionalità del motore verso l’esterno e della definizione delle **porte (port)** che il layer infrastructure deve implementare.

Si colloca tra:

- il **domain layer**, che contiene logica e modelli di business,
- e l’**infrastructure layer**, che fornisce adapter tecnologici verso database, workflow engine, Keycloak, microservizi, ecc.

---

## Ruolo nello schema esagonale

Nell’architettura esagonale, l’application layer:

- **espone porte in ingresso (Input Port)** utilizzate dai controller REST
- **espone porte in uscita (Output Port)** implementate poi dall’infrastructure layer
- **espone i transaction facade dei metodi di business transazionali
- **contiene i mapper DTO ↔ modelli di dominio**


In sintesi:

> Il domain layer definisce *le regole*,  
> l’application layer definisce *i casi d’uso*,  
> l’infrastructure layer definisce *come tali casi d’uso parlano con sistemi esterni*.

---

## Tipologie di componenti presenti

Il package contiene diverse categorie di classi, tutte orientate alla corretta separazione dei ruoli secondo il modello esagonale.

### **1. Input Port**
Interfacce che rappresentano i casi d’uso disponibili verso l’esterno.  
Sono tipicamente chiamate dai controller REST presenti nell’infrastructure layer.

Gli input port esprimono **intenzioni di business**, non implementazioni tecniche.

---

### **2. Output Port**

Interfacce che definiscono **contratti tecnologici richiesti dall'application layer**, ad esempio:

Queste interfacce vengono poi **implementate nei rispettivi adapter** dello strato infrastructure.

---
### **3. Transaction Facade **

Include:

- Interfacce che annotano come transazionali alcuni  metodi implmentati nello strato di business


I transaction facade permettono di mantenere:

- dominio pulito dal dettaglio implementativo per la gestione delle transazioni

---

### **4. Mapper DTO TO DOMAIN OBJECT **

Include:

- DTO in ingresso/uscita per i controller REST
- mapper tra DTO ↔ domain model

I mapper permettono di mantenere:

- dominio pulito da dettagli tecnici
- controlli REST puliti da logica applicativa
- conversioni coerenti e centralizzate

---


