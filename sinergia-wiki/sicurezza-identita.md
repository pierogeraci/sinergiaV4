# Identità e sicurezza

[Indice](README.md) · [Modello](modello-entita.md) · [Notifiche](identita-notifiche.md)

## Autenticazione e autorizzazione

Keycloak autentica tramite OIDC/JWT nella modalità dedicata.
MongoDB conserva profili e associazioni applicative. Policy/ACE del
dominio stabiliscono capacità sull'Item. Le tre responsabilità
non sono intercambiabili: possedere un token non rende editabile
qualsiasi campo e conoscere un profilo non prova che appartenga all'utente.

`AUTH_MODE=local` seleziona componenti locali condizionali con JWT
firmati RSA e login User Manager, senza avvio obbligatorio Keycloak.
`AUTH_MODE=keycloak` usa i componenti per Keycloak.
La configurazione locale non autorizza automaticamente profili di test,
header fissi o produttori interni senza chiave.
Issuer, algoritmo, scadenza e chiavi devono essere verificati dalle
catene effettive; non dichiarare validazione audience dove non configurata.

Realm e tenant possono corrispondere per convenzione, ma non sono
dedotti obbligatoriamente dal terzo livello del dominio.
Configurare realm esplicito; non rinominare `master`.
Client OIDC applicativo e client amministrativo hanno funzioni e
permessi diversi. Claim possibili: `tenant`, `realm`,
`groupMembership`, realm roles e `profile-roles`, secondo protocol mapper.
Lo scope applicativo canonico è `sinergia`; verificare i mapper reali.

## Dati identità MongoDB

| Collection | Campi e struttura |
| --- | --- |
| ProfileCollection | `userId`, `roleId`, `roleName`, email, label, nome profilo/nome completo, enabled/searchable e audit |
| UserCollection | ObjectId, keycloakId, username, firstName, lastName, email, enabled, ruoli, `profileList` embedded e profilo default |
| RoleCollection | keycloakId, associatedGroupId/Name, applicationRoleKey, label, enabled/searchable, utenti e audit |
| GroupCollection | groupName, keycloakId, label, enabled/searchable, childrenRoles, childrenGroups, flatChildrenIds e audit |
| SinergiaApplicationRoleModel | Definizione ruolo applicativo e Job collegati |
| SinergiaApplicationRoleHierarchy | Relazioni fra versioni/ruoli applicativi |

I servizi di gestione identità gestiscono CRUD e collegamenti tramite
i port dedicati a utente, gruppo, ruolo e profilo.
Creazione ruolo applicativo/gruppo/ruolo/profilo/utente ha dipendenze:
un profilo deve riferire un utente e un ruolo corrente; liste embedded
non sostituiscono la verifica del record corrente quando richiesta.
Non seminare ID casuali e sperare che il browser li riconosca.

L'Admin gestisce utenti, gruppi e ruoli tramite gli adapter; profili
sono applicativi. Creazione utente può coinvolgere MongoDB, Keycloak
e Business Central; eliminazione richiede rimozione/sincronizzazione.
Lo username usato da KIE ha ruolo operativo distinto dall'ObjectId.
La coerenza fra i tre sistemi è un obiettivo da collaudare: non
esiste una transazione distribuita garantita dalla UI.

## Adapter Keycloak

### Schemi e associazioni applicative

`GroupSinergiaDocument` conserva parentId/gruppo padre secondo modello,
childrenGroups e childrenRoles embedded, oltre a flatChildrenIds.
`RoleSinergiaDocument` conserva `name`, `label`, keycloakId,
enabled/searchable, associatedGroupId/Name, applicationRoleKey/Name,
lista `users` embedded. Non chiamarla necessariamente `userIds`.
`UserSinergiaDocument` conserva roleList di riferimenti e profileList
embedded; `ProfileDocument` è anche standalone, con userFullName.
Audit e tenant ereditati sono parte dello schema.

`SinergiaApplicationRoleDocument` contiene `parentId`, `roleName`,
`description`, `sinergiaJobs`, `version`, `latestVersion` e audit.
Il documento della gerarchia contiene `applicationRoleId` e
`childrenIds`. RoleCollection riferisce il ruolo applicativo tramite
applicationRoleKey; Job2ApplicationRole tiene il riuso dei Job.
I nomi dei documenti sono classi, quelli delle collection sono
contratti gestiti dai servizi: non aggiungere un suffisso al nome
di collection dal solo `@Document`.

```mermaid
erDiagram
 USER ||--o{ PROFILE : possiede
 ROLE ||--o{ PROFILE : abilita
 GROUP ||--o{ ROLE : associa
 APPLICATION_ROLE ||--o{ ROLE : definisce
 APPLICATION_ROLE ||--o{ JOB : aggrega
 GROUP ||--o{ GROUP : contiene
```

