# Package – Infrastructure Layer (`it.hndigee.zoonengine.infrastructure`)

Il package `it.hndigee.zoonengine.infrastructure` rappresenta lo **strato infrastrutturale** di ZoonEngine ed è uno dei tre livelli principali dell’architettura esagonale del framework.  
Il suo scopo è fornire **adapter tecnici** e componenti di integrazione con sistemi esterni, nascondendo al dominio e all’application layer ogni dettaglio implementativo relativo alle tecnologie utilizzate.

---

## Ruolo nello schema esagonale

All’interno dell’architettura esagonale:

- **il dominio** definisce il *cosa* deve essere fatto (regole, entità, servizi di business);
- **l’application layer** coordina i casi d’uso (*input port*, orchestrazione, DTO, mappature);
- **l’infrastructure layer** realizza il *come*, implementando i *port* verso il mondo esterno.

Lo strato infrastructure è quindi la “periferia” dell’esagono e concretizza il concetto di **adapter**, permettendo al dominio di essere indipendente dalla tecnologia.

Lo strato di infrastructure **NON** rilancia eccezioni a meno di quelle specificatamente di runtime demandando allo strato di business le logiche da applicare.

Le findById in tal senso ritornano sempre oggetti optional e pertanto sarà lo strato di business a decidere se ritornare eccezioni di tipo NotFound oppure gestire il caso che la find non ha prodotto risultati.
 
## Tipologie di componenti presenti

Lo strato infrastrutturale contiene tutte le implementazioni tecnologiche richieste dal motore ZoonEngine.  
In particolare, il package è ulteriormente suddiviso in sottopackage funzionali:


- **Changelog - it.hndigee.zoonengine.infrastructure.changelog **
  - ChangeUnit per gestione dei dati di configurazine applicativa

- **Code Engine - it.hndigee.zoonengine.infrastructure.codengine **  
  - caricamento e compilazione runtime 
  - esecuzione dinamica di logica custom scritta in Java   

- **Communication - it.hndigee.zoonengine.infrastructure.communication **  
  - invio email attraverso il microservizio servizio communicator  

- **Eventi Applicativi (Spring Events) - it.hndigee.zoonengine.infrastructure.event**  
  - pubblicazione degli eventi interni generati dal dominio  
  - pubblicazione e persistenza degli eventi interni generati dal dominio  

- **Exception - it.hndigee.zoonengine.infrastructure.exception **  
  - exception handler eccezioni di business e runtime 

- **Identity Management (Keycloak) - it.hndigee.zoonengine.infrastructure.idm**  
  - recupero dati utente  
  - propagazione delle informazioni utenti, gruppi e ruoli
  - password management
 
- **JBPM - it.hndigee.zoonengine.infrastructure.jbpmn **  
  - interfaccia di comunicazione verso componente front end di jbpm per gestione dati utente 

- **Persistence - it.hndigee.zoonengine.infrastructure.persistence **  
  - astrazione primitive di interfacciamento con MongoDB
  - gestione dei file e allegati tramite GridFS  

- **Rest - it.hndigee.zoonengine.infrastructure.rest.adapter **  
  - comunicazione via Rest con microservizi 
  - controller esposti verso admin console e microservizi

- **Security - it.hndigee.zoonengine.infrastructure.security **  
  - utility gestione e decodifica token Oauth
  
- **Workflow Engine (JBPM) - it.hndigee.zoonengine.infrastructure.workflow **  
  - astrazione primitive di avvio, avanzamento e gestionedei processi  

Questi sottopackage saranno documentati nelle rispettive sezioni del wiki dedicate agli adapter (capitolo *3.4 Adapter e Port*).



