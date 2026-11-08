# 1. Keycloak – IDM Integration

## 2. Scopo
Descrivere in modo tecnico e fedele al codice sorgente le modalità con cui ZoonEngine integra Keycloak per la gestione centralizzata dell’identità: utenti, gruppi e ruoli. La sezione documenta gli adapter, i flussi operativi e le responsabilità delineate nel package `infrastructure.idm`.

## 3. Contesto architetturale
L’integrazione IDM rientra nell’Infrastructure Layer, come adapter tecnologico verso Keycloak.  
Il dominio rimane isolato grazie all’uso di output port applicativi (`IdentiyManagementOutputPort`) e mapper dedicati che convertono modelli di dominio in rappresentazioni Keycloak (`UserRepresentation`, `GroupRepresentation`, `RoleRepresentation`) e viceversa.

Le operazioni avvengono tramite admin client Keycloak, generato dinamicamente dalla factory `KeycloakClientFactory` sulla base della configurazione applicativa (`server-url`, `client-id`, `username`, `password`, `realm`).  
L’adapter non introduce logica di business: gestisce solo interazioni tecniche, traduzione eccezioni e mapping.

## 4. Responsabilità
L’integrazione IDM fornisce:

1. Gestione utenti:
   - creazione utente
   - creazione con password temporanea
   - recupero utenti
   - aggiornamento
   - cancellazione
   - reset password temporanea
   - logout sessioni

2. Gestione gruppi:
   - creazione gruppi (root o come sottogruppi)
   - recupero per ID o nome
   - recupero completo con navigazione gerarchica
   - aggiornamento
   - cancellazione
   - associazione e rimozione utenti dai gruppi
   - recupero gruppi radice e gruppi utente

3. Gestione ruoli:
   - creazione
   - recupero per nome o lista completa
   - aggiornamento
   - cancellazione
   - assegnazione e rimozione ruoli a gruppi
   - recupero ruoli di un gruppo

4. Traduzione errori:
   - gestione `WebApplicationException`
   - mapping verso eccezioni business (`ResourceNotFoundBusinessException`, `BusinessRuleViolationException`)
   - gestione errori tecnici (`TechnicalException`)
   - uso di `HttpExceptionTranslator` per allineare gli errori Keycloak ai codici errore di dominio

5. Logging:
   - identificazione sessione per ogni operazione
   - log dettagliati dei parametri in ingresso, dell’esito operazioni e delle risposte Keycloak

## 5. Dettagli implementativi

### 5.1 KeycloakClientFactory
- Costruisce un client Keycloak amministrativo tramite `Keycloak.getInstance(serverUrl, realm, adminUsername, adminPassword, clientId)`.
- Logga parametri principali (mascherando la password).
- Solleva `TechnicalException` in caso di errore in fase di creazione.

### 5.2 IdentityManagementAdapter
È l’implementazione concreta dell’output port `IdentiyManagementOutputPort`.  
Tutte le operazioni aprono un client Keycloak tramite try-with-resources, garantendo cleanup automatico.

#### 5.2.1 Gestione Utenti
- `getUserById()`: recupera un utente via `users().get(id).toRepresentation()`, mappa verso `UserModel`. Ritorna `Optional.empty()` se 404.
- `getAllUsers()`: restituisce la lista completa degli utenti nel realm.
- `createUser()`:
- `updateUser()`: aggiorna le proprietà utente con gestione dettagliata delle eccezioni Keycloak.
- `createUserWithTempPassword()`:
- `resetUserPasswordTemporary()`: esegue `resetPassword(cred)` gestendo errori HTTP e messaggi di corpo.
- `logoutUserSessions()`: esegue il logout completo delle sessioni utente.
- `deleteUser()`: rimuove definitivamente l’utente. Ritorna `false` se Keycloak risponde 404.

#### 5.2.2 Gestione Gruppi
- `getGroupById()`: recupera un singolo gruppo. `Optional.empty()` se 404.
- `getGroupByName()`: esegue ricerca lineare tra tutti i gruppi.
- `getAllGroups()`:
- `createGroup()`:
- `updateGroup()`:
- `deleteGroup()`: rimuove un gruppo per ID.
- `getGroupsByUser()`: ritorna gruppi associati a uno user tramite `users().get().groups()`.
- `addUserToGroup()` / `removeUserFromGroup()`: gestione membership.

