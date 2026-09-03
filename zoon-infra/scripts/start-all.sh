#!/bin/bash
# =============================================================================
# start-all.sh — Avvia tutti i microservizi Zoon SENZA ricompilare
# Uso: bash zoon-infra/scripts/start-all.sh [--wait]
#      --wait  : aspetta che ogni servizio risponda prima di proseguire
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE="${WORKSPACE:-/home/runner/workspace}"
LOG_DIR="/tmp/zoon-logs"
CONF="$SCRIPT_DIR/../config/services.conf"

source "$SCRIPT_DIR/../config/env.conf" 2>/dev/null || true

WAIT_MODE=false
[[ "${1:-}" == "--wait" ]] && WAIT_MODE=true

mkdir -p "$LOG_DIR"

# --------------------------------------------------------------------------
# Funzione: avvia un singolo servizio
# --------------------------------------------------------------------------
start_service() {
  local name="$1" port="$2" jar_rel="$3" extra_env="$4"
  local jar="$WORKSPACE/$jar_rel"
  local log="$LOG_DIR/${name}.log"

  # Controlla se già in esecuzione su quella porta
  if lsof -i ":$port" -sTCP:LISTEN -t >/dev/null 2>&1; then
    echo "[SKIP] $name già in ascolto su :$port"
    return 0
  fi

  if [[ ! -f "$jar" ]]; then
    echo "[ERROR] JAR non trovato: $jar"
    return 1
  fi

  # Seleziona java (JDK24 per zoon-engine, default per gli altri)
  local java_bin="java"
  if [[ "$name" == "zoon-engine" ]]; then
    java_bin="${JAVA_HOME_JDK24}/bin/java"
  fi

  # Costruisce env aggiuntive
  local env_prefix="SERVER_PORT=$port"
  for kv in $extra_env; do
    env_prefix="$kv $env_prefix"
  done

  echo "[START] $name  porta=$port  log=$log"
  env $env_prefix \
    "$java_bin" -Dserver.address=127.0.0.1 -jar "$jar" \
    >> "$log" 2>&1 &

  echo $! > "$LOG_DIR/${name}.pid"
  echo "[PID]  $name → $(cat "$LOG_DIR/${name}.pid")"

  if $WAIT_MODE; then
    wait_for_port "$name" "$port"
  fi
}

# --------------------------------------------------------------------------
# Funzione: attende che una porta sia in ascolto (max 90s)
# --------------------------------------------------------------------------
wait_for_port() {
  local name="$1" port="$2"
  local attempts=0 max=45
  printf "[WAIT] %-25s porta :%-5s " "$name" "$port"
  while ! lsof -i ":$port" -sTCP:LISTEN -t >/dev/null 2>&1; do
    sleep 2
    printf "."
    (( attempts++ ))
    if (( attempts >= max )); then
      echo " TIMEOUT"
      return 1
    fi
  done
  echo " UP"
}

# --------------------------------------------------------------------------
# Legge services.conf e avvia in ordine
# --------------------------------------------------------------------------
echo "=== ZOON start-all $(date '+%Y-%m-%d %H:%M:%S') ==="
echo ""

while IFS='|' read -r name port jar extra || [[ -n "$name" ]]; do
  # Salta righe vuote e commenti
  [[ -z "$name" || "$name" =~ ^# ]] && continue
  start_service "$name" "$port" "$jar" "${extra:-}"
done < <(grep -v '^#' "$CONF" | grep -v '^[[:space:]]*$')

if $WAIT_MODE && [[ "${SEED_TAG_ENTITY:-true}" != "false" ]]; then
  echo ""
  echo "=== Seed entità tag tramite API amministrative ==="
  node "$SCRIPT_DIR/seed-tag-entity.js"
fi

echo ""
echo "=== Avvio completato. Usa 'bash zoon-infra/scripts/status.sh' per verificare ==="
