#!/usr/bin/env bash
echo "Legacy mixed PostgreSQL/MongoDB bootstrap disabled for the new installation." >&2
echo "Use install-postgresql.sh HOST PORT NEW_EMPTY_DATABASE ADMIN_USER; MongoDB is a separate step." >&2
exit 2
# =============================================================================
# db-init.sh — Inizializza PostgreSQL e MongoDB per Zoon (primo avvio locale)
#
# Prerequisiti:
#   - PostgreSQL in ascolto su PGHOST:PGPORT (default localhost:5432)
#   - MongoDB con Replica Set rs0 in ascolto su localhost:27017
#   - Node.js (≥16) nel PATH per il seed MongoDB
#   - psql nel PATH
#
# Uso:
#   bash zoon-infra/local/db-init.sh [--create-db] [--drop-mongo]
#
#   --create-db   : crea utente 'zoon' e database 'heliumdb' (richiede
#                   accesso superuser PostgreSQL — vedi variabile PG_SUPERUSER)
#   --drop-mongo  : distrugge e ricrea le collection MongoDB (ATTENZIONE: perde dati)
# =============================================================================

set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
INFRA_DB="$WORKSPACE/zoon-infra/db"

# --- Variabili (possono essere sovrascritte dall'ambiente) ---
PGHOST="${PGHOST:-localhost}"
PGPORT="${PGPORT:-5432}"
PGDATABASE="${PGDATABASE:-heliumdb}"
PGUSER="${PGUSER:-zoon}"
PGPASSWORD="${PGPASSWORD:-zoon}"
PG_SUPERUSER="${PG_SUPERUSER:-postgres}"   # usato solo con --create-db
MONGODB_URI="${MONGODB_URI:-mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=5000}"

CREATE_DB=false
DROP_MONGO=false
for arg in "$@"; do
  [[ "$arg" == "--create-db"   ]] && CREATE_DB=true
  [[ "$arg" == "--drop-mongo"  ]] && DROP_MONGO=true
done

echo "=== ZOON DB Init $(date '+%Y-%m-%d %H:%M:%S') ==="
echo "PostgreSQL: $PGHOST:$PGPORT / $PGDATABASE (utente: $PGUSER)"
echo "MongoDB   : $MONGODB_URI"
echo ""

# ============================================================
# PARTE 1 — PostgreSQL
# ============================================================
echo "--- PostgreSQL ---"

pg_run_file() {
  local user="$1" db="$2" file="$3"
  echo "  → $(basename "$file")"
  PGPASSWORD="$PGPASSWORD" psql -h "$PGHOST" -p "$PGPORT" -U "$user" -d "$db" \
    -v ON_ERROR_STOP=1 -f "$file"
}

if $CREATE_DB; then
  echo "[0] Creazione utente 'zoon' e database 'heliumdb' (richiede superuser '$PG_SUPERUSER')..."
  PGPASSWORD="${PG_SUPERPASS:-}" psql -h "$PGHOST" -p "$PGPORT" -U "$PG_SUPERUSER" -d postgres \
    -f "$INFRA_DB/postgres/00_create_db_user.sql"
  echo "    OK"
fi

echo "[1] log_manager schema..."
pg_run_file "$PGUSER" "$PGDATABASE" "$WORKSPACE/log-manager/log-manager.sql"

echo "[2] communicator schema..."
pg_run_file "$PGUSER" "$PGDATABASE" "$WORKSPACE/communicator/communicator.sql"

echo "[3] zoon_configurator schema..."
pg_run_file "$PGUSER" "$PGDATABASE" "$WORKSPACE/zoon-configurator/zoon-configurator.sql"

echo "[4] zoon_entity schema..."
pg_run_file "$PGUSER" "$PGDATABASE" "$WORKSPACE/zoon-entity/zoon-entity.sql"

echo "[5] zoon_user_manager schema + colonne auth locale e anagrafica..."
pg_run_file "$PGUSER" "$PGDATABASE" "$WORKSPACE/zoon-user-manager/zoon-user-manager.sql"

echo "[6] zoon_user_manager.user_login..."
pg_run_file "$PGUSER" "$PGDATABASE" "$WORKSPACE/zoon-client/src/main/resources/db/schema.sql"

echo "[7] Seed utente amministratore..."
pg_run_file "$PGUSER" "$PGDATABASE" "$SCRIPT_DIR/seed-admin-user.sql"

echo ""
echo "PostgreSQL inizializzato."

# ============================================================
# PARTE 2 — MongoDB
# ============================================================
echo ""
echo "--- MongoDB ---"

# Setup Node.js driver (usa /tmp/mongonode per non inquinare il workspace)
NODE_DIR=/tmp/mongonode-init
mkdir -p "$NODE_DIR"
if [ ! -f "$NODE_DIR/node_modules/mongodb/package.json" ]; then
  echo "  Installazione driver mongodb per Node.js..."
  (cd "$NODE_DIR" && echo '{"name":"db-init","version":"1.0.0"}' > package.json \
    && npm install mongodb --silent 2>/dev/null)
fi

# Copia gli script di init nella directory di lavoro
cp "$INFRA_DB/mongodb/init-zoongine.js" "$NODE_DIR/init-zoongine.js"

DROP_ARG=""
$DROP_MONGO && DROP_ARG="--drop"

echo "[8] Inizializzazione database ZoonEngine (collection + indici)..."
MONGODB_URI="$MONGODB_URI" node "$NODE_DIR/init-zoongine.js" $DROP_ARG

echo "[9] Seed KieServerConfig / BusinessCentralServerConfig per tenant 'master'..."
KIE_SERVER_USER="${KIE_SERVER_USER:-admin}"
KIE_SERVER_PASSWORD="${KIE_SERVER_PASSWORD:-admin1!}"
BUSINESS_CENTRAL_URL="${BUSINESS_CENTRAL_URL:-http://localhost:8081}"
KIE_SERVER_URL="http://localhost:${KIE_SERVER_PORT:-8180}/kie-server/services/rest/server"

KIE_USER="$KIE_SERVER_USER" KIE_PASS="$KIE_SERVER_PASSWORD" \
KIE_URL="$KIE_SERVER_URL" BC_URL="$BUSINESS_CENTRAL_URL" \
node -e "
const { MongoClient } = require('$NODE_DIR/node_modules/mongodb');
(async () => {
  const c = new MongoClient('$MONGODB_URI');
  await c.connect();
  const db = c.db('ZoonEngine');
  await db.collection('KieServerConfig').updateOne(
    { tenantId: 'master' },
    { \$set: { tenantId: 'master', type: 'KIE_SERVER',
               url: process.env.KIE_URL,
               username: process.env.KIE_USER,
               password: process.env.KIE_PASS } },
    { upsert: true });
  await db.collection('BusinessCentralServerConfig').updateOne(
    { tenantId: 'master' },
    { \$set: { tenantId: 'master', type: 'BUSINESS_CENTRAL',
               url: process.env.BC_URL,
               username: process.env.KIE_USER,
               password: process.env.KIE_PASS } },
    { upsert: true });
  console.log('  [OK] KieServerConfig + BusinessCentralServerConfig per tenant master');
  await c.close();
})().catch(e => { console.error('  [ERR] seed Mongo KIE:', e.message); process.exit(1); });
"

echo ""
echo "=== DB Init completato ==="
echo ""
echo "Prossimo passo: bash zoon-infra/local/start-local.sh"
