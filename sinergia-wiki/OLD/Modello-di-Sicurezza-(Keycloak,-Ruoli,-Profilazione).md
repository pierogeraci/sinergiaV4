# 1.5 Modello di Sicurezza (Keycloak, Gruppi, Ruoli, Profilazione)

## 1.5.1 Scopo

Questa sezione descrive in modo tecnico, dettagliato e aderente al comportamento reale dell’ecosistema Zoon il modello di sicurezza applicativo. Il modello integra autenticazione e gestione dell’identità tramite Keycloak, profilazione e autorizzazione tramite MongoDB e policy applicative, propagazione del contesto di sicurezza tramite header tra microservizi, controlli runtime effettuati da ZoonEngine sugli endpoint esposti ai microservizi legacy e integrazione multi-tenant con JBPM. La documentazione illustra come utenti, ruoli, gruppi e profili vengono gestiti, propagati e verificati lungo tutta la catena applicativa.

## 1.5.2 Contesto architetturale

La sicurezza della piattaforma Zoon adotta un modello multi-layer che combina sistemi esterni (Keycloak e JBPM), storage applicativo (MongoDB), logiche di dominio (policy e workflow delle ZoonEntity) e controlli runtime in ZoonEngine. La piattaforma è multi-tenant, e ogni tenant possiede un proprio realm Keycloak, un proprio database MongoDB e una propria coppia di istanze JBPM (Business Central e KIE Server). L’ecosistema utilizza Keycloak come autorità di autenticazione e gestione dell’identità, mentre MongoDB funge da fonte autoritativa per tutte le informazioni di autorizzazione applicativa (profili, ruoli, gruppi e policy). La propagazione del contesto avviene tramite header HTTP per le comunicazioni interne microservizio–microservizio e tramite token JWT per le relazioni front-end–backend.

## 1.5.3 Autenticazione tramite Keycloak

Ogni tenant è associato ad un realm dedicato in Keycloak. Non esiste una convenzione fissa per il nome del realm, che coincide con l’identificativo del tenant o del cliente. Il realm contiene utenti, ruoli e gruppi del tenant. Il realm di sviluppo `zoon-dev` rappresenta un esempio reale di configurazione, con ruoli, gruppi e client dedicati.

I client front-end (come `zoon-admin-ui` e `zoon-admin-dev`) utilizzano lo scope applicativo `zoon`, che arricchisce il token JWT con informazioni quali elenco dei gruppi (`groupMembership`), ruoli di realm associati all’utente e un claim `realm` che identifica il tenant. Alcuni client includono un protocol mapper `profile-roles`, che permette di esportare nel token l’insieme dei profili applicativi associati all’utente. Il client `zoon-admin-ui` aggiunge anche un claim `tenant` con il nome del tenant corrente.

La fase di autenticazione per ClientUI e AdminConsoleUI avviene tramite OIDC: una volta completato il login, l’utente riceve un token JWT che verrà validato dai microservizi e dagli endpoint protetti di ZoonEngine.

## 1.5.4 Gestione identità tramite AdminConsoleUI

L’AdminConsoleUI consente la gestione completa delle identità del tenant: utenti, ruoli, gruppi e profili. Ogni operazione eseguita produce aggiornamenti coerenti su Keycloak, MongoDB e JBPM.

La creazione di un utente comporta:
- la creazione del documento utente in MongoDB nella UserCollection del tenant;
- la creazione dell’account nel realm Keycloak del tenant;
- la creazione dell’utente sul motore JBPM dedicato al tenant tramite l’adapter `JbpmnAdapter`.

L’eliminazione funziona in modo simmetrico. Le modifiche ai dati utente non richiedono sincronizzazioni verso JBPM poiché il motore utilizza lo username come chiave immutabile.  
La gestione dei ruoli e dei gruppi è duale: vengono aggiornati sia Keycloak che MongoDB. Le informazioni salvate in MongoDB sono una copia arricchita e ottimizzata per l’applicazione. La gestione dei profili invece è esclusivamente applicativa e risiede soltanto nel database Mongo.

## 1.5.5 Profilazione applicativa e persistenza MongoDB

