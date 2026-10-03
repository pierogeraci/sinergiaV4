#!/usr/bin/env bash
# =============================================================================
# start-local.sh — Avvia tutti i microservizi Sinergia in locale (background)
#
# Uso:
#   bash sinergia-infra/local/start-local.sh [--service <nome>]
#
#   --service <nome>  Avvia solo il servizio indicato
#   --no-infra        Non avviare MongoDB/KIE (utile se già avviati)
#   --tail <nome>     Dopo l'avvio segui il log del servizio indicato
#
# I log vengono scritti in /tmp/sinergia-logs/<servizio>.log
#
# Prerequisiti:
#   - JAR già compilati (eseguire build-all.sh prima)
#   - MongoDB con Replica Set rs0 attivo
#   - PostgreSQL attivo
#   - WildFly/KIE Server installato (install-wildfly.sh)
# =============================================================================

set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
WORKSPACE="$(cd "$SCRIPT_DIR/../.." && pwd)"

# Carica env
source "$SCRIPT_DIR/env.local.sh"
source "$SCRIPT_DIR/../scripts/require-new-runtime.sh"

LOG_DIR=/tmp/sinergia-logs
mkdir -p "$LOG_DIR"

# --- Opzioni ---
ONLY_SERVICE=""
START_INFRA=true
TAIL_SERVICE=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    --service)  ONLY_SERVICE="$2"; shift 2 ;;
    --no-infra) START_INFRA=false; shift ;;
    --tail)     TAIL_SERVICE="$2"; shift 2 ;;
    *) echo "[WARN] Argomento sconosciuto: $1"; shift ;;
  esac
done

# --- Utility ---
is_running() {
  pgrep -f "$1" >/dev/null 2>&1
}

wait_for_http() {
  local url="$1" label="$2" max="${3:-60}"
  echo -n "  Attendo $label"
  for i in $(seq 1 "$max"); do
    if curl -s -o /dev/null -w '%{http_code}' "$url" 2>/dev/null | grep -qE "^2|^3"; then
      echo " ✔"
      return 0
    fi
    echo -n "."
    sleep 2
  done
  echo " ✗ (timeout)"
  return 1
}

start_service() {
  local name="$1" port="$2" jar="$3" log="$LOG_DIR/${name}.log"
  shift 3
  local env_vars=("$@")

  if lsof -i ":$port" -sTCP:LISTEN -t >/dev/null 2>&1; then
    echo "  [SKIP] $name già in ascolto su :$port"
    return 0
  fi

  echo "  [START] $name → :$port (log: $log)"
  env "${env_vars[@]}" \
    "${JAVA11_HOME}/bin/java" -Dserver.address=127.0.0.1 -jar "$jar" \
    >> "$log" 2>&1 &
  echo $! > "$LOG_DIR/${name}.pid"
  echo "    PID=$(cat "$LOG_DIR/${name}.pid")"
}

start_service_j24() {
  local name="$1" port="$2" jar="$3" log="$LOG_DIR/${name}.log"
  shift 3
  local env_vars=("$@")

  if lsof -i ":$port" -sTCP:LISTEN -t >/dev/null 2>&1; then
    echo "  [SKIP] $name già in ascolto su :$port"
    return 0
  fi

  echo "  [START] $name → :$port (log: $log)"
  env "${env_vars[@]}" \
    "${JAVA24_HOME}/bin/java" -Dserver.address=127.0.0.1 -jar "$jar" \
    >> "$log" 2>&1 &
  echo $! > "$LOG_DIR/${name}.pid"
  echo "    PID=$(cat "$LOG_DIR/${name}.pid")"
}

echo "=== SINERGIA Start $(date '+%Y-%m-%d %H:%M:%S') ==="

# ============================================================
# INFRASTRUTTURA: MongoDB + KIE Server
# ============================================================
start_infra() {
  : "${SINERGIA_INFRA_START_SCRIPT:?Provide a launcher for the new infrastructure, or use --no-infra}"
  bash "$SINERGIA_INFRA_START_SCRIPT"
}

