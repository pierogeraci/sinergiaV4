#!/bin/bash
# =============================================================================
# restart-service.sh — Riavvia un singolo microservizio senza ricompilare
# Uso: bash sinergia-infra/scripts/restart-service.sh <nome-servizio>
# Es.: bash sinergia-infra/scripts/restart-service.sh sinergia-core
# =============================================================================

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE="${WORKSPACE:-/home/runner/workspace}"
LOG_DIR="/tmp/sinergia-logs"
CONF="$SCRIPT_DIR/../config/services.conf"

source "$SCRIPT_DIR/require-new-runtime.sh"

SERVICE="${1:-}"
if [[ -z "$SERVICE" ]]; then
  echo "Uso: $0 <nome-servizio>"
  echo ""
  echo "Servizi disponibili:"
  grep -v '^#' "$CONF" | grep -v '^[[:space:]]*$' | cut -d'|' -f1 | sed 's/^/  /'
  exit 1
fi

# Trova la riga in services.conf
row=$(grep -v '^#' "$CONF" | grep "^${SERVICE}|" | head -1)
if [[ -z "$row" ]]; then
  echo "Errore: servizio '$SERVICE' non trovato in services.conf"
  exit 1
fi

IFS='|' read -r name port jar extra <<< "$row"
jar_path="$WORKSPACE/$jar"
log="$LOG_DIR/${name}.log"
pid_file="$LOG_DIR/${name}.pid"

echo "=== Restart $name (porta :$port) ==="

# ---- Ferma il processo esistente ----
if [[ -f "$pid_file" ]]; then
  old_pid=$(cat "$pid_file")
  if kill -0 "$old_pid" 2>/dev/null; then
    echo "[STOP] PID=$old_pid"
    kill -TERM "$old_pid" 2>/dev/null
    sleep 3
    kill -0 "$old_pid" 2>/dev/null && kill -KILL "$old_pid" 2>/dev/null || true
  fi
  rm -f "$pid_file"
fi

# Cerca altri processi sulla stessa porta
existing=$(lsof -i ":$port" -sTCP:LISTEN -t 2>/dev/null | head -1)
if [[ -n "$existing" ]]; then
  echo "[STOP] processo extra su :$port PID=$existing"
  kill -TERM "$existing" 2>/dev/null
  sleep 2
fi

# ---- Verifica JAR ----
if [[ ! -f "$jar_path" ]]; then
  echo "[ERROR] JAR non trovato: $jar_path"
  echo "        Esegui prima la compilazione con: cd $WORKSPACE/$(dirname $jar) && mvn clean package -DskipTests"
  exit 1
fi

# ---- Avvia ----
java_bin="java"
[[ "$name" == "sinergia-engine" ]] && java_bin="${JAVA_HOME_JDK24}/bin/java"

env_prefix="SERVER_PORT=$port"
for kv in ${extra:-}; do
  env_prefix="$kv $env_prefix"
done

# Ruota il log (mantieni gli ultimi 500 righe)
if [[ -f "$log" ]]; then
  tail -500 "$log" > "${log}.bak" && mv "${log}.bak" "$log"
fi

echo "[START] $name → $jar_path"
echo "[LOG]   $log"
env $env_prefix \
  "$java_bin" -Dserver.address=127.0.0.1 -jar "$jar_path" \
  >> "$log" 2>&1 &

new_pid=$!
echo $new_pid > "$pid_file"
echo "[PID]   $new_pid"

# Attendi avvio (max 90s)
echo -n "[WAIT] "
for i in $(seq 1 45); do
  sleep 2
  if lsof -i ":$port" -sTCP:LISTEN -t >/dev/null 2>&1; then
    echo " UP ✅"
    break
  fi
  printf "."
  if (( i == 45 )); then
    echo " TIMEOUT ⚠"
    echo "Controlla il log: tail -50 $log"
  fi
done
