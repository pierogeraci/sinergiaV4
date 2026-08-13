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
