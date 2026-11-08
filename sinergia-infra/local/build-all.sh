#!/usr/bin/env bash
# =============================================================================
# build-all.sh — Build di tutti i microservizi Sinergia + Admin UI
#
# Uso:
#   bash sinergia-infra/local/build-all.sh [opzioni]
#
# Opzioni:
#   --service <nome>   Builda solo il servizio indicato (es. --service sinergia-engine)
#   --skip-tests       Salta i test (default: salta già con -DskipTests)
#   --with-tests       Esegui i test durante la build
#   --skip-ui          Non builda le UI Angular
#   --clean            Forza clean prima della build
#   --parallel         Build Maven in parallelo (più veloce ma più RAM)
#
# Prerequisiti:
#   - JAVA11_HOME: JDK 11 per i microservizi legacy
#   - JAVA24_HOME: JDK 24 per sinergia-engine
#   - Maven nel PATH (mvn)
#   - Node.js + npm per le UI Angular
# =============================================================================

set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"

# --- Carica variabili d'ambiente se non già impostate ---
[ -z "${JAVA11_HOME:-}" ] && source "$SCRIPT_DIR/env.local.sh" 2>/dev/null || true

# --- Opzioni ---
ONLY_SERVICE=""
SKIP_TESTS="-DskipTests"
BUILD_UI=true
DO_CLEAN=false
PARALLEL_OPTS=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    --service)    ONLY_SERVICE="$2"; shift 2 ;;
    --with-tests) SKIP_TESTS=""; shift ;;
    --skip-tests) SKIP_TESTS="-DskipTests"; shift ;;
    --skip-ui)    BUILD_UI=false; shift ;;
    --clean)      DO_CLEAN=true; shift ;;
    --parallel)   PARALLEL_OPTS="-T 1C"; shift ;;
    *) echo "[WARN] Argomento sconosciuto: $1"; shift ;;
  esac
done

CLEAN_GOAL=""
$DO_CLEAN && CLEAN_GOAL="clean"

# --- Utility ---
ok()   { echo "  ✔ $1"; }
fail() { echo "  ✗ $1"; exit 1; }

build_java11() {
  local name="$1"
  echo ""
  echo "── Build: $name (JDK 11) ──────────────────────────"
  (
    cd "$WORKSPACE/$name"
    JAVA_HOME="$JAVA11_HOME" "$MVN" ${CLEAN_GOAL:-} package $SKIP_TESTS -q $PARALLEL_OPTS 2>&1
  ) && ok "$name" || fail "$name"
}

build_java24() {
  local name="$1"
  echo ""
  echo "── Build: $name (JDK 24) ──────────────────────────"
  (
    cd "$WORKSPACE/$name"
    JAVA_HOME="$JAVA24_HOME" "$MVN" ${CLEAN_GOAL:-} package $SKIP_TESTS -q $PARALLEL_OPTS 2>&1
  ) && ok "$name" || fail "$name"
}

build_kjar() {
  echo ""
  echo "── Build: sinergia-workflows KJAR (JDK 11) ────────────"
  (
    cd "$WORKSPACE/sinergia-infra/kie/sinergia-kjar"
    JAVA_HOME="$JAVA11_HOME" "$MVN" ${CLEAN_GOAL:-} install $SKIP_TESTS -q 2>&1
  ) && ok "sinergia-workflows kjar" || fail "sinergia-workflows kjar"
}

build_utils() {
  echo ""
  echo "── Build: sinergia-utils (JDK 11, install) ────────────"
  if [ -d "$WORKSPACE/sinergia-utils" ]; then
    (
      cd "$WORKSPACE/sinergia-utils"
      JAVA_HOME="$JAVA11_HOME" "$MVN" ${CLEAN_GOAL:-} install $SKIP_TESTS -q 2>&1
    ) && ok "sinergia-utils" || fail "sinergia-utils"
  else
    echo "  [SKIP] sinergia-utils non trovato (non è necessario se già nel repo Maven locale)"
  fi
}

build_admin_ui() {
  echo ""
  echo "── Build: sinergia-admin-ui (Angular) ─────────────────"
  (
    cd "$WORKSPACE/sinergia-admin-ui"
    npm install --legacy-peer-deps 2>/dev/null
    npm run build 2>&1
  ) && ok "sinergia-admin-ui" || fail "sinergia-admin-ui"
}

build_client_ui() {
  echo ""
  echo "── Build: sinergia-client-ui (Angular) ─────────────────"
  if [ -d "$WORKSPACE/sinergia-client-ui" ]; then
    (
      cd "$WORKSPACE/sinergia-client-ui"
      npm install --legacy-peer-deps 2>/dev/null
      npm run build 2>&1
    ) && ok "sinergia-client-ui" || fail "sinergia-client-ui"
  else
    echo "  [SKIP] sinergia-client-ui non trovato"
  fi
}

# ============================================================
# Mappa servizi (nome → funzione di build)
# ============================================================
echo "=== SINERGIA Build $(date '+%Y-%m-%d %H:%M:%S') ==="
echo "    JAVA11_HOME=$JAVA11_HOME"
echo "    JAVA24_HOME=$JAVA24_HOME"
echo "    SKIP_TESTS=${SKIP_TESTS:-<con test>}"

START=$(date +%s)

if [ -n "$ONLY_SERVICE" ]; then
  # Build singolo servizio
  case "$ONLY_SERVICE" in
    log-manager|communicator|sinergia-configurator|sinergia-entity|sinergia-client|sinergia-core|sinergia-api|sinergia-user-manager)
      build_java11 "$ONLY_SERVICE" ;;
    sinergia-engine)
      build_java24 "sinergia-engine" ;;
    sinergia-utils)
      build_utils ;;
    sinergia-kjar|kie|kjar)
      build_kjar ;;
    admin-ui|sinergia-admin-ui)
      build_admin_ui ;;
    client-ui|sinergia-client-ui)
      build_client_ui ;;
    *)
      echo "[ERR] Servizio sconosciuto: $ONLY_SERVICE"
      echo "      Valori validi: log-manager communicator sinergia-configurator"
      echo "                     sinergia-entity sinergia-client sinergia-core sinergia-api"
      echo "                     sinergia-user-manager sinergia-engine"
      echo "                     sinergia-utils kie admin-ui client-ui"
      exit 1 ;;
  esac
else
  # Build completa — ordine rispetta le dipendenze Maven
  build_utils
  build_java11 "log-manager"
  build_java11 "communicator"
  build_java11 "sinergia-configurator"
  build_java11 "sinergia-entity"
  build_java11 "sinergia-user-manager"
  build_java11 "sinergia-client"
  build_java11 "sinergia-core"
  build_java11 "sinergia-api"
  build_java24 "sinergia-engine"
  build_kjar
  if $BUILD_UI; then
    build_admin_ui
    build_client_ui
  fi
fi

END=$(date +%s)
echo ""
echo "=== Build completata in $((END - START)) secondi ==="
