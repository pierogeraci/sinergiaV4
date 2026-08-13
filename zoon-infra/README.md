# zoon-infra

Cartella centralizzata per la gestione dell'infrastruttura Zoon su Replit.

## Struttura

```
zoon-infra/
├── config/
│   ├── env.conf                  # Variabili d'ambiente di tutti i servizi
│   └── services.conf             # Mappa porta → JAR → env per ogni servizio
├── scripts/
│   ├── start-all.sh              # Avvia tutti i servizi (senza ricompilare)
│   ├── stop-all.sh               # Ferma tutti i servizi Java
│   ├── status.sh                 # Mostra stato HTTP di tutti i servizi
│   ├── restart-service.sh        # Riavvia un singolo servizio
│   └── bootstrap.sh              # Bootstrap completo dopo reset container
├── db/
│   ├── postgres/
│   │   ├── 00_create_db_user.sql # Crea utente zoon e database heliumdb
│   │   ├── 01_log_manager.sql    # Schema + dati di default log_manager
│   │   ├── 02_communicator.sql   # Schema communicator
│   │   ├── 03_zoon_configurator.sql # Schema + dati configurator
│   │   ├── 04_zoon_entity.sql    # Schema entity
│   │   ├── 05_zoon_user_manager.sql # Schema + dati user_manager
│   │   ├── 06_zoon_client.sql    # Schema client
│   │   └── init-postgres.sh      # Esegue tutti gli SQL in ordine
│   └── mongodb/
│       ├── init-zoongine.js      # Crea collection ZoonEngine + indici
│       └── init-mongo.sh         # Wrapper: node init-zoongine.js
├── backup/
│   ├── backup-postgres.sh        # pg_dump tutti gli schemi → backup/dumps/
│   ├── restore-postgres.sh       # pg_restore da file selezionato
│   ├── backup-mongo.sh           # mongodump ZoonEngine → backup/dumps/
│   └── restore-mongo.sh          # mongorestore ZoonEngine
└── infrastructure/
    └── infrastructure-start.sh   # Script avvio MongoDB + Keycloak + WildFly
```

## Avvio rapido (container già avviato, JAR già compilati)

```bash
# 1. Assicurarsi che l'infrastruttura sia up (MongoDB + Keycloak)
bash zoon-infra/infrastructure/infrastructure-start.sh

# 2. Avviare tutti i microservizi senza ricompilare
bash zoon-infra/scripts/start-all.sh

# 3. Verificare lo stato
bash zoon-infra/scripts/status.sh
```

## Bootstrap dopo reset container

Dopo un reset del container Replit eseguire:

```bash
bash zoon-infra/scripts/bootstrap.sh
```

Lo script installa JDK24, Keycloak, zoon-utils e ricrea lo script infra.

## Inizializzazione DB da zero (primo avvio)

### PostgreSQL

```bash
# Richiede che PostgreSQL sia raggiungibile su helium:5432
bash zoon-infra/db/postgres/init-postgres.sh
```

### MongoDB

```bash
# Richiede MongoDB in esecuzione con RS inizializzato
bash zoon-infra/db/mongodb/init-mongo.sh
```

> **Nota**: Mongock (zoon-engine) applica le migrazioni automaticamente al primo avvio.
> Lo script init-mongo.sh crea le collection con gli indici necessari se non esistono già.

## Backup e restore

```bash
# Backup completo
bash zoon-infra/backup/backup-postgres.sh
bash zoon-infra/backup/backup-mongo.sh

# Restore (sostituire <file> con il path del dump)
bash zoon-infra/backup/restore-postgres.sh backup/dumps/postgres_20260813.dump
bash zoon-infra/backup/restore-mongo.sh    backup/dumps/mongo_20260813
```

## Porte dei servizi

| Servizio           | Porta | JAR                                    |
|--------------------|-------|----------------------------------------|
| log-manager        | 8080  | log-manager-1.6.0.jar                 |
| zoon-user-manager  | 8082  | zoon-user-manager-1.10.0-SNAPSHOT.jar |
| zoon-client        | 8083  | zoon-client-1.9.1.jar                 |
| zoon-entity        | 8084  | zoon-entity-1.8.1.jar                 |
| zoon-engine        | 8085  | zoon-engine-0.0.1-SNAPSHOT.jar        |
| zoon-configurator  | 8087  | zoon-configurator-1.9.0.jar           |
| zoon-core          | 8088  | zoon-core-1.9.1.jar                   |
| zoon-api           | 8090  | zoon-api-1.9.0.jar                    |
| communicator       | 8099  | communicator-1.7.0.jar                |
| Keycloak           | 8000  | (processo esterno)                     |
| MongoDB            | 27017 | (processo esterno)                     |
