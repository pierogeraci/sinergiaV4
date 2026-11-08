# Sinergia Backend Services

## Documentation maintenance

Keep the Sinergia documentation in both Markdown and HTML. Every
documentation update must update both formats. Edit the Markdown
sources in `sinergia-wiki`, then run
`python3 docs/wiki-riscrittura/verifica-wiki.py --package` to regenerate
the HTML, verify synchronization and update the publishable archive.
Never edit generated HTML independently. Keep `sinergia-wiki/OLD`
unchanged and excluded from published pages and archives.

A monorepo containing Java/Spring Boot microservices and an Angular admin UI originally hosted on a private GitLab instance.

## Services

| Service | Port | Context path | Description |
|---|---|---|---|
| `log-manager` | 8080 | `/log-manager` | Log management microservice |
| `communicator` | 8099 | `/communicator` | Notifications/communications microservice |
| `sinergia-admin-ui` | — | — | Angular 19 admin frontend (not configured yet) |
| `file-manager` | — | — | Placeholder only — no source code |

## Running the services

Two workflows are configured and start automatically. Each workflow builds the JAR from source before launching, so a fresh checkout always works:

- **log-manager** — `cd log-manager && mvn clean package -DskipTests -q && SERVER_PORT=8080 java -Dserver.address=127.0.0.1 -jar target/log-manager-1.6.0.jar`
- **communicator** — `cd communicator && mvn clean package -DskipTests -q && SERVER_PORT=8099 MICROSERVICE_LOG_SYSMANAGER_URL=http://localhost:8080 java -Dserver.address=127.0.0.1 -jar target/communicator-1.7.0.jar`

Both services bind to `127.0.0.1` (localhost only) — they are not externally reachable while Keycloak auth is disabled. To restart a workflow after a code change, use the Replit workflow panel; the build step runs automatically.

## Swagger UI

- log-manager: `http://localhost:8080/log-manager/swagger-ui/index.html`
- communicator: `http://localhost:8099/communicator/swagger-ui/index.html`

## Environment variables

Both services read database connection from Replit's runtime-managed PostgreSQL variables (`PGHOST`, `PGPORT`, `PGUSER`, `PGPASSWORD`, `PGDATABASE`) — no manual configuration needed.

| Variable | Notes |
|---|---|
| `CORS_URL` | Allowed CORS origin — set to `http://localhost:4200` for local Angular dev |

## Database

Replit's built-in PostgreSQL is used. Both services run Liquibase on startup and create their schemas automatically:
- `communicator` schema — managed by communicator service
- `log_manager` schema — managed by log-manager service

## Authentication

Dual-mode: **Keycloak** (default in codice, `matchIfMissing=true`) e **local** (JWT locale, senza Keycloak). Si commuta con la env `AUTH_MODE` (`local` | `keycloak`) sui servizi (engine, client, core, entity, user-manager, configurator — i workflow usano `${AUTH_MODE:-local}`) e con `AUTH_MODE` in `sinergia-admin-ui/src/assets/environment/environment.json` per la Admin UI (che in modalità keycloak usa `REALM_KEYCLOAK` — ha precedenza sulla derivazione del realm dall'hostname — e `CLIENT_KEYCLOAK: sinergia-app`).

- Keycloak dev: 26.0.7 su :8000 (avviato da infrastructure-start.sh, admin/admin). Il client pubblico `sinergia-app` con i protocol mapper richiesti (realm, preferred_username, groups, profile-roles, roles) è creato/ripristinato in modo idempotente da `sinergia-infra/infrastructure/keycloak-setup.sh`. NB: non usare `admin-cli` — KC26 emette token lightweight senza claim custom.
- Creazione utenti in modalità **local**: dall'Admin UI (Gestione utenti); l'engine propaga la password a sinergia-user-manager (`PUT /api/internal/local-auth/password`, upsert in `ana_utn_tab`). L'utente può poi loggarsi sulla Client UI.
- Creazione utenti in modalità **keycloak**: gli utenti devono esistere in Keycloak (realm `master`), con attributi/gruppi coerenti con i mapper del client `sinergia-app`.
- Seed iniziale: `sinergia-infra/local/seed-admin-user.sql` (admin / Test1234!).

Keycloak/OAuth2 is **disabled** in log-manager for development on Replit (all endpoints are open). Re-enable it by restoring the full `SecurityConfig.java` and providing a Keycloak server URL.

The communicator service has no authentication layer.

## Stack

- Java 19 (services target Java 11 source level)
- Spring Boot 2.6.6
- Maven 3.8.6
- PostgreSQL (via Liquibase migrations)
- Quartz scheduler
- Angular 19 + Angular Material (admin UI — not yet running)

## User preferences

- Rispondere sempre in italiano
- Keep existing project structure (monorepo layout with one directory per service)
- Do not migrate to a different build system
