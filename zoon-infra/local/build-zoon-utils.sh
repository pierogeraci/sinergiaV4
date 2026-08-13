#!/usr/bin/env bash
# Build + install: zoon-utils nel repo Maven locale (JDK 11)
# Da eseguire prima degli altri moduli se zoon-utils è stato modificato.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build + install zoon-utils ==="
if [ ! -d "$WORKSPACE/zoon-utils" ]; then
  echo "[SKIP] zoon-utils non trovato in $WORKSPACE/zoon-utils"
  exit 0
fi
cd "$WORKSPACE/zoon-utils"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean install -DskipTests -q
echo "[OK] zoon-utils installato in ~/.m2"
