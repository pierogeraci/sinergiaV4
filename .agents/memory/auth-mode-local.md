---
name: auth-mode-local
description: Implementazione completa di AUTH_MODE=local — JWT locale senza Keycloak, flusso login, guard Angular.
---

## Decisione
`auth.mode=local` bypassa completamente Keycloak. Le chiavi RSA sono in `/home/runner/workspace/zoon-infra/config/local-jwt/` — usare `private_pkcs8.pem` (PKCS8) per firma, `public.pem` per verifica.

## Come funziona
1. Admin-UI → `POST /public/local-auth/login` su `zoon-engine:8085`
2. Engine → `POST /api/internal/local-auth/verify` su `zoon-user-manager:8082`
3. User-manager → BCrypt su `pwd_hash` in `ana_utn_tab`
4. Engine firma JWT RS256 → restituisce token
5. `LocalJwtDecoder` (engine) verifica i JWT in ingresso con la chiave pubblica locale

## @ConditionalOnProperty pattern usato
- Bean Keycloak: `@ConditionalOnProperty(name="auth.mode", havingValue="keycloak", matchIfMissing=true)`
- Bean Local: `@ConditionalOnProperty(name="auth.mode", havingValue="local")`

## Raw-type cast (SB2 con MongoDbOutputPort non-generico)
Lambda `.map(existingRaw -> { RoleModel existing = (RoleModel) existingRaw; ... })` — errore "cannot find symbol" se si usa il parametro lambda direttamente come tipo concreto.

## Versioni Spring Boot (critico)
- `zoon-engine`: SB **3.4.4** → `jakarta.*`
- `zoon-client`, `zoon-user-manager`: SB **2.6.6** → `javax.*`

## Map<?,?> getOrDefault
Non usare `map.getOrDefault("key", "")` su `Map<?,?>` — usare `map.containsKey("key") ? (String) map.get("key") : ""`.

## TokenResponse.expiresIn è Long
`setExpiresIn(expirySeconds)` dove `expirySeconds` è `long` (non int/cast).

## Admin-UI Angular
- `KeycloakService` è facade auth-mode-aware (non creare servizi paralleli)
- Guard usa `keycloak.isLoggedIn()` in local mode, `sessionStorage.hasLoggedIn` in keycloak mode
- `main.ts` redige a `/auth` se local + no token; altrimenti chiama `keycloakService.init()`
- Rotta `/auth` lazy-load `AuthModule`

**Why:** Keycloak non deve avviarsi in local mode — il workflow `infrastructure` e i bean Spring devono sapere quando saltarlo.

**How to apply:** Passare `AUTH_MODE=local` come env var a `infrastructure`, `zoon-engine`, `zoon-client`, `zoon-user-manager`. In `keycloak` mode (o senza env var) tutto si comporta come prima.

## Lezioni post-verifica (ago 2026)
- **CSRF**: in Spring Security 6 un POST anonimo senza token CSRF finisce nell'entry point Bearer → 401 vuoto anche su path permitAll. Disabilitare csrf nella SecurityFilterChain dell'engine.
- **spring-boot-starter-security transitivo da zoon-utils**: i servizi senza SecurityConfig propria (configurator, entity, core, user-manager) vengono bloccati dalla basic auth di default → serve SecurityConfig con csrf.disable + anyRequest().permitAll in ognuno.
- **Context path nelle URL inter-servizio**: MICROSERVICE_*_URL è solo host:porta; i path devono includere il context (es. /zoon-user-manager/api/...). L'engine chiama il verify con /zoon-user-manager prefissato in codice.
- **DTO set password user-manager**: PUT /api/internal/local-auth/password con {"jcrUuid","newPassword"} (non username/password).
- Utente e2e di test: vedi DB (nessuna credenziale in memoria).
- **Adapter IDM locale non deve persistere domain model**: `MongoDbAdapter.update/save` accetta solo `BaseZoonDocument` — passargli un domain model (UserModel/GroupModel/RoleModel) lancia ClassCastException, e salvare il model crea doc spuri `_id:"null"` che rompono le GET. L'adapter locale deve solo assegnare keycloakId/mergiare campi e restituire il model; la persistenza dei *ZoonDocument* è dei Service. Per aggiornare un singolo campo usare `replaceFieldValue` (update parziale per _id).
- **JbpmnAdapter in local mode**: Business Central (porta 8081) non esiste in locale — createUser/deleteUser verso BC vanno saltati con guard su `auth.mode=local`, altrimenti POST /api/users fallisce sempre.
- **Mapper domain→document in create**: l'id del model è null in creazione; `new ObjectId(null)` esplode ("hexString can not be null") — generare un ObjectId nuovo se assente.

