#!/usr/bin/env bash
# Build: Admin UI — sinergia-admin-ui (Angular 19)
# Output in sinergia-admin-ui/dist/
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build Admin UI (Angular 19) ==="
cd "$WORKSPACE/sinergia-admin-ui"
if [ ! -d node_modules ]; then
  echo "[npm install]"
  npm install --legacy-peer-deps
fi
npm run build
echo "[OK] dist/  pronta"
echo ""
echo "Per avviare in modalità sviluppo (con hot-reload):"
echo "  cd $WORKSPACE/sinergia-admin-ui"
echo "  npx ng serve --host 0.0.0.0 --port 5000 --disable-host-check --proxy-config proxy.conf.json"