Ogni tenant dispone di un database MongoDB dedicato. La profilazione applicativa è modellata tramite strutture dati persistite nelle collection del tenant.

### ProfileCollection

Contiene i profili applicativi assegnati agli utenti. Un profilo contiene:
- userId (riferimento all’utente cui appartiene);
- roleId e roleName (riferimento al ruolo applicativo);
- email, label, nome del profilo e nome completo;
- flag di abilitazione (`enabled`) e ricerca (`searchable`);
- metadati di creazione e modifica.

### UserCollection

Ogni utente contiene:
- il riferimento `keycloakId` dell’utente nel realm Keycloak;
- firstName, lastName, username, email e flag di abilitazione;
- lista dei ruoli associati;
- lista dei profili associati;
- profilo di default.

### RoleCollection

Copia locale dei ruoli Keycloak, arricchita con informazioni applicative. Ogni ruolo contiene:
- keycloakId;
- associatedGroupId e associatedGroupName;
- applicationRoleKey;
- label, flag enabled e searchable;
- lista utenti associati (eventualmente vuota);
- audit trail di creazione e modifica.

### GroupCollection

Contiene la copia locale dei gruppi Keycloak con struttura arricchita:
- informazioni di gruppo (groupName, keycloakId, label, enabled, searchable);
- childrenRoles (embedding dei ruoli associati al gruppo);
- childrenGroups;
- flatChildrenIds;
- metadati applicativi e audit trail.

## 1.5.6 Policy applicative e autorizzazione basata sul dominio

Le autorizzazioni applicative sono definite esclusivamente nelle ZoonEntity, non nei documenti utente o nei ruoli. Ogni ZoonEntity contiene policy che definiscono:

- access control entry (ACE) che specificano il soggetto autorizzato (utente, gruppo, ruolo o profilo);
- job che definiscono i permessi granulari;
- visibilità e scrivibilità delle proprietà;
- azioni applicative consentite;
- regole di workflow basate sui nodi dell’entità.

ZoonEngine risolve dinamicamente il contesto applicativo a runtime, partendo dal profilo selezionato dall’utente e ricavando da MongoDB il ruolo e il gruppo associati. A partire da tali informazioni vengono applicate le policy della ZoonEntity e generato un ItemDTO coerente con i permessi effettivi.

## 1.5.7 Propagazione del contesto tra microservizi

Il contesto applicativo viene propagato dai microservizi tramite un set di header HTTP standardizzati:

- x-username  
- x-tenant-id  
- x-role-id  
- x-group-id  
- x-profile-id  
- x-user-id  
- x-trace-id

Questi header rappresentano il contesto applicativo selezionato dall’utente nel ClientUI e vengono propagati lungo l’intera catena microservizio–microservizio fino a ZoonEngine.

L’header `x-trace-id` è utilizzato per correlare i log di un’unica richiesta tra più servizi.

## 1.5.8 Sicurezza in ZoonEngine

Gli endpoint esposti verso AdminConsoleUI sono protetti tramite Spring Security e richiedono un token JWT valido.  
Gli endpoint esposti ai microservizi (`/ws-impl/**`), invece, non utilizzano Spring Security per garantire un dialogo B2B trasparente.

ZoonEngine applica un aspect di sicurezza che:
1. legge gli header x-username, x-user-id, x-profile-id e x-tenant-id;
2. recupera dal database del tenant l’utente corrispondente;
3. verifica che il profilo richiesto appartenga all’utente;
4. ricava ruolo e gruppo del profilo ignorando eventuali informazioni incoerenti passate via header;
5. applica le policy della ZoonEntity in base al contesto validato.

Questo assicura un controllo applicativo forte, indipendente dagli header forniti dai microservizi e basato unicamente sui dati autoritativi persistiti in MongoDB.

## 1.5.9 Modello di sicurezza front-end: AdminConsoleUI

L’AdminConsoleUI deduce il tenant dal terzo livello dell’URL e indirizza l’utente verso il realm dedicato.  
Tutte le autorizzazioni applicative si basano esclusivamente sui claim contenuti nel token JWT rilasciato da Keycloak.  
Non vengono propagati header applicativi dalla console.

## 1.5.10 Modello di sicurezza front-end: ClientUI

