# Backup / Restore — Zoon DB locali

## Backup disponibili

| File | Contenuto | Dimensione |
|------|-----------|------------|
| `dumps/postgres_20260903_180346.dump` | PostgreSQL custom (pg_restore) | 164 KB |
| `dumps/postgres_20260903_180346.sql`  | PostgreSQL plain SQL            | 443 KB |
| `dumps/mongo_20260903_181009.tar.gz`  | MongoDB ZoonEngine + master      | 572 KB |

Snapshot del: **2026-09-03 18:03–18:10**

---

## Ripristino dopo riavvio (tutto insieme)

```bash
# Senza cancellare i dati esistenti (safe merge):
bash zoon-infra/backup/restore-all.sh

# Con drop completo degli schemi/collection prima di importare:
bash zoon-infra/backup/restore-all.sh --drop
```

Lo script rileva automaticamente l'endpoint PostgreSQL corretto
(socket `/tmp`, user `postgres`, DB `heliumdb`) e non usa `env.conf`
per le variabili PG (quelle sono stantie dopo un reset).

Per MongoDB installa automaticamente il driver Node.js in `/tmp/mongo-export`
se non è già presente.

---

## Creare un nuovo backup

```bash
# PostgreSQL (usa endpoint live)
PGHOST=/tmp PGPORT=5432 PGUSER=postgres PGDATABASE=heliumdb \
  bash zoon-infra/backup/backup-postgres.sh

# MongoDB
MONGODB_HOST=localhost MONGODB_PORT=27017 MONGODB_DB=ZoonEngine MONGODB_RS=rs0 \
  bash zoon-infra/backup/backup-mongo.sh
```

> **Nota:** non avviare i backup tramite gli script senza le variabili PGHOST/PGUSER
> in testa — `env.conf` contiene credenziali stantie che puntano a `helium:5432/zoon`.

---

## Dati inclusi nel backup MongoDB

- **ZoonEngine** — mongockChangeLog, KieServerConfig, BusinessCentralServerConfig,
  AssociationConfig, RuleConfigurationDocument
- **master** — ZoonEntityModel, entità, policy, workflow, job, layout, componenti,
  permessi, regole, utenti (ProfileCollection, UserCollection, GroupCollection, RoleCollection),
  item Documento (DocumentoInstances), tag (tagInstances), note (zoonNoteInstances),
  file allegati (fs.files, fs.chunks), eventi (Events)
