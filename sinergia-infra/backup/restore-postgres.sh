#!/bin/bash
# =============================================================================
# restore-postgres.sh — Ripristina PostgreSQL da un file di backup
#
# Uso: bash zoon-infra/backup/restore-postgres.sh <file.dump|file.sql> [--drop-schemas]
#      --drop-schemas: elimina gli schemi esistenti prima del restore (DISTRUTTIVO)
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/../config/env.conf" 2>/dev/null || true

BACKUP_FILE="${1:-}"
DROP_SCHEMAS=false
[[ "${2:-}" == "--drop-schemas" ]] && DROP_SCHEMAS=true

if [[ -z "$BACKUP_FILE" || ! -f "$BACKUP_FILE" ]]; then
  echo "Uso: $0 <file.dump|file.sql> [--drop-schemas]"
  echo ""
  echo "Backup disponibili in $(dirname "$0")/dumps/:"
  ls -lh "$(dirname "$0")/dumps/"*.dump 2>/dev/null || echo "  (nessuno)"
  ls -lh "$(dirname "$0")/dumps/"*.sql  2>/dev/null || echo "  (nessuno)"
  exit 1
fi

echo "=== Restore PostgreSQL $(date '+%Y-%m-%d %H:%M:%S') ==="
echo "File: $BACKUP_FILE"
echo "Host: ${PGHOST}:${PGPORT}  DB: ${PGDATABASE}"
echo ""

# Drop schemi se richiesto
if $DROP_SCHEMAS; then
  echo "[WARN] Drop schemi in corso (DISTRUTTIVO)..."
  read -p "Confermare? (yes/no): " confirm
  [[ "$confirm" != "yes" ]] && { echo "Annullato"; exit 0; }

  for schema in log_manager communicator zoon_configurator zoon_entity zoon_user_manager; do
    echo "  DROP SCHEMA $schema..."
    psql -h "${PGHOST}" -p "${PGPORT}" -U "${PGUSER}" -d "${PGDATABASE}" \
      -c "DROP SCHEMA IF EXISTS $schema CASCADE;" 2>&1 || true
  done
  echo "  Schema eliminati"
fi

# Determina formato del file
EXT="${BACKUP_FILE##*.}"

if [[ "$EXT" == "dump" ]]; then
  echo "[RESTORE] pg_restore formato custom..."
  pg_restore \
    -h "${PGHOST}" \
    -p "${PGPORT}" \
    -U "${PGUSER}" \
    -d "${PGDATABASE}" \
    --no-owner \
    --no-acl \
    --verbose \
    "$BACKUP_FILE" 2>&1 | grep -E "processing|creating|restoring" || true

elif [[ "$EXT" == "sql" ]]; then
  echo "[RESTORE] psql formato SQL plain..."
  psql \
    -h "${PGHOST}" \
    -p "${PGPORT}" \
    -U "${PGUSER}" \
    -d "${PGDATABASE}" \
    -f "$BACKUP_FILE" 2>&1

else
  echo "Errore: formato non riconosciuto. Usare .dump (custom) o .sql (plain)"
  exit 1
fi

echo ""
echo "=== Restore completato ==="