`IdentityManagementAdapter` implementa `IdentiyManagementOutputPort`
(grafia dell'interfaccia corrente); `KeycloakClientFactory` costruisce
il client amministrativo. Le operazioni aprono/chiudono il client
con try-with-resources. Configurazione: server URL, realm,
client ID e credenziali amministrative esterne al sorgente.

Mapper bidirezionali:
`UserDomain2KeycloakUserRepresentationMapper`,
`GroupDomain2KeycloakGroupRepresentationMapper`,
`RoleDomain2KeycloakRoleRepresentationMapper`.
Il claim configurato `keycloak.profile-roles-claim` va rispettato;
non hardcodare nomi diversi in un nuovo adapter.

### Operazioni utenti

- `getUserById`: legge representation, mappa; 404 → Optional.empty.
- `getAllUsers`: lista del realm, valutare limiti/paging Keycloak.
- `createUser`: dominio→representation, eventuali credenziali,
  POST, 201→ID da Location, keycloakId, tenant e nuovo ID Mongo;
  409→utente già esistente, 400→argomenti invalidi, altri status→errore.
- `updateUser`: aggiorna dati e traduce errori HTTP.
- `createUserWithTempPassword`, `resetUserPasswordTemporary`: credential
  PASSWORD con `temporary=true`; password da canale sicuro.
- `logoutUserSessions`: termina sessioni; non cancella il profilo.
- `deleteUser`: rimozione account, false su 404.

Reset password intercetta WebApplicationException e dettagli HTTP/body
per diagnosi; non pubblicare body sensibili né password nei log.

### Operazioni gruppi

- Lettura per ID/nome, lista completa e radici; ricerca nome attraversa gruppi.
- Gerarchia completa tramite BFS/queue, non soltanto primo livello.
- Creazione root con `groups().add`, figlio con `subGroup`.
  201→Location e keycloakId; percorso di retry 404 legato alla
  rappresentazione ricevuta va osservato, non ripetuto indefinitamente.
- Update/delete; `getGroupsByUser`, `addUserToGroup`, `removeUserFromGroup`.
- Distinguere ID Mongo e ID Keycloak del padre.

### Operazioni ruoli

Lettura per nome/lista, create/update/delete. Assegnazione al gruppo:
leggere role representation e chiamare `roles().realmLevel().add`;
rimozione simmetrica. Realm role, application role e profilo non
sono lo stesso oggetto.

Errori REST sono tradotti con `HttpExceptionTranslator` in errori
risorsa/business/tecnici. Factory fallita è TechnicalException.
Usare correlazione delle operazioni, mai dump di password/token.

## Contesto della richiesta

Header applicativi presenti nelle integrazioni:
`x-username`, `x-tenant-id`, `x-role-id`, `x-group-id`,
`x-profile-id`, `x-user-id`, `x-trace-id`.
Propagare contesto e tracing lungo la catena, ma **non considerarli
una prova di identità**. Il backend deve verificare token e record
dello specifico percorso.

Gli endpoint Admin protetti usano Spring Security. `/ws-impl/**`
ha una catena d'integrazione/aspect distinta: l'aspect ricostruisce
utente e profilo, verifica l'appartenenza e deriva ruolo/gruppo
dai dati persistiti anziché fidarsi delle coppie header incoerenti.
Questa verifica **non rende un canale B2B automaticamente autenticato**
contro una richiesta esterna che conosce ID validi. Isolare la rete,
configurare l'autenticazione interna e controllare la catena reale.

Per notifiche, storico, cataloghi e preferenze i resolver recenti
verificano JWT e identità engine corrente. Il tenant proviene dal JWT;
un header in conflitto è rifiutato. Endpoint
`/internal/notification-identity` resta nella catena Bearer,
mai sotto `/public/**`, che ignora JWT.
Credenziali di servizio possono produrre notifiche validate, non
leggere una casella o modificare preferenze come utente.

## Policy, principal e ACE

| Principal | Contesto |
| --- | --- |
| EVERYONE | Tutti i soggetti ammessi da quel contesto; principal può essere null |
| GENERIC_PRINCIPAL | Principal applicativi selezionabili |
| APPLICATION_ROLE | Definizione ruolo applicativo e associazioni |
| GROUP | Gruppo e associazioni |
| ROLE | Ruolo o profilo secondo sorgente |

Sorgenti: LIST, ROLE, PROFILE, RULE, COMPONENT.
Il catalogo risolve RULE verso regole PRINCIPAL e COMPONENT verso
componenti dell'entità. Il matching operativo delle combinazioni
va verificato: vedere [regole Principal](manuale-regole.md#principal).
Una voce selezionabile non prova che restituisca un'autorizzazione.

Ordine: policy del nodo persistito → ACE applicabili → Job →
permessi/azioni risolti dalla definizione corrente → DTO.
Il riferimento alla policy salvato sull'item viene ricondotto alla policy
corrente per id, chiave stabile, nome o storico dell'entità, con lo stesso
risolutore per visibilità, conteggi, azioni e SDK delle regole: vedere
[identità delle policy](modello-entita.md#identità-delle-policy).
Riferimento non risolvibile o ambiguo = item negato e nessuna azione.
Nessun Job applicabile = nessuna capacità implicita.
In particolare null principal EVERYONE deve essere gestito senza NPE,
non convertito in una risorsa inesistente.

## Isolamento KIE

Configurazioni KIE e Business Central sono per tenant.
Topologia con una coppia di istanze dedicata per tenant è un modello
infrastrutturale proposto per segregazione, non prova che ciascun
ambiente abbia già istanze separate. KIE non deve usare il tenant
tecnico come fallback. `KieServerConfig` e `BusinessCentralServerConfig`
stanno nel database tecnico ma descrivono il tenant reale.

## Diagnostica

401: firma/scadenza/issuer o login fallito; 403: profilo non proprio,
disabilitato o chiave interna assente/errata; 409: conflitto di
dominio; 500: resolver remoto/configurazione/errore tecnico.
Il 401 di login può avere corpo vuoto o stack: normalizzare
codice/messaggio e non far intervenire l'interceptor come logout.
Verificare mapper claim, identità corrente e default del medesimo
utente prima di cambiare policy. Non usare EVERYONE come riparazione.