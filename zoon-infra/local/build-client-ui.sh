#!/usr/bin/env bash
# Build: Client UI — zoon-client-ui (Angular 17)
# Output in zoon-client-ui/dist/
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build Client UI (Angular 17) ==="
if [ ! -d "$WORKSPACE/zoon-client-ui" ]; then
  echo "[SKIP] zoon-client-ui non trovato"
  exit 0
fi
cd "$WORKSPACE/zoon-client-ui"
if [ ! -d node_modules ]; then
  echo "[npm install]"
  npm install --legacy-peer-deps
fi
npm run build
echo "[OK] dist/  pronta"
