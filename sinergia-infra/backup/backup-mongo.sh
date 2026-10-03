#!/bin/bash
# =============================================================================
# backup-mongo.sh — Backup del database MongoDB ZoonEngine
#
# Uso: bash zoon-infra/backup/backup-mongo.sh [output_dir]
#      output_dir: directory di output (default: zoon-infra/backup/dumps/)
#
# Output: <output_dir>/mongo_YYYYMMDD_HHMMSS/  (directory con BSON)
#         <output_dir>/mongo_YYYYMMDD_HHMMSS.tar.gz (archivio compresso)
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/../config/env.conf" 2>/dev/null || true

OUTPUT_DIR="${1:-$SCRIPT_DIR/dumps}"
mkdir -p "$OUTPUT_DIR"

TIMESTAMP=$(date '+%Y%m%d_%H%M%S')
DUMP_DIR="$OUTPUT_DIR/mongo_${TIMESTAMP}"
ARCHIVE="$OUTPUT_DIR/mongo_${TIMESTAMP}.tar.gz"

MONGO_HOST="${MONGODB_HOST:-localhost}"
MONGO_PORT="${MONGODB_PORT:-27017}"
MONGO_DB="${MONGODB_DB:-ZoonEngine}"

echo "=== Backup MongoDB $(date '+%Y-%m-%d %H:%M:%S') ==="
echo "Host: ${MONGO_HOST}:${MONGO_PORT}  DB: ${MONGO_DB}"
echo ""

# Cerca mongodump nel PATH o nel Nix store
MONGODUMP_BIN=$(command -v mongodump 2>/dev/null || \
  find /nix/store -name "mongodump" -path "*/mongodb*/bin/mongodump" 2>/dev/null | head -1 || \
  echo "")

if [[ -z "$MONGODUMP_BIN" ]]; then
  echo "[WARN] mongodump non trovato. Uso Node.js per esportare in JSON..."

  # Fallback: esporta con Node.js in JSON
  mkdir -p "$DUMP_DIR/$MONGO_DB"
  node - <<JSEOF
const { MongoClient } = require('mongodb');
const fs = require('fs');
const path = require('path');

(async () => {
  const client = new MongoClient('mongodb://${MONGO_HOST}:${MONGO_PORT}/?replicaSet=${MONGODB_RS:-rs0}&directConnection=true');
  await client.connect();
  const db = client.db('${MONGO_DB}');
  const collections = await db.listCollections().toArray();

  for (const coll of collections) {
    const docs = await db.collection(coll.name).find({}).toArray();
    const file = path.join('${DUMP_DIR}/${MONGO_DB}', coll.name + '.json');
    fs.writeFileSync(file, JSON.stringify(docs, null, 2));
    console.log('  Exported ' + coll.name + ': ' + docs.length + ' docs');
  }

  await client.close();
  console.log('Done');
})().catch(e => { console.error(e.message); process.exit(1); });
JSEOF
else
  echo "[1/2] mongodump → $DUMP_DIR"
  "$MONGODUMP_BIN" \
    --host "${MONGO_HOST}" \
    --port "${MONGO_PORT}" \
    --db "${MONGO_DB}" \
    --out "$DUMP_DIR" \
    --readPreference=primary \
    2>&1 | grep -v "^$" || true
fi

# Comprimi
echo "[2/2] Compressione → $ARCHIVE"
tar -czf "$ARCHIVE" -C "$(dirname "$DUMP_DIR")" "$(basename "$DUMP_DIR")"

echo ""
echo "=== Backup completato ==="
ls -lh "$ARCHIVE"
du -sh "$DUMP_DIR"
