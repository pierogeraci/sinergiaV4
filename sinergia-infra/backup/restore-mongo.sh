#!/bin/bash
# =============================================================================
# restore-mongo.sh — Ripristina MongoDB ZoonEngine da backup
#
# Uso: bash zoon-infra/backup/restore-mongo.sh <dump_dir|archive.tar.gz> [--drop]
#      --drop: elimina le collection prima del restore (DISTRUTTIVO)
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/../config/env.conf" 2>/dev/null || true

BACKUP_PATH="${1:-}"
DROP_FLAG=false
[[ "${2:-}" == "--drop" ]] && DROP_FLAG=true

MONGO_HOST="${MONGODB_HOST:-localhost}"
MONGO_PORT="${MONGODB_PORT:-27017}"
MONGO_DB="${MONGODB_DB:-ZoonEngine}"

if [[ -z "$BACKUP_PATH" ]]; then
  echo "Uso: $0 <dump_dir|archive.tar.gz> [--drop]"
  echo ""
  echo "Backup disponibili in $(dirname "$0")/dumps/:"
  ls -lh "$(dirname "$0")/dumps/" 2>/dev/null || echo "  (nessuno)"
  exit 1
fi

echo "=== Restore MongoDB $(date '+%Y-%m-%d %H:%M:%S') ==="
echo "Source: $BACKUP_PATH"
echo "Target: ${MONGO_HOST}:${MONGO_PORT}/${MONGO_DB}"
echo ""

# Se è un archivio, estrai in /tmp
WORK_DIR="$BACKUP_PATH"
if [[ "$BACKUP_PATH" == *.tar.gz ]]; then
  WORK_DIR=$(mktemp -d)
  echo "[EXTRACT] $BACKUP_PATH → $WORK_DIR"
  tar -xzf "$BACKUP_PATH" -C "$WORK_DIR"
  # Trova la directory col DB
  WORK_DIR=$(find "$WORK_DIR" -type d -name "$MONGO_DB" | head -1 | xargs dirname)
fi

# Cerca mongorestore
MONGORESTORE_BIN=$(command -v mongorestore 2>/dev/null || \
  find /nix/store -name "mongorestore" -path "*/mongodb*/bin/mongorestore" 2>/dev/null | head -1 || \
  echo "")

DROP_ARG=""
$DROP_FLAG && DROP_ARG="--drop"

if [[ -z "$MONGORESTORE_BIN" ]]; then
  echo "[WARN] mongorestore non trovato. Uso Node.js per importare da JSON..."

  DB_DIR="$WORK_DIR/$MONGO_DB"
  [[ ! -d "$DB_DIR" ]] && { echo "Errore: directory $DB_DIR non trovata"; exit 1; }

  if $DROP_FLAG; then
    echo "[WARN] Drop delle collection in corso..."
    read -p "Confermare? (yes/no): " confirm
    [[ "$confirm" != "yes" ]] && { echo "Annullato"; exit 0; }
  fi

  node - <<JSEOF
const { MongoClient } = require('mongodb');
const fs = require('fs');
const path = require('path');

(async () => {
  const client = new MongoClient('mongodb://${MONGO_HOST}:${MONGO_PORT}/?replicaSet=${MONGODB_RS:-rs0}&directConnection=true');
  await client.connect();
  const db = client.db('${MONGO_DB}');
  const dbDir = '${DB_DIR}';

  const files = fs.readdirSync(dbDir).filter(f => f.endsWith('.json'));

  for (const file of files) {
    const collName = file.replace('.json', '');
    const docs = JSON.parse(fs.readFileSync(path.join(dbDir, file), 'utf8'));

    if (${DROP_FLAG}) {
      try { await db.collection(collName).drop(); } catch(e) {}
    }

    if (docs.length > 0) {
      await db.collection(collName).insertMany(docs);
    }
    console.log('  Imported ' + collName + ': ' + docs.length + ' docs');
  }

  await client.close();
  console.log('Done');
})().catch(e => { console.error(e.message); process.exit(1); });
JSEOF
else
  echo "[RESTORE] mongorestore..."
  "$MONGORESTORE_BIN" \
    --host "${MONGO_HOST}" \
    --port "${MONGO_PORT}" \
    --db "${MONGO_DB}" \
    $DROP_ARG \
    "$WORK_DIR/$MONGO_DB" \
    2>&1 | grep -v "^$" || true
fi

echo ""
echo "=== Restore completato ==="
