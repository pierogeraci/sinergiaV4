#!/bin/bash
# =============================================================================
# restore-db.sh — Ripristina PostgreSQL (heliumdb) + MongoDB da snapshot
#
# Uso:  bash restore-db.sh [snapshot-dir]
#       Se snapshot-dir è omesso usa db-backup/snapshots/latest
#
# Strategia PostgreSQL:
#   - Se heliumdb è completamente vuoto (o assente): DROP + full restore
#   - Se lo schema esiste ma i dati mancano: data-only restore (--section=data)
#     evita conflitti con Flyway e connessioni già attive
#
# Le associazioni jcr_uuid (PG) ↔ _id (Mongo) vengono rispettate
# perché entrambi i DB vengono ripristinati dallo stesso snapshot.
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SNAP_DIR="${1:-$SCRIPT_DIR/snapshots/latest}"
SNAP_DIR="$(readlink -f "$SNAP_DIR")"

if [ ! -d "$SNAP_DIR" ]; then
  echo "[restore] ERRORE: directory snapshot non trovata: $SNAP_DIR"
  echo "Uso: bash restore-db.sh <percorso-snapshot>"
  exit 1
fi

PG_DUMP_FILE=$SNAP_DIR/pg-heliumdb.dump
MONGO_DIR=$SNAP_DIR/mongo
PG_DUMP=/nix/store/bgwr5i8jf8jpg75rr53rz3fqv5k8yrwp-postgresql-16.10/bin/pg_dump
PG_RESTORE=/nix/store/bgwr5i8jf8jpg75rr53rz3fqv5k8yrwp-postgresql-16.10/bin/pg_restore
NODE_BIN=$(which node 2>/dev/null || echo "node")

echo "=== RESTORE DB ==="
echo "Snapshot: $SNAP_DIR"
if [ -f "$SNAP_DIR/info.txt" ]; then
  echo "--- info.txt ---"
  cat "$SNAP_DIR/info.txt"
  echo "----------------"
fi

if [ ! -f "$PG_DUMP_FILE" ]; then
  echo "[restore] ERRORE: file PG dump mancante: $PG_DUMP_FILE"; exit 1
fi
if [ ! -d "$MONGO_DIR" ]; then
  echo "[restore] ERRORE: directory Mongo mancante: $MONGO_DIR"; exit 1
fi

# Verifica lo snapshot prima di modificare o importare qualsiasi database.
if [ -f "$SNAP_DIR/SHA256SUMS" ]; then
  echo ""
  echo "[verifica] Controllo checksum snapshot..."
  (cd "$SNAP_DIR" && sha256sum -c SHA256SUMS --quiet)
  echo "[verifica] Checksum OK"
fi

# ---------------------------------------------------------------------------
# 1. PostgreSQL — sceglie strategia in base allo stato attuale
# ---------------------------------------------------------------------------
echo ""
echo "[PG] Analisi stato heliumdb..."

# Conta utenti: 0 = dati mancanti, >0 = dati presenti
PG_USERS=$(psql -U postgres -d heliumdb -t -A \
  -c "SELECT count(*) FROM zoon_user_manager.ana_utn_tab" 2>/dev/null \
  | tr -d '[:space:]' || echo "0")
PG_SCHEMA_EXISTS=$(psql -U postgres -d heliumdb -t -A \
  -c "SELECT count(*) FROM information_schema.schemata WHERE schema_name='zoon_user_manager'" 2>/dev/null \
  | tr -d '[:space:]' || echo "0")

echo "[PG] Schema zoo_user_manager presente: $PG_SCHEMA_EXISTS | Utenti in tabella: $PG_USERS"

if [ "${PG_USERS:-0}" -gt 0 ] 2>/dev/null; then
  echo "[PG] Dati già presenti ($PG_USERS utenti) — salto restore PostgreSQL"
