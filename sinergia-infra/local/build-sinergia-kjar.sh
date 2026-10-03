#!/usr/bin/env bash
# Build + install: KJAR sinergia-workflows per il KIE Server (JDK 11)
# Necessario per deployare il container dei processi BPMN su WildFly.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build KJAR sinergia-workflows ==="
cd "$WORKSPACE/sinergia-infra/kie/sinergia-kjar"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean install -DskipTests -q
echo "[OK] sinergia-workflows-1.0.0.jar installato in ~/.m2"
