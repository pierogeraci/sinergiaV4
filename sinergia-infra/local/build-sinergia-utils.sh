#!/usr/bin/env bash
# Build + install: sinergia-utils nel repo Maven locale (JDK 11)
# Da eseguire prima degli altri moduli se sinergia-utils è stato modificato.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build + install sinergia-utils ==="
if [ ! -d "$WORKSPACE/sinergia-utils" ]; then
  echo "[SKIP] sinergia-utils non trovato in $WORKSPACE/sinergia-utils"
  exit 0
fi
cd "$WORKSPACE/sinergia-utils"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean install -DskipTests -q
echo "[OK] sinergia-utils installato in ~/.m2"
