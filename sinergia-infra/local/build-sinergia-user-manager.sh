#!/usr/bin/env bash
# Build: sinergia-user-manager (JDK 11)
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build sinergia-user-manager ==="
cd "$WORKSPACE/sinergia-user-manager"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean package -DskipTests -q
echo "[OK] target/sinergia-user-manager-1.10.0-SNAPSHOT.jar"
