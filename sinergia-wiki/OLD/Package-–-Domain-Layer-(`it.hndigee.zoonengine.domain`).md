# Package – Domain Layer (`it.hndigee.zoonengine.domain`)

Il package `it.hndigee.zoonengine.domain` rappresenta il **cuore logico del motore ZoonEngine**, secondo i principi dell’architettura esagonale.  
È lo strato dove risiede la **logica di business**, il comportamento degli oggetti di dominio, le regole applicative e gli eventi di dominio che descrivono ciò che accade all’interno del sistema.

Il dominio è intenzionalmente **indipendente da qualsiasi tecnologia**:  
non contiene riferimenti a database, framework web, JBPM, Keycloak, REST client o altri strumenti infrastrutturali.

---

## Ruolo nello schema esagonale

Nel modello esagonale:

- il **domain layer** definisce *le regole e il significato* di ciò che il sistema deve fare;
- l’**application layer** coordina i casi d’uso che coinvolgono il dominio;
- l’**infrastructure layer** fornisce la tecnologia necessaria a supportare tali regole.

Il dominio, pertanto, incarna:

- il **modello concettuale** del sistema
- la **logica di comportamento** degli oggetti di dominio
- la **produzione di eventi di dominio** quando accade qualcosa di rilevante
- la **produzione di eccezioni di business** quando vengono violate regole o vincoli applicativi core
---

## Tipologie di componenti presenti

Il dominio è organizzato in più categorie logiche di classi, ognuna con un ruolo chiaro.

---

### **1. Domain Model (Entità di dominio)**

Racchiudono:

- rappresentazione dei concetti fondamentali del motore
- attributi e stato degli oggetti di dominio
- comportamento e regole che governano gli oggetti di dominio

Gli oggetti del dominio **non dipendono da DTO**, configurazioni tecniche o formati di persistenza.

Sono oggetti ricchi (*rich domain model*), non semplici strutture dati e che possono incarnare comportamenti e logiche.

---

### **2. Value Object**

Oggetti immutabili che modellano valori atomici significativi, ad esempio:

- stati di workflow
- identificativi logici
- insiemi di configurazioni
- proprietà derivate

Sono sempre **immutabili** e garantiscono coerenza interna del modello.

---

### **3. Domain Services**

Componenti che esprimono **regole di business **.

Rappresentano l'implementazione delle interfacce di Inputport o TransactionFacade dello strato di application.

---

### **4. Domain Exceptions**

Il dominio espone eccezioni fortemente semantiche.  
Sono utilizzate per segnalare violazioni delle regole del modello.

Sono eccezioni **checked o runtime**, ma con finalità di segnalazione semantica per gli strati superiori.

---

### **5. Domain Events**

Rappresentano **eventi puramente interni al dominio**, come:

Gli eventi di dominio:

- sono prodotti dal dominio stesso
- vengono pubblicati dall’application layer attraverso apposito output port
- sono un meccanismo di disaccoppiamento tra le parti del sistema

Nel framework ZoonEngine vengono poi mappati su:

- **Spring Application Events** come meccanismo di propagazione interna
- eventuale persistenza (infrastructure) se prevista

---

### **6. Utility e Costanti **

Il dominio può contenere:

- helper funzionali
- enumeratori semantici
- costanti

Sono componenti a supporto del modello, privi di responsabilità infrastrutturali.

### **7. Contratti per la ricerca (Search Model)**

Il package contiene anche gli oggetti necessari alla richiesta di ricerca:

- oggetti `SearchCriteria`
- oggetti `SearchFilter`  
- oggetti `SearchSortOrder`
- oggetti `SearchType`

Questi componenti definiscono **il vocabolario applicativo** della ricerca e vengono poi tradotti in query concrete dagli adapter di persistenza.

---

