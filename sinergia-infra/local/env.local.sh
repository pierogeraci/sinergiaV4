#!/usr/bin/env bash
# =============================================================================
# env.local.sh — Variabili d'ambiente per esecuzione locale di Sinergia
#
# Uso: source sinergia-infra/local/env.local.sh
#      oppure: . sinergia-infra/local/env.local.sh
# =============================================================================

# --------------------------------------------------------------------------
# Directory radice del progetto (modifica se non coincide con la tua checkout)
# --------------------------------------------------------------------------
export SINERGIA_ROOT="${SINERGIA_ROOT:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)}"

# --------------------------------------------------------------------------
# Java — percorsi alle JDK
# JDK 11: usato da tutti i microservizi eccetto sinergia-engine
# JDK 24: usato esclusivamente da sinergia-engine
# --------------------------------------------------------------------------
# Linux (Adoptium Temurin) — adatta i path alla tua installazione
export JAVA11_HOME="${JAVA11_HOME:-/opt/jdk-11}"
export JAVA24_HOME="${JAVA24_HOME:-/opt/jdk-24}"

# macOS con SDKMAN! (esempio):
# export JAVA11_HOME="$HOME/.sdkman/candidates/java/11.0.23-tem"
# export JAVA24_HOME="$HOME/.sdkman/candidates/java/24.0.1-tem"

# --------------------------------------------------------------------------
# Maven
# --------------------------------------------------------------------------
export MVN="${MVN:-mvn}"          # oppure il path assoluto a mvn se non nel PATH

# --------------------------------------------------------------------------
# PostgreSQL
# --------------------------------------------------------------------------
export PGHOST="${PGHOST:-localhost}"
export PGPORT="${PGPORT:-5432}"
export PGDATABASE="${PGDATABASE:-heliumdb}"
export PGUSER="${PGUSER:-sinergia}"
export PGPASSWORD="${PGPASSWORD:-sinergia}"
export POSTGRES_URI="jdbc:postgresql://${PGHOST}:${PGPORT}/${PGDATABASE}"
export POSTGRES_USER="${PGUSER}"
export POSTGRES_PWD="${PGPASSWORD}"

# --------------------------------------------------------------------------
# MongoDB
# --------------------------------------------------------------------------
export MONGODB_URI="${MONGODB_URI:-mongodb://localhost:27017/?replicaSet=rs0&serverSelectionTimeoutMS=5000}"
export SPRING_DATA_MONGODB_URI="${MONGODB_URI}"

# --------------------------------------------------------------------------
# Modalità autenticazione (local = JWT locale senza Keycloak)
# --------------------------------------------------------------------------
export AUTH_MODE="${AUTH_MODE:-local}"

# Chiavi RSA del JWT locale: non versionate, generate al primo avvio se mancano
# (sinergia-infra/scripts/ensure-local-jwt-keys.sh).
export LOCAL_JWT_DIR="${LOCAL_JWT_DIR:-$SINERGIA_ROOT/sinergia-infra/config/local-jwt}"
export LOCAL_JWT_PRIVATE_KEY_PATH="${LOCAL_JWT_PRIVATE_KEY_PATH:-$LOCAL_JWT_DIR/private_pkcs8.pem}"
export LOCAL_JWT_PUBLIC_KEY_PATH="${LOCAL_JWT_PUBLIC_KEY_PATH:-$LOCAL_JWT_DIR/public.pem}"
export API_INTEGRATIONS_PRIVATE_KEY_PATH="${API_INTEGRATIONS_PRIVATE_KEY_PATH:-$LOCAL_JWT_PRIVATE_KEY_PATH}"
bash "$SINERGIA_ROOT/sinergia-infra/scripts/ensure-local-jwt-keys.sh" "$LOCAL_JWT_DIR"

# --------------------------------------------------------------------------
# KIE Server (WildFly)
# --------------------------------------------------------------------------
export KIE_SERVER_HOST="${KIE_SERVER_HOST:-http://localhost}"
export KIE_SERVER_PORT="${KIE_SERVER_PORT:-8180}"
export KIE_SERVER_USER="${KIE_SERVER_USER:-admin}"
export KIE_SERVER_PASSWORD="${KIE_SERVER_PASSWORD:-admin1!}"
export BUSINESS_CENTRAL_URL="${BUSINESS_CENTRAL_URL:-http://localhost:8081}"

# --------------------------------------------------------------------------
# Keycloak (usato solo se AUTH_MODE=keycloak)
# --------------------------------------------------------------------------
export KEYCLOAK_SERVER_URL="${KEYCLOAK_SERVER_URL:-http://localhost:8000}"
export KEYCLOAK_REALM="${KEYCLOAK_REALM:-master}"
export KEYCLOAK_ISSUER_URI="${KEYCLOAK_SERVER_URL}/realms/${KEYCLOAK_REALM}"
export KEYCLOAK_ADMIN_USER="${KEYCLOAK_ADMIN_USER:-admin}"
export KEYCLOAK_ADMIN_PASSWORD="${KEYCLOAK_ADMIN_PASSWORD:-admin}"

# --------------------------------------------------------------------------
# URL di CORS — in sviluppo locale: Angular Admin UI
# --------------------------------------------------------------------------
export CORS_URL="${CORS_URL:-http://localhost:5000}"

# --------------------------------------------------------------------------
# URL inter-servizio (tutti su localhost)
# --------------------------------------------------------------------------
export MICROSERVICE_LOG_SYSMANAGER_URL="http://localhost:8080"
export MICROSERVICE_LOG_MANAGER_URL="http://localhost:8080"
export MICROSERVICE_USER_MANAGER_URL="http://localhost:8082"
export MICROSERVICE_CORE_URL="http://localhost:8088"
export MICROSERVICE_CONFIGURATOR_URL="http://localhost:8087"
export MICROSERVICE_ENTITY_URL="http://localhost:8084"
export MICROSERVICE_COMMUNICATOR_URL="http://localhost:8099"

echo "[env.local] Variabili Sinergia impostate. JAVA11_HOME=$JAVA11_HOME  JAVA24_HOME=$JAVA24_HOME"
