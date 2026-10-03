#!/usr/bin/env bash
# Build: sinergia-engine (JDK 24 — unico servizio che richiede Java 24)
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build sinergia-engine (JDK 24) ==="
cd "$WORKSPACE/sinergia-engine"
JAVA_HOME="$JAVA24_HOME" "$MVN" clean package -DskipTests -q
JAR=$(ls target/sinergia-engine-*.jar 2>/dev/null | head -1)
echo "[OK] $JAR"
