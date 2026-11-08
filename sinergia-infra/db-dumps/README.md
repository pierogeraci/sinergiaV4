# Dump database per il ripristino post-reset

Snapshot dei dati creato il 17/08/2026 (label azioni "Salva2" già inclusi).

## MongoDB (effimero — va SEMPRE ripristinato dopo un reset dell'ambiente)
- Dump: `mongo/<db>/<collection>.json` (formato EJSON canonical, preserva ObjectId/Date)
- Rigenerare il dump: `NODE_PATH=/tmp/mongonode/node_modules node zoon-infra/db-dumps/mongo-dump.js`
- Ripristinare (con MongoDB avviato dal workflow `infrastructure`):
  ```bash
  cd /tmp && mkdir -p mongonode && cd mongonode && npm i mongodb  # solo se manca
  NODE_PATH=/tmp/mongonode/node_modules node /home/runner/workspace/zoon-infra/db-dumps/mongo-restore.js
  ```
  Il restore fa drop+insert delle collection presenti nel dump (db `master` e `ZoonEngine`).
- Dopo il restore riavviare `zoon-engine` (cachea gli header di contesto dal primo documento).

## PostgreSQL (heliumdb — gestito da Replit, persiste ai reset)
- Dump di sicurezza: `postgres-heliumdb.sql` (pg_dump, no owner/privileges)
- Rigenerare: `pg_dump -d heliumdb --no-owner --no-privileges -f zoon-infra/db-dumps/postgres-heliumdb.sql`
- Ripristinare su DB vuoto: `psql -d heliumdb -f zoon-infra/db-dumps/postgres-heliumdb.sql`