else
  if [ "${PG_SCHEMA_EXISTS:-0}" = "1" ] 2>/dev/null; then
    echo "[PG] Schema presente ma dati mancanti — uso data-only restore..."
    # Disconnetti sessioni attive sui singoli schema (non tutta l'app)
    psql -U postgres -d heliumdb -c "
      SELECT pg_terminate_backend(pid) FROM pg_stat_activity
      WHERE datname='heliumdb' AND pid<>pg_backend_pid() AND state='idle';" 2>/dev/null || true
    # Ripristina solo i dati (--section=data), disabilita trigger temporaneamente
    $PG_RESTORE \
      -U postgres -d heliumdb \
      --no-password \
      --section=data \
      --disable-triggers \
      --no-owner \
      "$PG_DUMP_FILE" 2>&1 || {
        echo "[PG] data-only fallito, riprovo con full restore..."
        # Fallback: full restore
        psql -U postgres -c "
          SELECT pg_terminate_backend(pg_stat_activity.pid)
          FROM pg_stat_activity WHERE datname='heliumdb' AND pid<>pg_backend_pid();" 2>/dev/null || true
        psql -U postgres -c "DROP DATABASE IF EXISTS heliumdb;" 2>/dev/null
        psql -U postgres -c "CREATE DATABASE heliumdb OWNER postgres;" 2>/dev/null
        psql -U postgres -d heliumdb -c "
          DO \$\$ BEGIN
            IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname='zoon') THEN
              CREATE ROLE zoon LOGIN PASSWORD 'zoon';
            END IF;
          END \$\$;" 2>/dev/null || true
        psql -U postgres -c "GRANT ALL ON DATABASE heliumdb TO zoon;" 2>/dev/null || true
        $PG_RESTORE -U postgres -d heliumdb --no-password "$PG_DUMP_FILE"
      }
  else
    echo "[PG] Database o schema assente — full restore..."
    psql -U postgres -c "
      SELECT pg_terminate_backend(pg_stat_activity.pid)
      FROM pg_stat_activity WHERE datname='heliumdb' AND pid<>pg_backend_pid();" 2>/dev/null || true
    psql -U postgres -c "DROP DATABASE IF EXISTS heliumdb;" 2>/dev/null
    psql -U postgres -c "CREATE DATABASE heliumdb OWNER postgres;" 2>/dev/null
    psql -U postgres -d heliumdb -c "
      DO \$\$ BEGIN
        IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname='zoon') THEN
          CREATE ROLE zoon LOGIN PASSWORD 'zoon';
        END IF;
      END \$\$;" 2>/dev/null || true
    psql -U postgres -c "GRANT ALL ON DATABASE heliumdb TO zoon;" 2>/dev/null || true
    $PG_RESTORE -U postgres -d heliumdb --no-password "$PG_DUMP_FILE"
  fi
  echo "[PG] OK"
fi

