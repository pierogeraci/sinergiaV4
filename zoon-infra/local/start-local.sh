#!/usr/bin/env bash
# =============================================================================
# start-local.sh — Avvia tutti i microservizi Zoon in locale (background)
#
# Uso:
#   bash zoon-infra/local/start-local.sh [--service <nome>]
#
#   --service <nome>  Avvia solo il servizio indicato
#   --no-infra        Non avviare MongoDB/KIE (utile se già avviati)
#   --tail <nome>     Dopo l'avvio segui il log del servizio indicato
#
# I log vengono scritti in /tmp/zoon-logs/<servizio>.log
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

LOG_DIR=/tmp/zoon-logs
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

echo "=== ZOON Start $(date '+%Y-%m-%d %H:%M:%S') ==="

# ============================================================
# INFRASTRUTTURA: MongoDB + KIE Server
# ============================================================
start_infra() {
  echo ""
  echo "── Infrastruttura ────────────────────────────────────"

  # MongoDB
  if is_running "mongod"; then
    echo "  [SKIP] MongoDB già in esecuzione"
  else
    echo "  [START] MongoDB (rs0) su :27017"
    mongod --replSet rs0 --dbpath /tmp/zondb --bind_ip_all --port 27017 \
      --logpath "$LOG_DIR/mongod.log" --logappend --fork 2>/dev/null \
      || { mkdir -p /tmp/zondb; mongod --replSet rs0 --dbpath /tmp/zondb \
           --bind_ip_all --port 27017 --logpath "$LOG_DIR/mongod.log" --logappend & }
    sleep 3
  fi

  # Inizializza Replica Set (idempotente)
  echo "  RS check..."
  node -e "
const {MongoClient}=require('mongodb');
(async()=>{
  const c=new MongoClient('mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=5000');
  await c.connect();
  try {
    const s=await c.db('admin').command({replSetGetStatus:1});
    console.log('  RS già inizializzato: state=' + s.myState);
  } catch(e) {
    if(e.code===94){
      await c.db('admin').command({replSetInitiate:{_id:'rs0',members:[{_id:0,host:'localhost:27017'}]}});
      console.log('  RS inizializzato');
    } else throw e;
  }
  await c.close();
})().catch(e=>{console.error('  RS err:',e.message);process.exit(1)});" 2>/dev/null \
  || echo "  [WARN] Impossibile inizializzare RS — MongoDB forse non disponibile"

  # WildFly / KIE Server
  WF="$SERVICES_DIR/wildfly/wildfly-26.1.3.Final"
  SERVICES_DIR="${SERVICES_DIR:-/opt/zoon-services}"
  if is_running "standalone"; then
    echo "  [SKIP] KIE Server (WildFly) già in esecuzione"
  elif [ -f "$WF/bin/standalone.sh" ]; then
    echo "  [START] KIE Server su :8180 (log: $LOG_DIR/wildfly.log)"
    "$WF/bin/standalone.sh" -c standalone-full.xml -b 127.0.0.1 \
      -Djboss.http.port=8180 \
      "-Dorg.kie.server.id=kie-server" \
      "-Dorg.kie.server.user=${KIE_SERVER_USER}" \
      "-Dorg.kie.server.pwd=${KIE_SERVER_PASSWORD}" \
      "-Dorg.kie.server.location=http://localhost:8180/kie-server/services/rest/server" \
      "-Dorg.kie.server.bypass.auth.user=true" \
      >> "$LOG_DIR/wildfly.log" 2>&1 &
    echo "    PID=$!"
  else
    echo "  [WARN] WildFly non trovato in $WF — modulo Workflow non disponibile"
    echo "         Eseguire: bash zoon-infra/local/install-wildfly.sh"
  fi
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

    zoon-configurator)
      start_service "zoon-configurator" 8087 \
        "$WORKSPACE/zoon-configurator/target/zoon-configurator-1.9.0.jar" \
        "SERVER_PORT=8087" "AUTH_MODE=$AUTH_MODE" \
        "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_LOG_SYSMANAGER_URL=$MICROSERVICE_LOG_SYSMANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    zoon-entity)
      start_service "zoon-entity" 8084 \
        "$WORKSPACE/zoon-entity/target/zoon-entity-1.8.1.jar" \
        "SERVER_PORT=8084" "AUTH_MODE=$AUTH_MODE" \
        "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_LOG_MANAGER_URL=$MICROSERVICE_LOG_MANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    zoon-user-manager)
      start_service "zoon-user-manager" 8082 \
        "$WORKSPACE/zoon-user-manager/target/zoon-user-manager-1.10.0-SNAPSHOT.jar" \
        "SERVER_PORT=8082" "AUTH_MODE=$AUTH_MODE" \
        "POSTGRES_URI=$POSTGRES_URI" "POSTGRES_USER=$PGUSER" "POSTGRES_PWD=$PGPASSWORD" \
        "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_LOG_SYSMANAGER_URL=$MICROSERVICE_LOG_SYSMANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    zoon-client)
      start_service "zoon-client" 8083 \
        "$WORKSPACE/zoon-client/target/zoon-client-1.9.1.jar" \
        "SERVER_PORT=8083" "AUTH_MODE=$AUTH_MODE" \
        "PGHOST=$PGHOST" "PGPORT=$PGPORT" \
        "PGDATABASE=$PGDATABASE" "PGUSER=$PGUSER" "PGPASSWORD=$PGPASSWORD" \
        "MICROSERVICE_CORE_URL=$MICROSERVICE_CORE_URL" \
        "MICROSERVICE_LOG_SYSMANAGER_URL=$MICROSERVICE_LOG_SYSMANAGER_URL" \
        "MICROSERVICE_USER_MANAGER_URL=$MICROSERVICE_USER_MANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    zoon-core)
      start_service "zoon-core" 8088 \
        "$WORKSPACE/zoon-core/target/zoon-core-1.9.1.jar" \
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

    zoon-api)
      start_service "zoon-api" 8090 \
        "$WORKSPACE/zoon-api/target/zoon-api-1.9.0.jar" \
        "SERVER_PORT=8090" "PORT=8090" "AUTH_MODE=$AUTH_MODE" \
        "MICROSERVICE_CORE_URL=$MICROSERVICE_CORE_URL" \
        "MICROSERVICE_LOG_SYSMANAGER_URL=$MICROSERVICE_LOG_SYSMANAGER_URL" \
        "CORS_URL=$CORS_URL"
      ;;

    zoon-engine)
      start_service_j24 "zoon-engine" 8085 \
        "$WORKSPACE/zoon-engine/target/zoon-engine-"*".jar" \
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
        (cd "$WORKSPACE/zoon-admin-ui" && \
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
  do_start zoon-configurator
  do_start zoon-entity
  do_start zoon-user-manager

  # Strato 3: client (dipende da user-manager)
  sleep 5
  do_start zoon-client

  # Strato 4: core (dipende da configurator, entity, user-manager, communicator)
  wait_for_http "http://localhost:8082/v3/api-docs" "user-manager" 40 || true
  do_start zoon-core

  # Strato 5: API gateway + Engine
  sleep 5
  do_start zoon-api
  do_start zoon-engine

  if [[ "${SEED_TAG_ENTITY:-true}" != "false" ]]; then
    echo ""
    echo "── Seed entità tag ────────────────────────────────────"
    (
      node "$WORKSPACE/zoon-infra/scripts/seed-tag-entity.js" \
        > "$LOG_DIR/tag-seed.log" 2>&1
    ) &
    echo "    Seed avviato in background (log: $LOG_DIR/tag-seed.log)"
  fi

  # Admin UI
  do_start admin-ui

  echo ""
  echo "=== Avvio completato ==="
  echo ""
  echo "  Admin UI    : http://localhost:5000"
  echo "  Log manager : http://localhost:8080/v3/api-docs"
  echo "  User manager: http://localhost:8082/v3/api-docs"
  echo "  Zoon Client : http://localhost:8083/v3/api-docs"
  echo "  Zoon Entity : http://localhost:8084/v3/api-docs"
  echo "  Zoon Engine : http://localhost:8085/v3/api-docs"
  echo "  Configurator: http://localhost:8087/v3/api-docs"
  echo "  Zoon Core   : http://localhost:8088/v3/api-docs"
  echo "  Zoon API    : http://localhost:8090/v3/api-docs"
  echo "  Communicator: http://localhost:8099/v3/api-docs"
  echo "  KIE Server  : http://localhost:8180/kie-server/services/rest/server"
  echo ""
  echo "  Log in /tmp/zoon-logs/   Credenziali default: admin / Test1234!"
fi

if [ -n "$TAIL_SERVICE" ]; then
  tail -f "$LOG_DIR/${TAIL_SERVICE}.log"
fi