# ============================================================
# MICROSERVIZI — funzione per avviare il singolo servizio
# ============================================================
do_start() {
  local svc="$1"
  echo ""
  echo "── $svc ──────────────────────────────────────────────"

  case "$svc" in

    log-manager)
      start_service "log-manager" 8080 \
        "$WORKSPACE/log-manager/target/log-manager-1.6.0.jar" \
        "SERVER_PORT=8080" "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "CORS_URL=$CORS_URL"
      ;;

    communicator)
      start_service "communicator" 8099 \
        "$WORKSPACE/communicator/target/communicator-1.7.0.jar" \
        "SERVER_PORT=8099" "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_LOG_SYSMANAGER_URL=$MICROSERVICE_LOG_SYSMANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    sinergia-configurator)
      start_service "sinergia-configurator" 8087 \
        "$WORKSPACE/sinergia-configurator/target/sinergia-configurator-1.9.0.jar" \
        "SERVER_PORT=8087" "AUTH_MODE=$AUTH_MODE" \
        "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_LOG_SYSMANAGER_URL=$MICROSERVICE_LOG_SYSMANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    sinergia-entity)
      start_service "sinergia-entity" 8084 \
        "$WORKSPACE/sinergia-entity/target/sinergia-entity-1.8.1.jar" \
        "SERVER_PORT=8084" "AUTH_MODE=$AUTH_MODE" \
        "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_LOG_MANAGER_URL=$MICROSERVICE_LOG_MANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    sinergia-user-manager)
      start_service "sinergia-user-manager" 8082 \
        "$WORKSPACE/sinergia-user-manager/target/sinergia-user-manager-1.10.0-SNAPSHOT.jar" \
        "SERVER_PORT=8082" "AUTH_MODE=$AUTH_MODE" \
        "POSTGRES_URI=$POSTGRES_URI" "POSTGRES_USER=$PGUSER" "POSTGRES_PWD=$PGPASSWORD" \
        "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_LOG_SYSMANAGER_URL=$MICROSERVICE_LOG_SYSMANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    sinergia-client)
      start_service "sinergia-client" 8083 \
        "$WORKSPACE/sinergia-client/target/sinergia-client-1.9.1.jar" \
        "SERVER_PORT=8083" "AUTH_MODE=$AUTH_MODE" \
        "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_CORE_URL=$MICROSERVICE_CORE_URL" \
        "MICROSERVICE_LOG_SYSMANAGER_URL=$MICROSERVICE_LOG_SYSMANAGER_URL" \
        "MICROSERVICE_USER_MANAGER_URL=$MICROSERVICE_USER_MANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    sinergia-core)
      start_service "sinergia-core" 8088 \
        "$WORKSPACE/sinergia-core/target/sinergia-core-1.9.1.jar" \
        "SERVER_PORT=8088" "AUTH_MODE=$AUTH_MODE" \
        "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_CONFIGURATOR_URL=$MICROSERVICE_CONFIGURATOR_URL" \
        "MICROSERVICE_ENTITY_URL=$MICROSERVICE_ENTITY_URL" \
        "MICROSERVICE_USER_MANAGER_URL=$MICROSERVICE_USER_MANAGER_URL" \
        "MICROSERVICE_COMMUNICATOR_URL=$MICROSERVICE_COMMUNICATOR_URL" \
        "MICROSERVICE_LOG_MANAGER_URL=$MICROSERVICE_LOG_MANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    sinergia-api)
      start_service "sinergia-api" 8090 \
        "$WORKSPACE/sinergia-api/target/sinergia-api-1.9.0.jar" \
        "SERVER_PORT=8090" "PORT=8090" "AUTH_MODE=$AUTH_MODE" \
        "MICROSERVICE_CORE_URL=$MICROSERVICE_CORE_URL" \
        "MICROSERVICE_LOG_SYSMANAGER_URL=$MICROSERVICE_LOG_SYSMANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    sinergia-engine)
      start_service_j24 "sinergia-engine" 8085 \
        "$WORKSPACE/sinergia-engine/target/sinergia-engine-"*".jar" \
        "SERVER_PORT=8085" "AUTH_MODE=$AUTH_MODE" \
        "SPRING_DATA_MONGODB_URI=$SPRING_DATA_MONGODB_URI" \
        "KEYCLOAK_ISSUER_URI=$KEYCLOAK_ISSUER_URI" \
        "KEYCLOAK_REALM=$KEYCLOAK_REALM" \
        "KEYCLOAK_SERVER_URL=$KEYCLOAK_SERVER_URL" \
        "KIE_SERVER_HOST=$KIE_SERVER_HOST" \
        "KIE_SERVER_PORT=$KIE_SERVER_PORT" \
        "KIE_SERVER_USER=$KIE_SERVER_USER" \
        "KIE_SERVER_PASSWORD=$KIE_SERVER_PASSWORD" \
        "BUSINESS_CENTRAL_URL=$BUSINESS_CENTRAL_URL" \
        "MICROSERVICE_CORE_URL=$MICROSERVICE_CORE_URL" \
        "MICROSERVICE_ENTITY_URL=$MICROSERVICE_ENTITY_URL" \
        "MICROSERVICE_USER_MANAGER_URL=$MICROSERVICE_USER_MANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    admin-ui)
      if lsof -i :5000 -sTCP:LISTEN -t >/dev/null 2>&1; then
        echo "  [SKIP] Admin UI già in ascolto su :5000"
      else
        echo "  [START] Admin UI (ng serve) su :5000"
        (cd "$WORKSPACE/sinergia-admin-ui" && \
          ./node_modules/.bin/ng serve --host 0.0.0.0 --port 5000 \
            --disable-host-check --proxy-config proxy.conf.json \
          >> "$LOG_DIR/admin-ui.log" 2>&1 &)
        echo "    PID=$!"
      fi
      ;;

    *)
      echo "  [ERR] Servizio sconosciuto: $svc"
      return 1 ;;
  esac
}