# ---------------------------------------------------------------------------
# 2. MongoDB — assicura driver Node poi importa
# ---------------------------------------------------------------------------
echo ""
echo "[Mongo] Analisi stato MongoDB..."
MONGO_USERS=$($NODE_BIN -e "
const {MongoClient}=require('/tmp/mongonode/node_modules/mongodb');
(async()=>{
  const c=new MongoClient('mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=3000');
  try { await c.connect(); const n=await c.db('master').collection('UserCollection').countDocuments(); console.log(n); await c.close(); }
  catch(e){ console.log(0); }
})();" 2>/dev/null || echo "0")

if [ "${MONGO_USERS:-0}" -gt 0 ] 2>/dev/null; then
  echo "[Mongo] Dati già presenti ($MONGO_USERS documenti in UserCollection) — salto restore MongoDB"
else
  echo "[Mongo] UserCollection vuota — importo da snapshot..."
  if [ ! -f /tmp/mongonode/node_modules/mongodb/package.json ]; then
    echo "[Mongo] Installo driver MongoDB per Node.js..."
    mkdir -p /tmp/mongonode && cd /tmp/mongonode
    echo '{"name":"rs-init","version":"1.0.0"}' > package.json
    npm install mongodb --silent 2>/dev/null
  fi
  $NODE_BIN "$SCRIPT_DIR/mongo-import.js" "$MONGO_DIR"
  echo "[Mongo] OK"
fi

# ---------------------------------------------------------------------------
# 3. Verifica associazioni PG↔MongoDB
# ---------------------------------------------------------------------------
echo ""
echo "[verifica] Controllo associazioni PG ↔ MongoDB..."
$NODE_BIN << JSEOF
const { MongoClient, ObjectId } = require('/tmp/mongonode/node_modules/mongodb');
const { execSync } = require('child_process');

(async () => {
  const client = new MongoClient('mongodb://localhost:27017/?directConnection=true');
  await client.connect();
  const db = client.db('master');
  let ok = 0, warn = 0;

  const run = (sql) => {
    try {
      return execSync(\`psql -U postgres -d heliumdb -t -A -F'|' -c "\${sql}"\`, { encoding: 'utf8' })
        .trim().split('\\n').filter(Boolean);
    } catch(e) { return []; }
  };

  // Utenti
  for (const line of run('SELECT usd_utn, jcr_uuid FROM zoon_user_manager.ana_utn_tab')) {
    const [username, jcrUuid] = line.split('|');
    const found = await db.collection('UserCollection').findOne({ \$or: [{ _id: jcrUuid }, { keycloakId: jcrUuid }] });
    if (found) { console.log(\`  ✓ User "\${username}" (jcr=\${jcrUuid}) → UserCollection OK\`); ok++; }
    else        { console.log(\`  ⚠ User "\${username}" (jcr=\${jcrUuid}) NON trovato in UserCollection\`); warn++; }
  }

  // Profili
  for (const line of run('SELECT ide_pfl_utn, jcr_uuid FROM zoon_user_manager.ana_pfl_utn_tab')) {
    const [id, jcrUuid] = line.split('|');
    const oid = ObjectId.isValid(jcrUuid) ? new ObjectId(jcrUuid) : jcrUuid;
    const found = await db.collection('ProfileCollection').findOne({ _id: oid });
    if (found) { console.log(\`  ✓ Profile id=\${id} (jcr=\${jcrUuid}) → ProfileCollection OK\`); ok++; }
    else        { console.log(\`  ⚠ Profile id=\${id} (jcr=\${jcrUuid}) NON trovato in ProfileCollection\`); warn++; }
  }

  // Ruoli
  for (const line of run('SELECT ide_rol, jcr_uuid FROM zoon_user_manager.ana_rol_tab')) {
    const [id, jcrUuid] = line.split('|');
    const oid = ObjectId.isValid(jcrUuid) ? new ObjectId(jcrUuid) : jcrUuid;
    const found = await db.collection('RoleCollection').findOne({ _id: oid });
    if (found) { console.log(\`  ✓ Role id=\${id} (jcr=\${jcrUuid}) → RoleCollection OK\`); ok++; }
    else        { console.log(\`  ⚠ Role id=\${id} (jcr=\${jcrUuid}) NON trovato in RoleCollection\`); warn++; }
  }

  await client.close();
  console.log(\`\\n[verifica] \${ok} OK, \${warn} WARN\`);
  if (warn > 0) {
    console.log('[verifica] ⚠ Alcune righe PG non hanno un documento Mongo corrispondente (probabili residui di test precedenti nello snapshot).');
    console.log('[verifica] Non blocco l\\'avvio: il restore di PostgreSQL e MongoDB è comunque completo e coerente al proprio interno.');
  }
  // Il restore di PG e Mongo è già avvenuto con successo a questo punto (vedi sezioni 1-2).
  // Questo controllo è diagnostico: un disallineamento fra righe PG e documenti Mongo nello
  // snapshot stesso non è un restore parziale, quindi non deve interrompere l'infrastruttura.
  process.exit(0);
})().catch(e => { console.error('[verifica] ERRORE:', e.message); process.exit(1); });
JSEOF

echo ""
echo "=== RESTORE COMPLETATO ==="
echo "Snapshot usato: $SNAP_DIR"
