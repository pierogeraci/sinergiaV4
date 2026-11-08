---
name: Zoon microservizi porte e stato
description: Mappa completa di porte, JAR, variabili d'ambiente e dipendenze inter-servizio di tutti i microservizi Zoon.
---

## Servizi in esecuzione (workflow Replit)

| Servizio | Porta | JAR | Workflow |
|---|---|---|---|
| log-manager | 8080 | log-manager-1.6.0.jar | ✅ log-manager |
| communicator | 8099 | communicator-1.7.0.jar | ✅ communicator |
| zoon-configurator | 8087 | zoon-configurator-1.9.0.jar | ✅ zoon-configurator |
| zoon-entity | 8084 | zoon-entity-1.8.1.jar | ✅ zoon-entity |
| zoon-client | 8083 | zoon-client-1.9.1.jar | ✅ zoon-client |
| zoon-core | 8088 | zoon-core-1.9.1.jar | ✅ zoon-core |
| zoon-api | 8090 | zoon-api-1.9.0.jar | ✅ zoon-api |
| zoon-user-manager | 8082 | zoon-user-manager-1.10.0-SNAPSHOT.jar | ✅ zoon-user-manager |

## Variabili d'ambiente impostate (shared)

- `CORS_URL=http://localhost:4200`
- `MICROSERVICE_LOG_MANAGER_URL=http://localhost:8080`
- `MICROSERVICE_LOG_SYSMANAGER_URL=http://localhost:8080`
- `MICROSERVICE_COMMUNICATOR_URL=http://localhost:8099`
- `MICROSERVICE_CORE_URL=http://localhost:8088`
- `MICROSERVICE_CONFIGURATOR_URL=http://localhost:8087`
- `MICROSERVICE_ENTITY_URL=http://localhost:8084`
- `MICROSERVICE_USER_MANAGER_URL=http://localhost:8082`

## Dipendenze inter-servizio

- `zoon-core` chiama: configurator (8087), entity (8084), user-manager (8082), communicator (8099), log-manager (8080)
- `zoon-client` chiama: core (8088), log-manager (8080)
- `zoon-api` chiama: core (8088), log-manager (8080)
- `zoon-entity` chiama: log-manager (8080)
- `zoon-configurator` chiama: log-manager (8080)
- `zoon-user-manager` chiama: log-manager (8080)

## Fix applicati a zoon-user-manager

- **Datasource**: variabili `POSTGRES_URI/USER/PWD` mappate su `PGHOST/PGPORT/PGDATABASE/PGUSER/PGPASSWORD`
- **Circular reference**: `@Lazy` aggiunto su `UserProfileService` in `AppServiceImpl` per spezzare il ciclo
  `UserProfileServiceImpl → UserServiceImpl → AppServiceImpl → UserProfileServiceImpl`
- **`ExpiredSessionException`**: aggiunta come nuova classe nello stub `zoon-utils`

## Fix allo stub zoon-utils per supportare zoon-user-manager

- `AuthInfoDTO`: aggiunto `jcrUUIDGroup`, `jcrUUIDRoleDefinitionAdmin`, `jcrUUIDRole`, `jcrUUIDProfile`, `jcrUUIDRoleDefinition`, e relativi `idRole`, `idRoleDefinition`, `idRoleDefinitionAdmin`, `idGroup`
- `UserChangePasswordDTO`: alias getter `getPasswordOld()` e `getPasswordNew()`
- `BadRequestException`: aggiunto costruttore `(String message)`
- `UnauthorizedException`: aggiunto costruttore `(int code, Throwable, Multilingual, Object)`
- `TechnicalException`: aggiunto costruttore `(String message)` e overload `(Object, Throwable, Object, Object)`
- `Multilingual`: aggiunto `mapFromJsonString(String json)` statico
- `ExpiredSessionException`: classe nuova
- `BaseConstantsDoc`: aggiunte costanti `FIELD_PASSWORD`, `FIELD_MAX_SIZE`, `FIELD_ROLE_JCR_UUID`

## Problemi noti / non risolti

- **`zoon-engine`**: richiede Java 24 e MongoDB — entrambi non disponibili di default in Replit. Da affrontare separatamente.
- **SecurityConfig**: Keycloak disabilitato su tutti i servizi che lo richiedevano (dev locale). `anyRequest().permitAll()` + CSRF disabled.
- **Tutti i servizi legati a 127.0.0.1** per non esporre le API senza autenticazione.

**Why:** Le porte dei servizi legacy non rientrano tutte nei "Supported Ports" di Replit. Usare `outputType: "console"` senza `waitForPort` per le porte non supportate.
