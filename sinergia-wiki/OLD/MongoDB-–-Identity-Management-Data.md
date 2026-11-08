---
title: MongoDB – Identity Management Data
---
# Modello Dati – Identity e Autorizzazione (Utenti, Gruppi, Ruoli, Profili, Application Role)

## Contesto architetturale
Il modello dati di identity e profilazione è persistito su MongoDB, in database separati per tenant. Ogni database contiene un set di collection dedicate alla rappresentazione delle informazioni di utenti, gruppi e ruoli derivate dai flussi di provisioning gestiti dall’AdminConsole, oltre ai concetti applicativi interni a ZoonEngine (profili, application role, gerarchie di ruolo).  

Dal punto di vista operativo, le modifiche vengono applicate in prima istanza a MongoDB: l’AdminConsole aggiorna i documenti nelle collection di tenant e gli adapter si occupano di propagare tali cambiamenti verso Keycloak (per utenti, ruoli, gruppi) e, per i soli utenti, verso JBPM. Gli eventi applicativi  gestiscono invece la propagazione delle informazioni verso i microservizi. Le collection descritte in questa sezione non sono il punto di verità per le credenziali (che rimangono in Keycloak), ma costituiscono la base autoritativa per identità, ruoli applicativi, profili e relazioni utilizzate dal dominio di ZoonEngine.

## Responsabilità
Il modello dati di identity e autorizzazione ha le seguenti responsabilità:

- rappresentare in MongoDB utenti, gruppi e ruoli, includendo le informazioni necessarie alla risoluzione delle appartenenze e delle associazioni applicative;
- modellare i profili applicativi, ciascuno associato ad un ruolo e ad un utente, come entità persistite e embedded all’interno del documento utente;
- rappresentare i ruoli applicativi (application role) interni a ZoonEngine, indipendenti dai ruoli tecnici di Keycloak, e collegarli ai ruoli tramite il campo `applicationRoleKey`;
- supportare gerarchie di application role tramite una collection dedicata che collega un ruolo applicativo ai suoi figli;
- esporre, tramite denormalizzazioni mirate, viste aggregate (ad esempio ruoli con lista utenti, gruppi con lista ruoli) utili ai casi d’uso dell’AdminConsole e dei servizi di configurazione.

## Dettagli implementativi

### GroupCollection – GroupZoonDocument
La collection GroupCollection contiene i documenti `GroupZoonDocument`, che rappresentano i gruppi applicativi del tenant. Ogni documento include:

- l’identificativo Mongo `_id`;
- `keycloakId`, che punta all’id del gruppo nel realm Keycloak corrispondente;
- `groupName` e `label`, rispettivamente nome tecnico e descrizione del gruppo;
- flag `enabled` e `searchable`;
- `tenantId` e campi di audit (`creationUser`, `creationDate`, `modificationUser`, `modificationDate`).

La struttura supporta la gerarchia dei gruppi tramite:

- `childrenGroups`: lista embedded di sotto-gruppi;
- `parentId`: riferimento al gruppo padre;
- `flatChildrenIds`: lista piatta di ObjectId dei gruppi discendenti, utile per ricerche sull’albero;
- `childrenRoles`: lista embedded dei ruoli associati direttamente al gruppo, che contiene, per ogni ruolo figlio, i campi principali del corrispondente `RoleZoonDocument` (id Mongo, `keycloakId`, `name`, `label`, `applicationRoleKey`, flag di stato e audit).

In questo modo GroupCollection consente sia la navigazione gerarchica (parent → children) sia l’accesso rapido alle relazioni group–role tramite denormalizzazione.

### RoleCollection – RoleZoonDocument
La collection RoleCollection contiene i documenti `RoleZoonDocument`, che rappresentano i ruoli applicativi di tenant. Ogni documento include:

- `_id` Mongo;
- `keycloakId`, identificativo del ruolo nel realm Keycloak;
- `name` e `label`;
- flag `enabled` e `searchable`;
- `associatedGroupId` e `associatedGroupName`, che legano il ruolo al gruppo di appartenenza (documento di GroupCollection);
- `applicationRoleKey`, che contiene l’ObjectId del documento `ZoonApplicationRoleDocument` associato nella collection ZoonApplicationRoleCollection;
- `users`, lista opzionale di utenti referenziati in modo denormalizzato;
- campi di audit di creazione e modifica.

Il campo `applicationRoleKey` è il punto di collegamento tra il ruolo tecnico (che può essere sincronizzato con Keycloak) e il ruolo applicativo di ZoonEngine, utilizzato dal dominio per associare job, permessi e policy. In questo modo un ruolo di realm può essere mappato uno-a-uno su un application role, mantenendo separata la gestione delle responsabilità applicative.

### UserCollection – UserZoonDocument
La collection UserCollection contiene i documenti `UserZoonDocument`, che rappresentano gli utenti noti al tenant. Ogni documento include:

- `_id` Mongo;
- `keycloakId`, `username`, `firstName`, `lastName`, `email`;
- flag `enabled` e `searchable`;
- `tenantId` e campi di audit;
- `roleList`: lista di ObjectId di `RoleZoonDocument` associati all’utente;
- `profileList`: lista embedded di profili (strutture equivalenti a `ProfileDocument`) associati all’utente;
- `defaultProfile`: profilo predefinito con cui l’utente opera di default.