# ============================================================
# Avvio
# ============================================================

if [ -n "$ONLY_SERVICE" ]; then
  do_start "$ONLY_SERVICE"
else
  # Avvio completo — rispetta le dipendenze inter-servizio
  if $START_INFRA; then
    start_infra
  fi

  # Strato 1: servizi base (nessuna dipendenza inter-servizio)
  do_start log-manager

  # Attendi log-manager (tutti gli altri vi scrivono i log)
  wait_for_http "http://localhost:8080/v3/api-docs" "log-manager" 30 || true

  # Strato 2: servizi autonomi
  do_start communicator
  do_start sinergia-configurator
  do_start sinergia-entity
  do_start sinergia-user-manager

  # Strato 3: client (dipende da user-manager)
  sleep 5
  do_start sinergia-client

  # Strato 4: core (dipende da configurator, entity, user-manager, communicator)
  wait_for_http "http://localhost:8082/v3/api-docs" "user-manager" 40 || true
  do_start sinergia-core

  # Strato 5: API gateway + Engine
  sleep 5
  do_start sinergia-api
  do_start sinergia-engine

  # Admin UI
  do_start admin-ui

  echo ""
  echo "=== Avvio completato ==="
  echo ""
  echo "  Admin UI    : http://localhost:5000"
  echo "  Log manager : http://localhost:8080/v3/api-docs"
  echo "  User manager: http://localhost:8082/v3/api-docs"
  echo "  Sinergia Client : http://localhost:8083/v3/api-docs"
  echo "  Sinergia Entity : http://localhost:8084/v3/api-docs"
  echo "  Sinergia Engine : http://localhost:8085/v3/api-docs"
  echo "  Configurator: http://localhost:8087/v3/api-docs"
  echo "  Sinergia Core   : http://localhost:8088/v3/api-docs"
  echo "  Sinergia API    : http://localhost:8090/v3/api-docs"
  echo "  Communicator: http://localhost:8099/v3/api-docs"
  echo "  KIE Server  : http://localhost:8180/kie-server/services/rest/server"
  echo ""
  echo "  Log in /tmp/sinergia-logs/   Credenziali default: admin / Test1234!"
fi

if [ -n "$TAIL_SERVICE" ]; then
  tail -f "$LOG_DIR/${TAIL_SERVICE}.log"
fi
