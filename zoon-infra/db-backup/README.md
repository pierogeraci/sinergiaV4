# db-backup — Backup e Restore MongoDB + PostgreSQL

## Struttura

```
zoon-infra/db-backup/
├── backup-db.sh        # Crea uno snapshot di entrambi i DB
├── restore-db.sh       # Ripristina da uno snapshot
├── mongo-export.js     # Esporta tutte le collection MongoDB in EJSON
├── mongo-import.js     # Importa collection MongoDB da EJSON
├── README.md           # Questo file
└── snapshots/
    ├── latest -> ...   # Symlink all'ultimo snapshot
    └── YYYY-MM-DD_HH-MM-SS[-etichetta]/
        ├── pg-heliumdb.dump    # Dump PostgreSQL (formato custom)
        ├── mongo/              # Collection MongoDB in EJSON
        │   ├── master/
        │   │   ├── UserCollection.json
        │   │   ├── ProfileCollection.json
        │   │   └── ...
        │   └── ZoonEngine/
        │       ├── KieServerConfig.json
        │       └── ...
        ├── info.txt            # Metadati e associazioni PG↔MongoDB
        └── SHA256SUMS          # Checksum dei file dello snapshot
```

## Utilizzo

### Backup manuale
```bash
# Snapshot con etichetta
bash /home/runner/workspace/zoon-infra/db-backup/backup-db.sh "dopo-configurazione"

# Snapshot senza etichetta
bash /home/runner/workspace/zoon-infra/db-backup/backup-db.sh
```

### Restore manuale
```bash
# Ripristina dall'ultimo snapshot
bash /home/runner/workspace/zoon-infra/db-backup/restore-db.sh

# Ripristina da uno snapshot specifico
bash /home/runner/workspace/zoon-infra/db-backup/restore-db.sh \
  /home/runner/workspace/zoon-infra/db-backup/snapshots/2026-08-16_09-50-12-baseline
```

## Associazioni MongoDB ↔ PostgreSQL

I due database sono collegati tramite il campo `jcr_uuid` in PostgreSQL,
che corrisponde al campo `_id` (ObjectId hex o UUID string) in MongoDB.

| PostgreSQL (heliumdb) | MongoDB (master) |
|---|---|
| `zoon_user_manager.ana_utn_tab.jcr_uuid` | `UserCollection._id` |
| `zoon_user_manager.ana_pfl_utn_tab.jcr_uuid` | `ProfileCollection._id` |
| `zoon_user_manager.ana_rol_tab.jcr_uuid` | `RoleCollection._id` |
| `zoon_user_manager.ana_grp_tab.jcr_uuid` | `GroupCollection._id` |

Lo snapshot ripristina entrambi i DB dallo stesso punto nel tempo, quindi le associazioni
sono sempre consistenti.

Prima del restore viene verificato `SHA256SUMS` quando presente; uno snapshot alterato o
incompleto blocca il ripristino.

## Restore automatico al riavvio

Il file `infrastructure-start.sh` controlla al boot se i DB sono vuoti.
Se `UserCollection` è vuota o `ana_utn_tab` è vuota, esegue il restore automaticamente
dallo snapshot `latest`.

Per **aggiornare** lo snapshot "baseline" dopo una sessione di configurazione:
```bash
bash /home/runner/workspace/zoon-infra/db-backup/backup-db.sh "post-config"
# poi aggiorna il symlink latest se vuoi usarlo come baseline di default
```

## Database presenti

### PostgreSQL (`heliumdb`)
- **`zoon_user_manager`**: utenti, profili, ruoli, gruppi, app, notifiche
- **`zoon_configurator`**: configurazioni framework, filtri, template
- **`zoon_entity`**: definizioni entità legacy (PostgreSQL)
- **`log_manager`**: log di sistema
- **`communicator`**: email/comunicazioni
- **`zoon_client`**: sessioni client
- **`public`**: tabelle Flyway/Liquibase

### MongoDB (`master` e `ZoonEngine`)
- **Entity model**: `ZoonEntityModel`, `ZoonEntityHierarchy`
- **Identity**: `UserCollection`, `ProfileCollection`, `RoleCollection`, `GroupCollection`, `ZoonApplicationRoleModel`
- **Struttura entità**: `Property2Entity`, `Property2Structured`, `Layout2Entity`, `Component2Layout`, `Component2Permission`
- **Security**: `Permission2Entity`, `Permission2Job`, `Action2Entity`, `Action2Job`, `Job2Entity`, `Job2ApplicationRole`, `Job2Policy`, `Policy2Entity`, `Policy2Workflow`, `Workflow2Entity`
- **Runtime**: `Events`
