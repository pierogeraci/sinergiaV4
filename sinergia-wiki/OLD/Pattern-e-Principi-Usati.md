# 1. Pattern e Principi Usati

## 2. Scopo
Introdurre i principi architetturali e i pattern applicativi che guidano l’implementazione di ZoonEngine, evidenziando come tali scelte siano applicate nel codice e supportino evoluzione, modularità e sostituibilità dell’intero ecosistema.

## 3. Contesto
ZoonEngine applica un insieme di principi coerenti e concreti che emergono direttamente dalla struttura del progetto.  
Questi pattern non sono adottati in modo teorico, ma come risposta pratica alle esigenze di:

- separazione dei ruoli tra dominio, API e infrastruttura  
- compatibilità con i servizi legacy  
- evoluzione del core senza impatti sulla UI  
- integrazione modulare con sistemi esterni  

I principi principali sono: Architettura Esagonale, CQRS Light ed Event-Driven Integration.  
Trasversalmente, l’uso sistematico di mapper espliciti assicura isolamento tra modelli e layer.

## 4. Principi fondanti

### 4.1 Architettura Esagonale
- Separazione netta tra **Domain**, **Application** e **Infrastructure**.  
- Il dominio non dipende da tecnologia né da Spring.  
- L’application layer orchestra i casi d’uso tramite input/output port.  
- L’infrastruttura implementa gli adapter tecnologici (Mongo, Keycloak, JBPM, file, REST).  
- Le dipendenze puntano sempre verso il dominio.

### 4.2 CQRS Light
- Modello di **comando** interno rappresentato dal dominio Zoon (ZoonEntity, workflow, policy).  
- Modello di **lettura** rappresentato da ItemDTO, generato dinamicamente dal dominio.  
- UI e servizi legacy continuano a usare i modelli esistenti.  
- Nessun event sourcing, nessun database separato: solo separazione disciplinata dei modelli.

### 4.3 Event-Driven Integration
- Il dominio genera eventi applicativi.  
- L’infrastruttura li pubblica nel sistema Spring Events e li persiste in un event store.  
- Listener sincroni o asincroni reagiscono agli eventi applicativi.  
- Il pattern garantisce allineamento e propagazione dei cambiamenti verso componenti esterni mantenendo disaccoppiamento.

## 5. Mapping come principio trasversale
ZoonEngine utilizza mapper dedicati per garantire la netta separazione dei modelli tra i layer:

- **REST DTO ↔ Domain Model** tramite mapper applicativi.  
- **Domain Model ↔ Mongo Document** tramite mapper infrastrutturali.  
- **Domain Model ↔ rappresentazioni esterne** (Keycloak, JBPM, eventi) tramite adapter e mapper specifici.  

Questo approccio rende esplicita ogni trasformazione, evita dipendenze tra i layer e mantiene coesione e leggibilità del flusso dati.

## 6. Sintesi finale
- L’Architettura Esagonale definisce la struttura e la direzione delle dipendenze.  
- Il CQRS Light separa modello interno e modello legacy garantendo retrocompatibilità.  
- L’Event-Driven Integration gestisce la propagazione degli effetti applicativi nel sistema.  
- I mapper consolidano e rendono tracciabili tutte le trasformazioni tra modelli.

Insieme, questi pattern costituiscono il nucleo architetturale di ZoonEngine, supportandone la sostituibilità, l’evoluzione e l’integrazione modulare nel suo ecosistema.