## Ruoli admin
- I controlli di autorizzazione admin usano il claim `profile-roles`, non `roles`; i due claim sono distinti e confonderli produce negazioni silenziose (400).
- I `profile-roles` del JWT locale derivano dai profili reali dell'utente in Mongo (roleName dei profili abilitati in UserCollection/ProfileCollection); `local-auth.admin-users` resta solo come fallback di bootstrap quando l'utente non ha profili applicativi.
- Al login locale l'engine risolve l'utente per keycloakId (= userId del verify) via UserManagementInterface (fail-closed: errore operativo → lista vuota, mai fallback); il fallback bootstrap si applica solo se l'utente è assente dall'IDM locale.
- zoon-client non ha accesso a Mongo: recupera i profile-roles dall'endpoint pubblico `/public/local-auth/profile-roles` di zoon-engine (property `local.engine.url`), con fallback sulla lista statica.
- I profili/ruoli applicativi vivono SOLO in Mongo; le tabelle SQL di zoon-user-manager (ana_pfl_utn_tab, ana_rol_*_tab) sono solo indici di jcr_uuid senza nomi né FK utente→profilo.
- **Utenti admin UI non fanno login locale**: la creazione utente (engine, Mongo UserCollection) NON propaga la riga in Postgres ana_utn_tab del user-manager; il verify locale cerca lì per username. Solo gli utenti seedati in Postgres possono autenticarsi.
**Why:** un check per username o un claim mancante rende gli endpoint admin inutilizzabili o, peggio, scavalcabili; una lista statica non riflette gli utenti creati dall'admin UI.

## Lezioni Client UI dashboard (ago 2026)
- **Filtri creati con `new` in FilterRegistrationBean non ricevono `@Value`**: iniettare il bean del filtro, non istanziarlo a mano.
- **In local il "framework JCR" = zoon-engine :8085 `/ws-impl`**: config in `cfz_sis_fwk_tab` (configurator) + stub `getJcrURLFromFrameworkConfig` in zoon-utils; l'engine richiede header di contesto (tenant/group/role/profile) → `LocalContextHeadersFilter` con default dal seed Mongo `master`.
- **SearchCriteria dell'engine vuole una lista filtri mutabile e senza placeholder**: `List.of(new SearchFilter())` esplode (ItemService aggiunge filtri MY/OTHER_ITEMS) e un SearchFilter vuoto ha fieldName null → NPE. Usare `new ArrayList<>()`.
- **Angular Material 15+**: `mat-tab-nav-bar` richiede `[tabPanel]` + `<mat-tab-nav-panel #tabPanel>` (avvolgere il router-outlet), altrimenti NG0nnn a runtime.
- **Debito sicurezza noto (review architect)**: in local mode i servizi permit-all si fidano di header identità forniti dal chiamante (x-user-id, group/role/profile) e `/api/internal/local-auth/*` è raggiungibile pubblicamente → impersonation possibile. Coperto/da affrontare col task su hardening login locale.

## Pacchetto installazione locale (verificato su DB pulito, ago 2026)
- I dump SQL manuali (zoon-user-manager.sql, copie in local-windows/sql) NON si aggiornano da soli: ogni nuova migrazione Flyway (es. pwd_hash) va replicata a mano in entrambi i dump, altrimenti il seed fallisce su DB pulito.
- Gli script psql che creano il DB devono passare `-d postgres` esplicito: su macchine con PGDATABASE in ambiente psql prova a connettersi al DB non ancora esistente.
- Attenzione all'ambiente Replit: PGUSER/PGDATABASE globali possono far girare db-init come postgres invece che zoon → oggetti con owner sbagliato; testare sempre con PGUSER=zoon esplicito.

## Creazione utenti locali (fix ago 2026)
- L'engine (LocalIdentityManagementAdapter) propaga ora la password a zoon-user-manager
  `PUT /api/internal/local-auth/password` (upsert in ana_utn_tab, org = MIN(ide_ppo)).
  L'endpoint accetta solo chiamate loopback e fallisce fail-fast (400) su dati mancanti.
- Convenzione: `ana_utn_tab.jcr_uuid` = keycloakId (UUID random) del documento Mongo.
- Il seed SQL bootstrap e la creazione dell'amministratore dall'engine possono produrre due account con lo stesso username ma identità diverse.
  **Why:** in una nuova installazione il login accettava le credenziali del bootstrap, poi il Client falliva nel caricamento del profilo perché quell'identità non esisteva in Mongo.
  **How to apply:** verificare unicità e corrispondenza dell'identità fra archivi prima di dichiarare il login collaudato; non basta HTTP 200 sul login. Concordare la disattivazione dell'eventuale account bootstrap duplicato, preservando l'account applicativo.
- Attenzione: il workflow zoon-engine NON ricompila (lancia il jar direttamente);
  dopo modifiche al codice engine serve `JAVA_HOME=jdk24 mvn clean package` manuale.

## Funzioni self-service in local mode (ago 2026)
- Cambio password + regex info: gestiti LOCALMENTE in zoon-user-manager `AuthServiceImpl` (branch `isLocalAuth()` → LocalAuthService/BCrypt), NON via B2B verso il motore.
- Lista profili + profilo corrente: implementati nel motore `wsimpl/AuthUserController` (`GET /ws-impl/auth/users/profiles`, `PUT /ws-impl/auth/profiles`) leggendo Mongo User/ProfileCollection.
- **Identità nei B2B**: zoon-client `RestTemplateB2B` imposta SEMPRE `x-username` dal claim del JWT verificato (sovrascrive header del browser). Non fidarsi mai dello username nel payload: la UI invia `username = emailAddress` (sbagliato per il lookup) e sarebbe forgiabile.
- UserChangePasswordDTO (zoon-utils stub): la UI invia chiavi `passwordOld`/`passwordNew` → servono alias SETTER oltre ai getter, altrimenti Jackson lascia i campi null.
- Attenzione: engine `/ws-impl/**` è permitAll → header forgiabili da rete (task #35).
