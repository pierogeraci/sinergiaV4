# Backup Mongo + Postgres (creati il 15/08/2026)

## Contenuto
- `postgres_heliumdb.dump` — dump completo Postgres (formato custom, pg_dump -Fc)
- `mongo/<db>/<collezione>.ejson` — export EJSON di tutte le collezioni Mongo (DB: master, ZoonEngine)
- `dump.js` / `restore.js` — script Node (richiedono i pacchetti `mongodb` e `bson`)

## Ripristino dopo un reset di Replit
1. Avviare il workflow `infrastructure` (Mongo attivo su :27017)
2. Postgres: `pg_restore --clean --if-exists --no-owner -d "$DATABASE_URL" zoon-infra/backups/postgres_heliumdb.dump`
3. Mongo: `mkdir -p /tmp/mongonode && cd /tmp/mongonode && npm i mongodb bson && node /home/runner/workspace/zoon-infra/backups/restore.js`
4. Riavviare zoon-engine DOPO il ripristino Mongo (il filtro locale cachea i default una sola volta all'avvio)

## Nuovo backup
- `pg_dump --no-owner --no-privileges -Fc -f zoon-infra/backups/postgres_heliumdb.dump "$DATABASE_URL"`
- `node zoon-infra/backups/dump.js` (con mongodb+bson installati)
