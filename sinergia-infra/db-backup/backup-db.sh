#!/bin/bash
# =============================================================================
# backup-db.sh — Snapshot completo di PostgreSQL (heliumdb) + MongoDB
#
# Uso:      bash backup-db.sh [etichetta]
# Output:   db-backup/snapshots/<timestamp>[-etichetta]/
#             pg-heliumdb.dump   — dump custom PostgreSQL (pg_restore compatibile)
#             mongo/<database>/<collection>.json — ogni collection in EJSON
#             info.txt           — metadati e associazioni PG↔Mongo
#
# Le associazioni tra i due DB vengono documentate in info.txt:
#   PG.ana_utn_tab.jcr_uuid  ↔  MongoDB.UserCollection._id
#   PG.ana_pfl_utn_tab.jcr_uuid  ↔  MongoDB.ProfileCollection._id
#   PG.ana_rol_tab.jcr_uuid  ↔  MongoDB.RoleCollection._id
#   PG.ana_grp_tab.jcr_uuid  ↔  MongoDB.GroupCollection._id
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LABEL="${1:-}"
TIMESTAMP="$(date '+%Y-%m-%d_%H-%M-%S')"
SNAP_NAME="${TIMESTAMP}${LABEL:+-$LABEL}"
SNAP_DIR="$SCRIPT_DIR/snapshots/$SNAP_NAME"
MONGO_DIR="$SNAP_DIR/mongo"

PG_DUMP=/nix/store/bgwr5i8jf8jpg75rr53rz3fqv5k8yrwp-postgresql-16.10/bin/pg_dump
NODE_BIN=$(which node 2>/dev/null || echo "node")
PG_HOST="${PGHOST:-127.0.0.1}"
PG_PORT="${PGPORT:-5432}"
PG_USER="${PGUSER:-postgres}"
PG_DATABASE="${PGDATABASE:-heliumdb}"

echo "=== BACKUP DB ==="
echo "Snapshot: $SNAP_DIR"
mkdir -p "$SNAP_DIR" "$MONGO_DIR"

# ---------------------------------------------------------------------------
# 1. PostgreSQL — dump completo heliumdb (formato custom, compresso)
# ---------------------------------------------------------------------------
echo ""
echo "[PG] Dump heliumdb..."
$PG_DUMP \
  -h "$PG_HOST" \
  -p "$PG_PORT" \
  -U "$PG_USER" \
  -d "$PG_DATABASE" \
  --format=custom \
  --no-password \
  -f "$SNAP_DIR/pg-heliumdb.dump"
echo "[PG] OK — $(du -sh "$SNAP_DIR/pg-heliumdb.dump" | cut -f1)"

# ---------------------------------------------------------------------------
# 2. Documenta associazioni PG↔MongoDB (prima del dump Mongo)
# ---------------------------------------------------------------------------
echo ""
echo "[PG] Documentazione associazioni PG↔Mongo..."
{
  echo "=== BACKUP INFO ==="
  echo "Timestamp: $TIMESTAMP"
  echo "Label: $LABEL"
  echo ""
  echo "=== ASSOCIAZIONI PostgreSQL ↔ MongoDB ==="
  echo "Le colonne jcr_uuid in PG corrispondono al campo _id (come stringa esadecimale o UUID) nelle collection MongoDB."
  echo ""
  echo "--- utenti (ana_utn_tab.jcr_uuid ↔ UserCollection._id) ---"
  psql -h "$PG_HOST" -p "$PG_PORT" -U "$PG_USER" -d "$PG_DATABASE" -t -A -F'|' \
    -c "SELECT ide_utn, usd_utn, jcr_uuid FROM zoon_user_manager.ana_utn_tab ORDER BY ide_utn;" 2>/dev/null || echo "N/A"
  echo ""
  echo "--- profili (ana_pfl_utn_tab.jcr_uuid ↔ ProfileCollection._id) ---"
  psql -h "$PG_HOST" -p "$PG_PORT" -U "$PG_USER" -d "$PG_DATABASE" -t -A -F'|' \
    -c "SELECT ide_pfl_utn, jcr_uuid FROM zoon_user_manager.ana_pfl_utn_tab ORDER BY ide_pfl_utn;" 2>/dev/null || echo "N/A"
  echo ""
  echo "--- ruoli (ana_rol_tab.jcr_uuid ↔ RoleCollection._id) ---"
  psql -h "$PG_HOST" -p "$PG_PORT" -U "$PG_USER" -d "$PG_DATABASE" -t -A -F'|' \
    -c "SELECT ide_rol, ide_rol_def, jcr_uuid FROM zoon_user_manager.ana_rol_tab ORDER BY ide_rol;" 2>/dev/null || echo "N/A"
  echo ""
  echo "--- gruppi (ana_grp_tab.jcr_uuid ↔ GroupCollection._id) ---"
  psql -h "$PG_HOST" -p "$PG_PORT" -U "$PG_USER" -d "$PG_DATABASE" -t -A -F'|' \
    -c "SELECT ide_grp, nom_grp, jcr_uuid FROM zoon_user_manager.ana_grp_tab ORDER BY ide_grp;" 2>/dev/null || echo "N/A"
  echo ""
  echo "=== VERSIONI ==="
  psql -h "$PG_HOST" -p "$PG_PORT" -U "$PG_USER" -d "$PG_DATABASE" -c "SELECT version();" 2>/dev/null | head -3 || echo "N/A"
  $NODE_BIN --version 2>/dev/null || echo "node: N/A"
} > "$SNAP_DIR/info.txt"
echo "[PG] info.txt scritto"

# ---------------------------------------------------------------------------
# 3. MongoDB — export di tutte le collection (EJSON)
# ---------------------------------------------------------------------------
echo ""
echo "[Mongo] Export collection..."
# Assicura che il driver Node sia disponibile
if [ ! -f /tmp/mongonode/node_modules/mongodb/package.json ]; then
  echo "[Mongo] Installo driver MongoDB per Node.js..."
  mkdir -p /tmp/mongonode
  cd /tmp/mongonode
  echo '{"name":"rs-init","version":"1.0.0"}' > package.json
  npm install mongodb --silent 2>/dev/null
fi

$NODE_BIN "$SCRIPT_DIR/mongo-export.js" "$MONGO_DIR"
MONGO_COUNT=$(find "$MONGO_DIR" -type f -name '*.json' | wc -l)
echo "[Mongo] OK — $MONGO_COUNT file JSON in $MONGO_DIR"

# ---------------------------------------------------------------------------
# 4. Checksum dei file dello snapshot
# ---------------------------------------------------------------------------
echo ""
echo "[verifica] Calcolo checksum snapshot..."
(cd "$SNAP_DIR" && find . -type f ! -name 'SHA256SUMS' -print0 | sort -z | xargs -0 sha256sum > SHA256SUMS)
echo "[verifica] SHA256SUMS scritto"

# ---------------------------------------------------------------------------
# 5. Riepilogo e symlink "latest"
# ---------------------------------------------------------------------------
LATEST_LINK="$SCRIPT_DIR/snapshots/latest"
rm -f "$LATEST_LINK"
ln -s "$SNAP_DIR" "$LATEST_LINK"

echo ""
echo "=== BACKUP COMPLETATO ==="
echo "Directory: $SNAP_DIR"
echo "Dimensioni:"
du -sh "$SNAP_DIR"
echo "Symlink latest → $SNAP_DIR"
echo ""
echo "Per ripristinare:"
echo "  bash $SCRIPT_DIR/restore-db.sh $SNAP_DIR"
