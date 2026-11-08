#!/usr/bin/env bash
# Build: sinergia-core (JDK 11)
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build sinergia-core ==="
cd "$WORKSPACE/sinergia-core"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean package -DskipTests -q
echo "[OK] target/sinergia-core-1.9.1.jar"
