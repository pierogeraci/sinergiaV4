# Integration Test Specification

## Contesto architetturale
ZoonEngine integra componenti esterni (es. MongoDB, JBPM/KIE Server, Business Central, Keycloak).  
I test devono verificare il comportamento reale dell’applicazione in un contesto eseguibile, includendo:
- wiring Spring Boot,
- configurazione dinamica delle properties,
- dipendenze esterne avviate a runtime tramite container.

---

## Tipologia di test
In ZoonEngine:
- **non esistono unit test**;
- **tutti i test sono Integration Test**.

Ogni test viene eseguito con:
- `@SpringBootTest`
- Testcontainers attivi

---

## Requisiti di copertura

### Copertura layer Service
Le classi di test devono coprire:
- **tutto lo strato di service**;
- **tutti i metodi esposti** dai service.

### Copertura Adapter
Le classi di test devono coprire:
- **tutti i metodi di tutti gli adapter** (implementazioni di Output Port).

---

## Simulazione dei componenti esterni
Tutti i componenti esterni sono simulati tramite **Testcontainers** e avviati a runtime.

Caratteristiche:
- i container sono avviati prima dell’esecuzione dei test;
- le property applicative sono iniettate dinamicamente tramite `@DynamicPropertySource`;
- il test esegue contro endpoint/servizi reali esposti dai container.

---

## Classi base di test
Sono disponibili tre classi base, selezionabili in base ai componenti richiesti dal test.  
Una classe di test deve estendere la classe base appropriata in funzione delle dipendenze esterne necessarie.

### 1. TestContainersManager
Classe base completa che avvia:
- MongoDB
- KIE Workbench (Business Central)
- KIE Server (con deployment container)
- Keycloak (con realm import)

Annotazioni e configurazione:
- `@Testcontainers`
- `@SpringBootTest`
- `@TestInstance(TestInstance.Lifecycle.PER_CLASS)`

Note operative:
- avvio orchestrato tramite `Startables.deepStart(...)`;
- `kieServer` avviato dopo il deepStart degli altri componenti;
- attese di readiness tramite `Wait.forHttp(...)` con timeout elevati.

Property registrate dinamicamente:
- issuer e parametri Keycloak (resource server + credenziali test)
- endpoint e credenziali KIE Server
- `spring.data.mongodb.uri` verso MongoDB container

---

### 2. TestContainersManagerLight
Classe base “light” che avvia:
- MongoDB
- KIE Server

Annotazioni e configurazione:
- `@Testcontainers`
- `@SpringBootTest`
- `@TestInstance(TestInstance.Lifecycle.PER_CLASS)`

Property registrate dinamicamente:
- endpoint e credenziali KIE Server
- `spring.data.mongodb.uri` verso MongoDB container

---

### 3. TestContainersManagerRS
Classe base con MongoDB in modalità Replica Set, utilizzabile quando sono richieste capacità specifiche (es. transazioni).

Componenti avviati:
- MongoDB con `--replSet rs0`
- KIE Server
- KIE Workbench (Business Central)
- Keycloak (con realm import)

Caratteristiche operative:
- inizializzazione del replica set dopo l’avvio (`rs.initiate(...)`);
- verifica dello stato del replica set tramite:
  - `rs.status()`, `rs.conf()`, `db.isMaster()` via `mongosh`;
  - connessione Java driver e verifica PRIMARY;
  - test di transazione con sessione e commit.

Property registrate dinamicamente:
- issuer e parametri Keycloak (resource server + credenziali test)
- endpoint e credenziali KIE Server
- `spring.data.mongodb.uri` verso MongoDB replica set

---

## Regole di implementazione delle classi di test

### Scelta della classe base
Ogni test deve:
- estendere `TestContainersManager` quando servono MongoDB + Keycloak + Business Central + KIE Server;
- estendere `TestContainersManagerLight` quando servono solo MongoDB + KIE Server;
- estendere `TestContainersManagerRS` quando è necessario MongoDB in Replica Set.

### Ambito di verifica
Ogni test deve:
- invocare i metodi del service e verificare l’interazione reale con gli adapter;
- verificare la corretta integrazione con i container avviati a runtime;
- non utilizzare mock per i componenti esterni coperti da Testcontainers.

---
