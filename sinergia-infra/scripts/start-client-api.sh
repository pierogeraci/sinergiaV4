#!/usr/bin/env bash
# Avvio di sinergia-client-api su Replit (porta 8091, solo 127.0.0.1).
# Lanciato in background dal workflow sinergia-api: il limite di 10 workflow è raggiunto.
# Un'istanza precedente rimasta orfana dopo un riavvio del workflow viene fermata prima di
# ricostruire, altrimenti la porta resterebbe occupata dal vecchio jar.
set -euo pipefail

ROOT=/home/runner/workspace
STATE_DIR="$ROOT/sinergia-infra/linux/cache/client-api"
PID_FILE="$STATE_DIR/client-api.pid"
mkdir -p "$STATE_DIR"
chmod 700 "$STATE_DIR"

# Richiesta dell'utente: sinergia-client-api è escluso dai riavvii standard dei servizi.
# Se è già in esecuzione non lo si ferma né lo si ricompila (il build sostituirebbe il jar in uso).
# Per riavviarlo davvero: SINERGIA_CLIENT_API_RESTART=1 bash sinergia-infra/scripts/start-client-api.sh
if [[ "${SINERGIA_CLIENT_API_RESTART:-0}" != "1" && -f "$PID_FILE" ]]; then
  running=$(cat "$PID_FILE" 2>/dev/null || true)
  if [[ -n "$running" ]] && tr '\0' ' ' < "/proc/$running/cmdline" 2>/dev/null | grep -q "sinergia-client-api-"; then
    echo "sinergia-client-api già in esecuzione (PID $running): escluso dal riavvio."
    exit 0
  fi
fi

if [[ -f "$PID_FILE" ]]; then
  old=$(cat "$PID_FILE" 2>/dev/null || true)
  if [[ -n "$old" ]] && tr '\0' ' ' < "/proc/$old/cmdline" 2>/dev/null | grep -q "sinergia-client-api-"; then
    kill "$old" 2>/dev/null || true
    for _ in $(seq 1 20); do kill -0 "$old" 2>/dev/null || break; sleep 1; done
  fi
  rm -f "$PID_FILE"
fi

source "$ROOT/sinergia-infra/scripts/require-new-runtime.sh"
cd "$ROOT/sinergia-client-api"
mvn -s "$ROOT/maven-settings.xml" clean package -DskipTests -q

# Registro chiavi fuori dal repository (cartella cache ignorata da git). Senza registro ogni
# richiesta riceve 503 INTEGRATION_REGISTRY_UNAVAILABLE: le chiavi si emettono con
# sinergia-client-api/scripts/integration-keys.py.
export CLIENT_API_INTEGRATIONS_REGISTRY_PATH="${CLIENT_API_INTEGRATIONS_REGISTRY_PATH:-$STATE_DIR/integrations.json}"
export API_INTEGRATIONS_PRIVATE_KEY_PATH="${API_INTEGRATIONS_PRIVATE_KEY_PATH:-$ROOT/sinergia-infra/config/local-jwt/private_pkcs8.pem}"
export SERVER_PORT=8091

java -Xmx768m -Dserver.address=127.0.0.1 -jar target/sinergia-client-api-1.0.0.jar &
echo $! > "$PID_FILE"
wait $!
