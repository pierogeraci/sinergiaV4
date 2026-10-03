#!/bin/bash
# =============================================================================
# init-postgres.sh — Inizializza tutti gli schemi PostgreSQL per Sinergia
# Da eseguire solo al PRIMO avvio o su un DB vuoto.
# I microservizi (Flyway/Liquibase) applicano le migrazioni automaticamente.
# Questo script è utile per setup manuale o ripristino da zero.
#
# Uso: bash sinergia-infra/db/postgres/init-postgres.sh [--superuser postgres]
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE="${WORKSPACE:-/home/runner/workspace}"

# Connessione
PGHOST="${PGHOST:-helium}"
PGPORT="${PGPORT:-5432}"
PGDATABASE="${PGDATABASE:-heliumdb}"
PGUSER="${PGUSER:-sinergia}"
SUPERUSER="${2:-postgres}"

# Flag: usa superuser per creare DB/utente
CREATE_DB=false
[[ "${1:-}" == "--create-db" ]] && CREATE_DB=true

psql_run() {
  local user="$1" db="$2" file="$3"
  echo "  → psql -h $PGHOST -U $user -d $db < $(basename $file)"
  PGPASSWORD="${PGPASSWORD:-}" psql -h "$PGHOST" -p "$PGPORT" -U "$user" -d "$db" \
    -v ON_ERROR_STOP=1 -f "$file" 2>&1
}

echo "=== SINERGIA DB init $(date '+%Y-%m-%d %H:%M:%S') ==="
echo "Host: $PGHOST:$PGPORT  DB: $PGDATABASE  User: $PGUSER"
echo ""

# --------------------------------------------------------------------------
# 0. Crea utente e database (richiede superuser)
# --------------------------------------------------------------------------
if $CREATE_DB; then
  echo "[0] Crea utente 'sinergia' e database 'heliumdb'..."
  PGPASSWORD="${PGPASSWORD:-}" psql -h "$PGHOST" -p "$PGPORT" -U "$SUPERUSER" \
    -f "$SCRIPT_DIR/00_create_db_user.sql"
  echo "    OK"
fi

# --------------------------------------------------------------------------
# 1. log_manager
# --------------------------------------------------------------------------
echo "[1] Schema log_manager..."
psql_run "$PGUSER" "$PGDATABASE" "$WORKSPACE/log-manager/log-manager.sql"
echo "    OK"

# --------------------------------------------------------------------------
# 2. communicator
# --------------------------------------------------------------------------
echo "[2] Schema communicator..."
psql_run "$PGUSER" "$PGDATABASE" "$WORKSPACE/communicator/communicator.sql"
echo "    OK"

# --------------------------------------------------------------------------
# 3. sinergia_configurator
# --------------------------------------------------------------------------
echo "[3] Schema sinergia_configurator..."
psql_run "$PGUSER" "$PGDATABASE" "$WORKSPACE/sinergia-configurator/sinergia-configurator.sql"
echo "    OK"

# --------------------------------------------------------------------------
# 4. sinergia_entity
# --------------------------------------------------------------------------
echo "[4] Schema sinergia_entity..."
psql_run "$PGUSER" "$PGDATABASE" "$WORKSPACE/sinergia-entity/sinergia-entity.sql"
echo "    OK"

# --------------------------------------------------------------------------
# 5. sinergia_user_manager
# --------------------------------------------------------------------------
echo "[5] Schema sinergia_user_manager..."
psql_run "$PGUSER" "$PGDATABASE" "$WORKSPACE/sinergia-user-manager/sinergia-user-manager.sql"
echo "    OK"

# --------------------------------------------------------------------------
# 6. sinergia_client (user_login in public schema)
# --------------------------------------------------------------------------
echo "[6] Schema sinergia_client (user_login)..."
psql_run "$PGUSER" "$PGDATABASE" "$WORKSPACE/sinergia-client/src/main/resources/db/schema.sql"
echo "    OK"

# --------------------------------------------------------------------------
# Fine
# --------------------------------------------------------------------------
echo ""
echo "=== Inizializzazione PostgreSQL completata ==="
echo ""
echo "Nota: Flyway (log-manager, communicator, entity, configurator, user-manager)"
echo "      e Liquibase gestiscono le migrazioni successive automaticamente."
echo "      Non rieseguire questo script se i dati sono già presenti."
