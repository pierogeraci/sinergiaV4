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

- `zoon-core` chiama: configurator (8087), entity (8084), user-manager (8082⚠️ non esiste), communicator (8099), log-manager (8080)
- `zoon-client` chiama: core (8088), log-manager (8080)
- `zoon-api` chiama: core (8088), log-manager (8080)
- `zoon-entity` chiama: log-manager (8080)
- `zoon-configurator` chiama: log-manager (8080)

## Problemi noti / non risolti

- **`zoon-user-manager`**: citato in wiki e chiamato da `zoon-core` su porta 8082, ma il sorgente **non esiste** nel repo. Le chiamate falliscono a runtime (connection refused).
- **`zoon-engine`**: richiede Java 24 e MongoDB — entrambi non disponibili di default in Replit. Da affrontare separatamente.
- **SecurityConfig**: Keycloak disabilitato su tutti i servizi che lo richiedevano (dev locale). `anyRequest().permitAll()` + CSRF disabled.
- **Tutti i servizi legati a 127.0.0.1** per non esporre le API senza autenticazione.

**Why:** Le porte dei servizi legacy non rientrano nei "Supported Ports" di Replit (lista: 3000-3003, 4200, 5000, 5173, 6000, 6800, 8000, 8008, 8080, 8099, 9000). Usare `outputType: "console"` senza `waitForPort` per le porte non supportate.
