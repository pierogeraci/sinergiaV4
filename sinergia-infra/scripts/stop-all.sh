#!/bin/bash
# =============================================================================
# stop-all.sh — Ferma tutti i microservizi Sinergia
# Uso: bash sinergia-infra/scripts/stop-all.sh [--force]
#      --force : usa SIGKILL invece di SIGTERM
# =============================================================================

LOG_DIR="/tmp/sinergia-logs"
SIGNAL="TERM"
[[ "${1:-}" == "--force" ]] && SIGNAL="KILL"

echo "=== SINERGIA stop-all $(date '+%Y-%m-%d %H:%M:%S') (SIG$SIGNAL) ==="

# Ferma via file PID
for pid_file in "$LOG_DIR"/*.pid; do
  [[ -f "$pid_file" ]] || continue
  svc=$(basename "$pid_file" .pid)
  pid=$(cat "$pid_file")
  if kill -0 "$pid" 2>/dev/null; then
    kill -"$SIGNAL" "$pid" 2>/dev/null && echo "[STOP] $svc (PID=$pid)"
  else
    echo "[SKIP] $svc (PID=$pid non attivo)"
  fi
  rm -f "$pid_file"
done

# Cleanup extra: ferma qualsiasi java che ascolta sulle porte note
for port in 8080 8082 8083 8084 8085 8087 8088 8090 8099; do
  pid=$(lsof -i ":$port" -sTCP:LISTEN -t 2>/dev/null | head -1)
  if [[ -n "$pid" ]]; then
    echo "[KILL] processo su :$port PID=$pid"
    kill -"$SIGNAL" "$pid" 2>/dev/null || true
  fi
done

echo "=== Stop completato ==="
