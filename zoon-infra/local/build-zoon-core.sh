#!/usr/bin/env bash
# Build: zoon-core (JDK 11)
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build zoon-core ==="
cd "$WORKSPACE/zoon-core"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean package -DskipTests -q
echo "[OK] target/sinergia-core-1.9.1.jar"