#### 5.2.3 Gestione Ruoli
- `getRoleByName()`: recupera e mappa un ruolo Keycloak.
- `getAllRoles()`: ritorna tutti i ruoli definiti in realm.
- `createRole()`:
- `updateRole()`: aggiorna ruolo tramite `RoleResource.update()`.
- `deleteRole()`: elimina ruolo per nome.
- `assignRoleToGroup()` e `removeRoleFromGroup()`:

### 5.3 Mapping
Tre mapper dedicati convertono le entità di dominio verso e da le rappresentazioni Keycloak:
- `UserDomain2KeycloakUserRepresentationMapper`
- `GroupDomain2KeycloakGroupRepresentationMapper`
- `RoleDomain2KeycloakRoleRepresentationMapper`

L’adapter non contiene logica di manipolazione dei dati oltre al mapping e al set di attributi Keycloak standard (incluso il claim custom configurato `keycloak.profile-roles-claim`).

## 6. Flussi Principali

### 6.1 Creazione Utente
- Mapper converte UserModel → UserRepresentation  
- Impostazione credenziali se necessario  
- Chiamata Keycloak → analisi response → estrazione ID  
- Rimappatura verso UserModel finale

```mermaid
sequenceDiagram
    participant Caller
    participant Adapter as IdentityManagementAdapter
    participant UserMapper as UserDomain2KeycloakUserRepresentationMapper
    participant Factory as KeycloakClientFactory
    participant KC as Keycloak

    Caller->>Adapter: createUser(user, realm)
    Adapter->>Adapter: genera sessionId e log iniziali
    Adapter->>UserMapper: domainObj2OutputObject(user)
    UserMapper-->>Adapter: UserRepresentation

    Adapter->>Factory: buildClient()
    Factory-->>Adapter: Keycloak client (kc)

    Adapter->>KC: kc.realm(realm).users().create(UserRepresentation)
    KC-->>Adapter: Response (status)

    alt status == 201 (CREATED)
        Adapter->>Adapter: leggi header "Location" e estrai userId
        Adapter->>Adapter: mappa UserRepresentation -> UserModel
        Adapter->>Adapter: setTenantId(realm), setKeycloakId(userId)
        Adapter->>Adapter: genera nuovo ObjectId come id Mongo
        Adapter-->>Caller: Optional.of(UserModel)
    else status == 409 (CONFLICT)
        Adapter-->>Caller: BusinessRuleViolationException(USER_ALREADY_EXISTS_ERROR_CODE)
    else status == 400 (BAD_REQUEST)
        Adapter-->>Caller: BusinessRuleViolationException(ILLEGAL_ARGUMENT_CREATING_USER_ERROR_CODE)
    else altri status
        Adapter-->>Caller: GenericBusinessException(GENERIC_ERROR_CREATING_USER_ERROR_CODE)
    end
```


### 6.2 Creazione Gruppo
- Mapper convert GroupModel → GroupRepresentation  
- Chiamata Keycloak add/subGroup  
- Lettura header Location  
- Gestione ricorsiva in caso di 404

