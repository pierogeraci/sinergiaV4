# 1.3 Componenti Principali del Sistema

## 1.3.1 Contesto
L’ecosistema Zoon è composto da un insieme di servizi coordinati che collaborano per offrire una piattaforma low-code completa per la configurazione, l’orchestrazione e la gestione del dominio applicativo. I componenti si dividono in due macro-gruppi: i microservizi Zoon Spring Boot e il motore centrale ZoonEngine. Entrambi interagiscono con Keycloak per l’autenticazione e la gestione delle identità, condividono lo strato di persistenza basato su MongoDB e comunicano con componenti esterni secondo l’architettura illustrata.

## 1.3.2 Zoon Spring Boot Microservices
Questo insieme di servizi compone il perimetro applicativo storico della piattaforma. Ogni microservizio implementa funzionalità verticali dedicate, mantenendo i contratti dati e gli endpoint utilizzati dal Client UI e dalle integrazioni esterne. Il loro compito principale è consumare il modello ItemDTO prodotto dal nuovo core, garantendo la piena retrocompatibilità del sistema.

I principali microservizi sono:

- zoon-core, orchestratore centrale e punto di accesso dei servizi legacy;
- zoon-client, dedicato alle operazioni e ai dati lato utente;
- zoon-entity, gestione entità in logica legacy;
- zoon-api, punto di esposizione dei servizi verso applicazioni esterne;
- zoon-user-manager, gestione utenti e profili lato ecosistema;
- zoon-configurator, configurazioni applicative;
- zoon-log-manager, gestione log applicativi;
- communicator, servizi di comunicazione.

Questi servizi continuano a funzionare senza modifiche grazie al modello CQRS Light adottato da ZoonEngine, che traduce dinamicamente le configurazioni del dominio in ItemDTO compatibili con i modelli precedenti.

## 1.3.3 ZoonEngine – Motore Centrale
ZoonEngine rappresenta il cuore applicativo e sostituisce la logica legacy mantenendo intatti gli endpoint consumati dalla UI. Il motore implementa un’architettura esagonale rigorosa, con dominio puro, application layer basato su port e adapter e una serie di componenti infrastrutturali che gestiscono integrazioni e persistenza.

### Application Layer
Contiene i casi d’uso, gli input e output port e la logica di orchestrazione delle operazioni applicative.  
Coordina dominio e infrastruttura senza includere logica tecnologica.

### Domain Layer
Include entità, workflow, policy, permessi, azioni, nodi, contenuti e servizi di dominio.  
Definisce il comportamento dell’applicazione ed è interamente indipendente dalla tecnologia.

### Infrastructure Layer
Contiene gli adapter tecnologici verso:

- persistenza MongoDB,
- gestione file GridFS e metadatazione,
- Keycloak per utenti, gruppi e ruoli,
- motore JBPM per processi e workflow,
- esecuzione regole tramite Janino,
- integrazione REST verso microservizi legacy,
- gestione e pubblicazione eventi applicativi.

Comprende inoltre i controller REST pubblicati dal motore ed esposti sia verso l'applicazione angular AdminUI che verso i microservizi zoon-user-manager e zoon-entity che garantiscono la retrocompatibilità dell'engine con il vecchio motore legacy.

### Config
Include la definizione dei bean Spring e i collegamenti fra layer applicativo, dominio e adapter.

## 1.3.4 Gestione Identità – Keycloak
Keycloak è il sistema centralizzato di autenticazione e autorizzazione.  
Sia i microservizi Zoon sia ZoonEngine utilizzano Keycloak per:

- login e validazione dei token,
- gestione utenti configurata da ZoonEngine tramite adapter,
- propagazione dei profili verso i microservizi che li consumano.

## 1.3.5 Persistenza
L’intero ecosistema utilizza un datastore comune basato su MongoDB, scelto per la sua capacità di gestire modelli dati dinamici e altamente variabili.

Sono presenti:

- documenti applicativi per entità, workflow, policy e configurazioni,
- GridFS per la persistenza dei file e degli asset,
- change unit Mongock per l’inizializzazione e la migrazione delle configurazioni essenziali.

## 1.3.6 Componenti Esterni
ZoonEngine integra inoltre componenti esterni fondamentali:

- JBPM Workflow Engine per l’esecuzione dei processi,
- Janino Java Runtime Engine per la compilazione ed esecuzione di regole dinamiche,
- repository Spring e altri servizi di supporto.
- JBPM workflow engine.

## 1.3.7 Vista d’Insieme
Nel complesso, la piattaforma è composta da microservizi che mantengono l’esposizione esterna e da un core centrale che gestisce la logica applicativa evoluta. Il dominio configurabile, la persistenza schema-less e il runtime dinamico di regole permettono a ZoonEngine di adattarsi rapidamente alle esigenze applicative, mantenendo coerenza e retrocompatibilità verso i servizi esistenti.