La presenza di `roleList` consente di risalire rapidamente ai ruoli collegati all’utente, mentre `profileList` e `defaultProfile` supportano il modello di profilazione applicativa basato su profili multipli per utente.

### ProfileCollection – ProfileDocument
I profili applicativi sono memorizzati in una collection dedicata (ProfileCollection) e possono essere referenziati sia come documenti standalone, sia come strutture embedded nei documenti utente. Un profilo contiene:

- `_id` Mongo;
- `userId` e `userFullName`, che lo legano all’utente proprietario (documento UserCollection);
- `name`, `label` ed `email`;
- `roleId` e `roleName`, che collegano il profilo al ruolo associato (documento RoleCollection);
- flag `enabled` e `searchable`;
- `tenantId` e campi di audit.

Il profilo rappresenta l’unità di lavoro applicativa con cui l’utente interagisce con ZoonEngine. L’header `x-profile-id` inviato dal ClientUI permette al motore di determinare quale profilo utilizzare e, tramite `roleId`, di risalire al ruolo, al gruppo associato e all’application role collegato.

### ZoonApplicationRoleCollection – ZoonApplicationRoleDocument
La collection ZoonApplicationRoleCollection contiene i documenti `ZoonApplicationRoleDocument`, che rappresentano i ruoli applicativi interni a ZoonEngine. Ogni documento include:

- `_id` Mongo;
- `roleName` e `description`;
- `zoonJobs`: lista di job applicativi associati al ruolo (struttura predisposta per collegare responsabilità di dominio, eventualmente valorizzata dalle configurazioni);
- `version` e `latestVersion` per la gestione delle versioni;
- campi di audit (`creationUser`, `creationDate`, `modificationUser`, `modificationDate`).

I documenti di questa collection vengono referenziati dai `RoleZoonDocument` tramite il campo `applicationRoleKey`. Questo legame consente al dominio di distinguere tra il ruolo tecnico (sincronizzato con Keycloak) e il ruolo applicativo di ZoonEngine, usando quest’ultimo come base per job, permessi e policy.

### ZoonApplicationRoleHierarchyCollection – ZoonApplicationRoleHierarchyListDocument
La collection ZoonApplicationRoleHierarchyCollection contiene i documenti `ZoonApplicationRoleHierarchyListDocument`, che modellano le relazioni gerarchiche tra application role. Ogni documento contiene:

- `_id` Mongo;
- `applicationRoleId`: ObjectId del ruolo applicativo padre;
- `childrenIds`: lista di ObjectId dei ruoli applicativi figli;
- `_class` che identifica il tipo di documento.

Questa modellazione permette di rappresentare gerarchie di ruolo applicativo (ad esempio ruoli “padre” che comprendono responsabilità o permessi di ruoli “figli”) senza aumentare la complessità del singolo `ZoonApplicationRoleDocument`.

## Diagrammi


```mermaid
erDiagram
    USER {
        ObjectId _id
        string keycloakId
        string firstName
        string lastName
        string username
        string email
        boolean enabled
        boolean searchable
        ObjectId[] roleList
        Profile[] profileList
        Profile defaultProfile
        string creationUser
        date creationDate
        string modificationUser
        date modificationDate
        string _class
    }

    PROFILE {
        ObjectId _id
        ObjectId userId
        string name
        string userFullName
        ObjectId roleId
        string roleName
        string email
        string label
        boolean enabled
        boolean searchable
        string creationUser
        date creationDate
        string tenantId
        string _class
    }

    ROLE {
        ObjectId _id
        string keycloakId
        string name
        string label
        boolean enabled
        boolean searchable
        string associatedGroupId
        string associatedGroupName
        string applicationRoleKey
        string[] users
        string creationUser
        date creationDate
        date modificationDate
        string modificationUser
        string _class
    }

    GROUP {
        ObjectId _id
        string keycloakId
        string groupName
        boolean enabled
        boolean searchable
        string label
        Group[] childrenGroups
        Role[] childrenRoles
        string[] flatChildrenIds
        string creationUser
        date creationDate
        string tenantId
        string _class
        date modificationDate
        string modificationUser
    }

    APPLICATION_ROLE {
        ObjectId _id
        string roleName
        string description
        array zoonJobs
        int version
        boolean latestVersion
        string creationUser
        date creationDate
        string modificationUser
        date modificationDate
        string _class
    }

    APPLICATION_ROLE_HIERARCHY {
        ObjectId _id
        ObjectId applicationRoleId
        ObjectId[] childrenIds
        string _class
    }

    USER ||--o{ ROLE : "roleList"
    USER ||--o{ PROFILE : "profileList"
    USER ||--o| PROFILE : "defaultProfile"

    PROFILE }o--|| ROLE : "roleId"
    ROLE }o--|| GROUP : "associatedGroupId"
    GROUP ||--o{ GROUP : "childrenGroups"

    ROLE }o--|| APPLICATION_ROLE : "applicationRoleKey"
    APPLICATION_ROLE ||--o{ APPLICATION_ROLE_HIERARCHY : "applicationRoleId"
    APPLICATION_ROLE_HIERARCHY }o--o{ APPLICATION_ROLE : "childrenIds"
```