```mermaid
sequenceDiagram
    participant Caller
    participant Adapter as IdentityManagementAdapter
    participant GroupMapper as GroupDomain2KeycloakGroupRepresentationMapper
    participant Factory as KeycloakClientFactory
    participant KC as Keycloak
    participant HttpTx as HttpExceptionTranslator

    Caller->>Adapter: createGroup(group, realm, keycloakParentId)
    Adapter->>GroupMapper: domainObj2OutputObject(group)
    GroupMapper-->>Adapter: GroupRepresentation

    Adapter->>Factory: buildClient()
    Factory-->>Adapter: Keycloak client (kc)

    alt keycloakParentId != null
        Adapter->>KC: kc.realm(realm).groups().group(parentId).subGroup(GroupRepresentation)
    else keycloakParentId == null
        Adapter->>KC: kc.realm(realm).groups().add(GroupRepresentation)
    end

    KC-->>Adapter: Response (status)

    alt status == 201 (CREATED)
        Adapter->>Adapter: leggi header "Location"
        Adapter->>Adapter: estrai groupId da URL
        Adapter->>Adapter: group.setKeycloakId(groupId)
        Adapter-->>Caller: Optional.of(group)
    else status == 404 (NOT_FOUND)
        alt group.getId() != null
            Adapter->>Adapter: group.setId(null)
            Adapter->>Adapter: richiamo ricorsivo createGroup(group, realm, keycloakParentId)
            Adapter-->>Caller: risultato del nuovo tentativo
        else group.getId() == null
            Adapter-->>Caller: TechnicalException(UNKNOW_TECHNICAL_ERROR_CREATE_GROUP_ERROR_CODE)
        end
    else WebApplicationException
        Adapter->>HttpTx: translate(ex, "IDM-ERROR: Error during creating group")
        HttpTx-->>Adapter: eccezione tradotta
        Adapter-->>Caller: eccezione tradotta
    else altri errori
        Adapter->>Adapter: log errori tecnici
        Adapter-->>Caller: rilancio eccezione
    end
```


### 6.3 Assegnazione Ruolo a Gruppo
- Recupero rappresentazione ruolo  
- Invocazione realmLevel().add()

```mermaid
sequenceDiagram
    participant Caller
    participant Adapter as IdentityManagementAdapter
    participant Factory as KeycloakClientFactory
    participant KC as Keycloak
    participant HttpTx as HttpExceptionTranslator

    Caller->>Adapter: assignRoleToGroup(groupId, roleName, realm)
    Adapter->>Factory: buildClient()
    Factory-->>Adapter: Keycloak client (kc)

    Adapter->>KC: kc.realm(realm).roles().get(roleName).toRepresentation()
    KC-->>Adapter: RoleRepresentation

    Adapter->>KC: kc.realm(realm)\n  .groups().group(groupId)\n  .roles().realmLevel().add([role])
    KC-->>Adapter: risultato operazione

    Note over Adapter: Nessun valore restituito in caso di successo

    alt WebApplicationException
        Adapter->>HttpTx: translate(ex,\n "IDM-ERROR: Error during assigning role ...")
        HttpTx-->>Adapter: eccezione tradotta
        Adapter-->>Caller: eccezione tradotta
    else altri errori
        Adapter->>Adapter: log "Error during assigning role..."
        Adapter-->>Caller: rilancio eccezione
    end
```

### 6.4 Reset Password Temporanea
- Costruzione CredentialRepresentation  
- Invocazione resetPassword  
- Lettura ed esposizione dettagli errori Keycloak

```mermaid
sequenceDiagram
    participant Caller
    participant Adapter as IdentityManagementAdapter
    participant Factory as KeycloakClientFactory
    participant KC as Keycloak

    Caller->>Adapter: resetUserPasswordTemporary(realm, userId, tempPassword)

    Adapter->>Adapter: crea CredentialRepresentation\n type=PASSWORD, value=tempPassword,\n temporary=true

    Adapter->>Factory: buildClient()
    Factory-->>Adapter: Keycloak client (kc)

    Adapter->>KC: kc.realm(realm)\n  .users().get(userId)\n  .resetPassword(cred)
    KC-->>Adapter: esito HTTP

    alt WebApplicationException
        Adapter->>Adapter: legge status da Response
        Adapter->>Adapter: se entity presente, legge body come String
        Adapter->>Adapter: costruisce msg "Errore IDM durante reset password temporanea (HTTP ...): body"
        Adapter-->>Caller: TechnicalException(UNKNOW_TECHNICAL_ERROR_CREATE_USER_ERROR_CODE)
    else altri errori
        Adapter->>Adapter: log "Error during reset password temporanea"
        Adapter-->>Caller: rilancio eccezione
    else successo
        Adapter-->>Caller: void (reset completato)
    end
```

### 6.5 Navigazione gerarchia gruppi
- BFS completa tramite queue  
- mapping di ogni rappresentazione verso GroupModel

