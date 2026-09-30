#!/usr/bin/env bash
# Build + install: KJAR zoon-workflows per il KIE Server (JDK 11)
# Necessario per deployare il container dei processi BPMN su WildFly.
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/env.local.sh"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"
echo "=== Build KJAR zoon-workflows ==="
cd "$WORKSPACE/zoon-infra/kie/zoon-kjar"
JAVA_HOME="$JAVA11_HOME" "$MVN" clean install -DskipTests -q
echo "[OK] zoon-workflows-1.0.0.jar installato in ~/.m2"
