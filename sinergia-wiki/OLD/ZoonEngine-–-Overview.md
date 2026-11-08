## 3.1.1 Contesto architetturale
ZoonEngine è il nuovo core centrale della piattaforma Zoon.  
Sostituisce integralmente il precedente modulo legacy mantenendo invariati i contratti dati verso la UI e i microservizi esistenti.  
Il sistema introduce un dominio dinamico configurabile, supportato da workflow, policy, permessi, contenuti, regole e runtime Java.

In quanto piattaforma low-code, l’applicazione amministrativa definisce dinamicamente entità, proprietà, workflow e regole. Il motore interpreta tali configurazioni a runtime e ricostruisce il modello applicativo senza necessità di rilasci software.

La scelta di MongoDB è coerente con questa natura dinamica: consente un data modeling flessibile, entità eterogenee, evoluzione strutturale senza migrazioni invasive e la creazione dinamica di indici ottimizzati alle ricerche.  
Parallelamente, l’architettura esagonale garantisce la separazione tra dominio, application layer e infrastruttura, isolando comportamento e configurazioni dal dettaglio tecnologico.

ZoonEngine assicura compatibilità retroattiva tramite il modello CQRS Light, che produce ItemDTO a partire dal dominio interno senza modificare i contratti legacy.  
La propagazione degli effetti applicativi è gestita tramite Event-Driven Integration con pubblicazione degli eventi, listener dedicati e tracciamento nell’event store.

## 3.1.2 Responsabilità
- Interpretare configurazioni low-code e trasformarle in comportamento applicativo.  
- Modellare entità, workflow, policy e regole in modo dinamico.  
- Mantenere indipendenti UI e microservizi legacy dalla struttura interna del dominio.  
- Fornire un motore centrale evolutivo, modulare e sostituibile.  
- Offrire integrazioni verso sistemi esterni (Keycloak, JBPM, file, MongoDB).  
- Garantire retrocompatibilità e continuità operativa.

## 3.1.3 Dettagli implementativi
- Persistenza schema-less e configurabile tramite MongoDB.  
- Adapter infrastrutturali per IDM, workflow engine, file, eventi, regole, REST.  
- Application layer basato su input/output port.  
- Dominio puro e autonomo da tecnologie esterne.  
- Supporto all’esecuzione dinamica di regole tramite Janino Java Runtime Engine.

## 3.1.4 Considerazioni architetturali
- Il dominio interpreta configurazioni invece di essere hard-coded.  
- Le entità evolvono senza necessità di alterare la struttura del database.  
- La combinazione esagonale + CQRS Light + Event-Driven Integration abilita un core altamente estendibile.  