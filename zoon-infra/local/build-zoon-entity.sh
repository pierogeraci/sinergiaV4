#!/usr/bin/env bash
# Build: zoon-entity (JDK 11)
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build zoon-entity ==="
cd "$WORKSPACE/zoon-entity"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean package -DskipTests -q
echo "[OK] target/sinergia-entity-1.8.1.jar"
