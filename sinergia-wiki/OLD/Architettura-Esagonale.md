# 1. Architettura Esagonale

## 2. Scopo
Descrivere in modo tecnico e aderente al codice come ZoonEngine implementa l’architettura esagonale, evidenziando ruoli, responsabilità, separazione dei layer e il flusso tipico di un caso d’uso applicativo.

## 3. Contesto architetturale
ZoonEngine adotta una struttura a quattro layer:

- **Application Layer**  
  Contiene i casi d’uso, gli input port e gli output port.  
  Orchestrazione pura, nessuna logica tecnologica.

- **Domain Layer**  
  Contiene il modello concettuale (entità, policy, workflow, eventi, servizi di dominio).  
  Totalmente privo di annotazioni Spring e di dipendenze infrastrutturali.

- **Infrastructure Layer**  
  Contiene gli adapter che implementano gli output port: persistenza Mongo, IDM Keycloak, JBPM, file management, event handling, integrazione REST, code engine, Mongock.  
  Gestisce anche controller REST, documenti di persistenza e mapper verso il dominio.

- **Config**  
  Definisce i bean Spring e collega input port, servizi di dominio e adapter.  
  Mantiene il dominio indipendente da framework.

L’architettura segue il principio della dependency inversion:  
il dominio dipende solo da se stesso, l’application layer dipende dal dominio e dalle interfacce, l’infrastruttura implementa gli adapter che dipendono dal dominio.

## 4. Responsabilità

### 4.1 Application Layer
- Espone i casi d’uso tramite UseCase e input port.  
- Converte i DTO in modelli di dominio con mapper dedicati.  
- Coordina le operazioni di dominio.  
- Interagisce con gli output port per attivare operazioni su persistenza o sistemi esterni.  
- Non contiene logica tecnica o dipendenze infrastrutturali.

### 4.2 Domain Layer
- Modella concetti centrali come ZoonEntity, workflow, policy, permessi e contenuti.  
- Implementa logica di business tramite servizi di dominio (es. `ZoonEntityService`).  
- Espone eccezioni e regole che rappresentano vincoli applicativi.  
- Non conosce DTO, controller, MongoDB, REST o motori esterni.

### 4.3 Infrastructure Layer
- Implementa gli output port con adapter tecnologici.  
- Per ZoonEntity include:
  - `ZoonEntityDocument` → modello di persistenza per MongoDB;  
  - `ZoonEntityDocumentMapper` → conversione tra dominio e documento;  
  - componenti REST come `ZoonEntityController`.  
- Utilizza utility esterne come `SecurityUtils` per il contesto utente.  
- Mantiene il controller REST completamente separato dal dominio.

### 4.4 Config
- Definisce i bean dei servizi applicativi e di dominio.  
- Collega input port, servizi di dominio e adapter tecnologici.  
- Garantisce che il dominio rimanga libero da annotazioni Spring.

## 5. Dettagli implementativi

### 5.1 Catena di gestione ZoonEntity
Il flusso per la gestione di una ZoonEntity segue questo ordine:

- **ZoonEntityController**  
  Entry point REST.  
  Riceve richieste HTTP, costruisce `ZoonEntityDTO`, estrae il contesto di sicurezza e delega all’application layer.

- **ZoonEntityUseCase**  
  Implementazione dell’input port.  
  Converte il DTO in `ZoonEntity` tramite `ZoonEntityMapper`.  
  Applica orchestrazione del caso d’uso.  
  Invoca `ZoonEntityService` e gli output port.

- **ZoonEntityService**  
  Servizio di dominio: regole, validazioni, versioni, coerenza interna dell’aggregato.  
  Non conosce DTO o infrastruttura.

- **ZoonEntityDocumentMapper**  
  Traduce tra `ZoonEntity` e `ZoonEntityDocument` per la persistenza.

- **ZoonEntityDocument (Mongo)**  
  Struttura dati persistita su database.  
  Utilizzata solo nell’infrastruttura.

- **Output port + Persistence Adapter**  
  Utilizzano i mapper documentali e il MongoDbAdapter per salvare o recuperare il modello.

### 5.2 Orientamento delle dipendenze
- Controller → UseCase (input port)  
- UseCase → DomainService + OutputPort  
- OutputPort → Adapter (Infrastructure)  
- Domain → nessuna dipendenza verso i layer esterni  
- Mapping segregato in componenti dedicati
