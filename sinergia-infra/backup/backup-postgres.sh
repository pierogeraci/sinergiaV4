#!/bin/bash
# =============================================================================
# backup-postgres.sh — Backup completo di tutti gli schemi Zoon su PostgreSQL
#
# Uso: bash zoon-infra/backup/backup-postgres.sh [output_dir]
#      output_dir: directory di output (default: zoon-infra/backup/dumps/)
#
# Output: <output_dir>/postgres_YYYYMMDD_HHMMSS.dump  (formato custom pg_dump)
#         <output_dir>/postgres_YYYYMMDD_HHMMSS.sql   (formato plain SQL)
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/../config/env.conf" 2>/dev/null || true

OUTPUT_DIR="${1:-$SCRIPT_DIR/dumps}"
mkdir -p "$OUTPUT_DIR"

TIMESTAMP=$(date '+%Y%m%d_%H%M%S')
DUMP_FILE="$OUTPUT_DIR/postgres_${TIMESTAMP}.dump"
SQL_FILE="$OUTPUT_DIR/postgres_${TIMESTAMP}.sql"

SCHEMAS="log_manager,communicator,zoon_configurator,zoon_entity,zoon_user_manager,public"

echo "=== Backup PostgreSQL $(date '+%Y-%m-%d %H:%M:%S') ==="
echo "Host: ${PGHOST}:${PGPORT}  DB: ${PGDATABASE}  Schemi: $SCHEMAS"
echo ""

# Formato custom (per restore selettivo con pg_restore)
echo "[1/2] Dump formato custom → $DUMP_FILE"
pg_dump \
  -h "${PGHOST}" \
  -p "${PGPORT}" \
  -U "${PGUSER}" \
  -d "${PGDATABASE}" \
  --schema="log_manager" \
  --schema="communicator" \
  --schema="zoon_configurator" \
  --schema="zoon_entity" \
  --schema="zoon_user_manager" \
  --schema="public" \
  --format=custom \
  --no-owner \
  --no-acl \
  --verbose \
  -f "$DUMP_FILE" 2>&1 | grep -E "dumping|reading|saving|DUMP" || true

echo ""

# Formato SQL plain (leggibile e importabile ovunque)
echo "[2/2] Dump formato SQL → $SQL_FILE"
pg_dump \
  -h "${PGHOST}" \
  -p "${PGPORT}" \
  -U "${PGUSER}" \
  -d "${PGDATABASE}" \
  --schema="log_manager" \
  --schema="communicator" \
  --schema="zoon_configurator" \
  --schema="zoon_entity" \
  --schema="zoon_user_manager" \
  --schema="public" \
  --format=plain \
  --no-owner \
  --no-acl \
  -f "$SQL_FILE" 2>&1 | grep -v "^$" || true

echo ""
echo "=== Backup completato ==="
ls -lh "$OUTPUT_DIR"/postgres_${TIMESTAMP}*
