#!/bin/bash
# =============================================================================
# init-mongo.sh — Wrapper per inizializzare MongoDB ZoonEngine
# Uso: bash zoon-infra/db/mongodb/init-mongo.sh [--drop]
#      --drop: elimina e ricrea le collection (DISTRUTTIVO)
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Setup Node.js con driver mongodb
NODE_DIR=/tmp/mongonode
mkdir -p "$NODE_DIR"

if [ ! -f "$NODE_DIR/node_modules/mongodb/package.json" ]; then
  echo "[mongo-init] Installazione driver mongodb per Node.js..."
  cd "$NODE_DIR"
  echo '{"name":"mongo-init","version":"1.0.0"}' > package.json
  npm install mongodb --silent 2>/dev/null
  echo "[mongo-init] Driver installato"
fi

echo "[mongo-init] Avvio inizializzazione ZoonEngine..."
cd "$NODE_DIR"

# Copia lo script nella directory di lavoro
cp "$SCRIPT_DIR/init-zoongine.js" "$NODE_DIR/init-zoongine.js"

# Esegui
node init-zoongine.js "$@"
