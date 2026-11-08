#!/usr/bin/env bash
# Build: Client UI — sinergia-client-ui (Angular 17)
# Output in sinergia-client-ui/dist/
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build Client UI (Angular 17) ==="
if [ ! -d "$WORKSPACE/sinergia-client-ui" ]; then
  echo "[SKIP] sinergia-client-ui non trovato"
  exit 0
fi
cd "$WORKSPACE/sinergia-client-ui"
if [ ! -d node_modules ]; then
  echo "[npm install]"
  npm install --legacy-peer-deps
fi
npm run build
echo "[OK] dist/  pronta"
