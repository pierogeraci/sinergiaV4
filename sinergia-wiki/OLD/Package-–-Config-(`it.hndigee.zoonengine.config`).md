# Package – Config (`it.hndigee.zoonengine.config`)

Il package `it.hndigee.zoonengine.config` contiene la configurazione centralizzata dei **bean Spring** necessari al funzionamento di ZoonEngine.  
La scelta architetturale è intenzionale:  
➡️ **il domain layer rimane completamente libero da annotazioni Spring** (`@Service`, `@Component`, ecc.)  
➡️ **tutte le istanze dei servizi applicativi e di dominio vengono dichiarate qui, in un unico punto**, favorendo la coerenza, la leggibilità e l’indipendenza dal framework.

Questa soluzione permette di preservare i principi dell’architettura esagonale e garantire un dominio realmente puro.

---

## Obiettivi del package

Il package ha tre obiettivi principali:

### **1. Definire i bean Spring di ZoonEngine**
La classe `BeanConfig` espone tramite `@Bean` tutte le istanze dei:

- **Domain Service**
- **Application Service / TX Facade**
- **Adapter infrastructure** (port implementati)
- **Mapper verso gli entity/document**
- **Service compositi del motore (ZoonSDK, Workflow, Entity, Permission, Policy, ecc.)**

Tutti questi componenti vengono istanziati tramite injection esplicita delle dipendenze.

---

### **2. Isolare il dominio e l’application layer dal framework Spring**

Il dominio:

- non contiene annotazioni Spring  
- non ha cicli di dipendenze impliciti  
- non dipende dal meccanismo di scanning dei componenti

Grazie al package `config`:

- la costruzione degli oggetti rimane **esplicita e controllata**
- è possibile analizzare il **grafo delle dipendenze applicativo** partendo da un solo file
- si semplifica l'adozione di tecniche di refactoring, testabilità e sostituzione degli adapter

---

### **3. Centralizzare la composizione dell’applicazione**

`BeanConfig` funge da **composition root**, un concetto tipico delle architetture a esagoni:

- tutte le dipendenze del motore vengono composte qui
- gli adapter sono passati ai servizi attraverso interfacce (port)
- i servizi più complessi (Entity, Workflow, SDK, Policy, Permission…) vengono dichiarati in modo leggibile e lineare

Questo approccio rende la configurazione stabile e autosufficiente, migliorando tracciabilità e manutenibilità.

---

## Struttura della classe `BeanConfig`

La classe è annotata con:

```java
@Configuration
public class BeanConfig {
    ...
}
