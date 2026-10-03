#!/usr/bin/env bash
# Build: log-manager (JDK 11)
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build log-manager ==="
cd "$WORKSPACE/log-manager"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean package -DskipTests -q
echo "[OK] target/log-manager-1.6.0.jar"
