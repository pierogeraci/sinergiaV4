#!/usr/bin/env bash
# =============================================================================
# stop-local.sh — Ferma tutti i microservizi Sinergia avviati in locale
#
# Uso:
#   bash sinergia-infra/local/stop-local.sh [--service <nome>] [--kill]
#
#   --service <nome>  Ferma solo il servizio indicato
#   --kill            Usa SIGKILL invece di SIGTERM (forzato)
#   --all             Ferma anche MongoDB e WildFly
# =============================================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR=/tmp/sinergia-logs
ONLY_SERVICE=""
FORCE_KILL=false
STOP_INFRA=false

while [[ $# -gt 0 ]]; do
  case "$1" in
    --service) ONLY_SERVICE="$2"; shift 2 ;;
    --kill)    FORCE_KILL=true; shift ;;
    --all)     STOP_INFRA=true; shift ;;
    *) shift ;;
  esac
done

SIG="TERM"
$FORCE_KILL && SIG="KILL"

stop_by_pid() {
  local name="$1" pid_file="$LOG_DIR/${name}.pid"
  if [ -f "$pid_file" ]; then
    local pid
    pid=$(cat "$pid_file")
    if kill -0 "$pid" 2>/dev/null; then
      kill -"$SIG" "$pid" && echo "  [STOP] $name (PID=$pid)"
    else
      echo "  [SKIP] $name non in esecuzione"
    fi
    rm -f "$pid_file"
  else
    echo "  [SKIP] $name (nessun PID salvato)"
  fi
}

stop_by_pattern() {
  local name="$1" pattern="$2"
  local pids
  pids=$(pgrep -f "$pattern" 2>/dev/null || true)
  if [ -n "$pids" ]; then
    echo "$pids" | xargs kill -"$SIG" 2>/dev/null && echo "  [STOP] $name"
  else
    echo "  [SKIP] $name non in esecuzione"
  fi
}

echo "=== SINERGIA Stop $(date '+%Y-%m-%d %H:%M:%S') ==="

SERVICES=(log-manager communicator sinergia-configurator sinergia-entity
           sinergia-user-manager sinergia-client sinergia-core sinergia-api sinergia-engine)

if [ -n "$ONLY_SERVICE" ]; then
  stop_by_pid "$ONLY_SERVICE"
else
  for svc in "${SERVICES[@]}"; do
    stop_by_pid "$svc"
  done

  # Admin UI (ng serve)
  stop_by_pattern "admin-ui" "ng serve.*5000" 2>/dev/null || true

  if $STOP_INFRA; then
    echo ""
    echo "── Infrastruttura ────────────────────────────────────"
    stop_by_pattern "WildFly" "standalone"
    stop_by_pattern "MongoDB" "mongod"
  fi
fi

echo ""
echo "=== Stop completato ==="
