#!/bin/bash
# =============================================================================
# restore-all.sh — Ripristina PostgreSQL + MongoDB dall'ultimo backup disponibile
#
# Uso: bash zoon-infra/backup/restore-all.sh [--drop]
#      --drop : elimina i dati esistenti prima del restore (DISTRUTTIVO)
#
# Gli endpoint vengono rilevati automaticamente (ignora env.conf per PG).
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DUMP_DIR="$SCRIPT_DIR/dumps"

DROP_FLAG=false
[[ "${1:-}" == "--drop" ]] && DROP_FLAG=true

# ---------------------------------------------------------------------------
# 1. Rilevazione endpoint PostgreSQL (socket /tmp ha priorità su env.conf)
# ---------------------------------------------------------------------------
if pg_isready -h /tmp -p 5432 -U postgres -q 2>/dev/null; then
  export PGHOST=/tmp
  export PGPORT=5432
  export PGUSER=postgres
  export PGDATABASE=heliumdb
  echo "[PG] Endpoint live: socket /tmp:5432  DB: heliumdb  User: postgres"
else
  # fallback a env.conf
  source "$SCRIPT_DIR/../config/env.conf" 2>/dev/null || true
  echo "[PG] Endpoint da env.conf: ${PGHOST}:${PGPORT}  DB: ${PGDATABASE}  User: ${PGUSER}"
fi

# ---------------------------------------------------------------------------
# 2. Trova il dump PG più recente
# ---------------------------------------------------------------------------
LATEST_DUMP=$(ls -t "$DUMP_DIR"/postgres_*.dump 2>/dev/null | head -1 || true)
LATEST_SQL=$(ls -t  "$DUMP_DIR"/postgres_*.sql  2>/dev/null | head -1 || true)

if [[ -z "$LATEST_DUMP" && -z "$LATEST_SQL" ]]; then
  echo "[ERRORE] Nessun backup PostgreSQL trovato in $DUMP_DIR"
  exit 1
fi

echo ""
echo "=== Restore PostgreSQL $(date '+%Y-%m-%d %H:%M:%S') ==="

if $DROP_FLAG; then
  echo "[WARN] Drop schemi in corso..."
  for schema in log_manager communicator zoon_configurator zoon_entity zoon_user_manager public; do
    psql -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" \
      -c "DROP SCHEMA IF EXISTS $schema CASCADE;" 2>&1 | grep -v "^DROP" || true
  done
  echo "  Schemi eliminati."
fi

if [[ -n "$LATEST_DUMP" ]]; then
  echo "  File: $LATEST_DUMP"
  pg_restore \
    -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" \
    --no-owner --no-acl --single-transaction \
    "$LATEST_DUMP" 2>&1 | grep -v "^$" || true
elif [[ -n "$LATEST_SQL" ]]; then
  echo "  File: $LATEST_SQL"
  psql -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" \
    -f "$LATEST_SQL" 2>&1 | grep -v "^$" || true
fi

echo "=== PostgreSQL OK ==="

# ---------------------------------------------------------------------------
# 3. MongoDB — trova archivio più recente
# ---------------------------------------------------------------------------
LATEST_MONGO=$(ls -t "$DUMP_DIR"/mongo_*.tar.gz 2>/dev/null | head -1 || true)

if [[ -z "$LATEST_MONGO" ]]; then
  echo ""
  echo "[ERRORE] Nessun backup MongoDB trovato in $DUMP_DIR"
  exit 1
fi

echo ""
echo "=== Restore MongoDB $(date '+%Y-%m-%d %H:%M:%S') ==="
echo "  Archivio: $LATEST_MONGO"

# Estrai in /tmp
WORK_DIR=$(mktemp -d)
tar -xzf "$LATEST_MONGO" -C "$WORK_DIR"
SNAPSHOT_DIR=$(ls "$WORK_DIR")  # es. mongo_20260903_181009

# Assicura driver Node.js disponibile
NODE_MOD_DIR=/tmp/mongo-export
if [[ ! -d "$NODE_MOD_DIR/node_modules/mongodb" ]]; then
  echo "  Installazione driver Node.js mongodb..."
  mkdir -p "$NODE_MOD_DIR"
  cd "$NODE_MOD_DIR"
  npm init -y -q > /dev/null 2>&1
  npm install mongodb --save-quiet > /dev/null 2>&1
  cd - > /dev/null
fi

DROP_BOOL="false"
$DROP_FLAG && DROP_BOOL="true"

node /dev/stdin <<JSEOF
const { MongoClient } = require('$NODE_MOD_DIR/node_modules/mongodb');
const fs   = require('fs');
const path = require('path');

const WORK_DIR   = '$WORK_DIR';
const SNAPSHOT   = '$SNAPSHOT_DIR';
const DROP_FLAG  = $DROP_BOOL;
const MONGO_URI  = 'mongodb://localhost:27017/?replicaSet=rs0&directConnection=true';

async function restoreDb(client, dbName) {
  const dbDir = path.join(WORK_DIR, SNAPSHOT, dbName);
  if (!fs.existsSync(dbDir)) {
    console.log('  [' + dbName + '] directory non trovata, skip');
    return 0;
  }
  const db = client.db(dbName);
  const files = fs.readdirSync(dbDir).filter(f => f.endsWith('.json'));
  let total = 0;
  for (const file of files) {
    const collName = file.replace('.json', '');
    const docs = JSON.parse(fs.readFileSync(path.join(dbDir, file), 'utf8'));
    if (DROP_FLAG) {
      try { await db.collection(collName).drop(); } catch (e) {}
    }
    if (docs.length > 0) {
      await db.collection(collName).insertMany(docs);
    }
    console.log('  [' + dbName + '] ' + collName + ': ' + docs.length + ' doc');
    total += docs.length;
  }
  return total;
}

(async () => {
  const client = new MongoClient(MONGO_URI);
  await client.connect();
  const t1 = await restoreDb(client, 'ZoonEngine');
  const t2 = await restoreDb(client, 'master');
  await client.close();
  console.log('Totale: ZoonEngine=' + t1 + ' doc, master=' + t2 + ' doc');
})().catch(e => { console.error('ERRORE MongoDB:', e.message); process.exit(1); });
JSEOF

rm -rf "$WORK_DIR"
echo "=== MongoDB OK ==="
echo ""
echo "=== Restore completato. Riavviare i microservizi. ==="
