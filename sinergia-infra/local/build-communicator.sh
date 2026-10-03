#!/usr/bin/env bash
# Build: communicator (JDK 11)
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build communicator ==="
cd "$WORKSPACE/communicator"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean package -DskipTests -q
echo "[OK] target/communicator-1.7.0.jar"