Il ClientUI deduce anch’esso il tenant dal terzo livello dell’URL e autentica l’utente tramite OIDC.  
Include negli header delle richieste verso zoon-client il profilo attivo (`x-profile-id`), oltre agli altri header applicativi.  
Questi header vengono propagati da zoon-client verso i microservizi e successivamente verso ZoonEngine.

## 1.5.11 JBPM multi-tenant e isolamento

JBPM non implementa multitenancy nativa.  
Per garantire la segregazione dei dati e dei processi, ogni tenant utilizza una coppia dedicata di istanze:

- Business Central  
- KIE Server  

Tali configurazioni sono memorizzate nella collection MongoDB `JbpmServerConfigDocument` per ogni tenant e utilizzate da ZoonEngine per determinare dinamicamente quale endpoint JBPM invocare.  
L’adapter sincronizza la creazione e l’eliminazione degli utenti su JBPM in base alle operazioni effettuate tramite AdminConsoleUI.

## 1.5.12 Sintesi

Il modello di sicurezza della piattaforma Zoon combina autenticazione centralizzata tramite Keycloak, gestione locale e arricchita di ruoli, gruppi e profili tramite MongoDB, propagazione del contesto tramite header HTTP, autorizzazione basata sul dominio tramite policy delle ZoonEntity, controlli applicativi tramite aspect sugli endpoint B2B e integrazione multi-tenant con istanze dedicate di JBPM. Tale architettura garantisce sicurezza, segregazione per tenant, coerenza dei dati e un controllo dinamico e accurato del contesto applicativo.

## 1.5.13 Flussi (diagrammi)

### Autenticazione AdminConsoleUI

Il seguente diagramma mostra il flusso di autenticazione dell’AdminConsoleUI verso Keycloak e la successiva chiamata protetta verso ZoonEngine.

```mermaid
sequenceDiagram
    participant AdminUI as AdminConsoleUI
    participant KC as Keycloak (Realm Tenant)
    participant ZE as ZoonEngine (endpoint protetti)

    AdminUI->>KC: Redirect login OIDC (tenant dedotto da URL)
    KC-->>AdminUI: Token JWT (id token + access token)
    AdminUI->>ZE: HTTP request protetta<br/>Authorization: Bearer JWT
    ZE->>KC: Validazione token (signature, issuer, audience)
    KC-->>ZE: Token valido
    ZE-->>AdminUI: Risposta con dati amministrativi
```

### Autenticazione ClientUI e propagazione verso i microservizi
```mermaid
sequenceDiagram
    participant ClientUI as ClientUI
    participant KC as Keycloak (Realm Tenant)
    participant ZC as zoon-client (Spring Security)

    ClientUI->>KC: Redirect login OIDC (tenant dedotto da URL)
    KC-->>ClientUI: Token JWT
    ClientUI->>ZC: HTTP request<br/>Authorization: Bearer JWT<br/>x-profile-id, x-tenant-id, ...
    ZC->>KC: Validazione JWT
    KC-->>ZC: Token valido
    ZC-->>ClientUI: Risposta applicativa
```

### Esempio di chiamata end-to-end ClientUI → microservizi → ZoonEngine
```mermaid
sequenceDiagram
    participant ClientUI as ClientUI
    participant ZC as zoon-client
    participant MS1 as Microservizio A
    participant MS2 as Microservizio B
    participant ZE as ZoonEngine (/ws-impl/**)

    ClientUI->>ZC: Richiesta HTTP<br/>JWT + x-username, x-user-id,<br/>x-tenant-id, x-profile-id, x-role-id,<br/>x-group-id, x-trace-id
    ZC->>MS1: Chiamata interna<br/>(propagazione header contesto)
    MS1->>MS2: Chiamata interna<br/>(propagazione header contesto)
    MS2->>ZE: Chiamata /ws-impl/...<br/>(propagazione header contesto)
    ZE->>ZE: Aspect sicurezza<br/>verifica user/profile su MongoDB
    ZE-->>MS2: Risposta applicativa
    MS2-->>MS1: Risposta
    MS1-->>ZC: Risposta
    ZC-->>ClientUI: Risposta finale
```