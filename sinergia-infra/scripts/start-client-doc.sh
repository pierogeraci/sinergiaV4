#!/usr/bin/env bash
# Avvia il servizio sinergia-client-doc (porta 8086) dentro il workflow infrastructure,
# perché i workflow Replit sono già al limite di 10.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
source "$ROOT/sinergia-infra/scripts/require-new-runtime.sh"
cd "$ROOT/sinergia-client-doc"
mvn -s "$ROOT/maven-settings.xml" clean package -DskipTests -q
mkdir -p "$ROOT/logs"
# Only this parallel service accepts the Documentale frontend's origins.
# Preserve configured origins; do not weaken authentication or use a wildcard.
doc_cors="${CORS_URL:-http://localhost:5001}"
for origin in http://localhost:5000 http://127.0.0.1:5000 http://localhost:5001 http://127.0.0.1:5001; do
  [[ ",$doc_cors," == *",$origin,"* ]] || doc_cors="$doc_cors,$origin"
done
if [[ -n "${REPLIT_DEV_DOMAIN:-}" ]]; then
  for origin in "https://$REPLIT_DEV_DOMAIN" "http://$REPLIT_DEV_DOMAIN" \
    "https://$REPLIT_DEV_DOMAIN:5001" "http://$REPLIT_DEV_DOMAIN:5001"; do
    [[ ",$doc_cors," == *",$origin,"* ]] || doc_cors="$doc_cors,$origin"
  done
fi
exec env SERVER_PORT=8086 \
  CORS_URL="$doc_cors" \
  SPRING_APPLICATION_JSON='{"logging":{"level":{"it.csa.sinergia.client_doc.aop.aspect":"OFF"}}}' \
  AUTH_MODE="${AUTH_MODE:-local}" KEYCLOAK_SERVER_URL=http://localhost:8000 KEYCLOAK_REALM=master \
  KEYCLOAK_CLIENT_ID=sinergia-app MICROSERVICE_CORE_URL=http://localhost:8088 \
  MICROSERVICE_LOG_SYSMANAGER_URL=http://localhost:8080 MICROSERVICE_USER_MANAGER_URL=http://localhost:8082 \
  java -Dserver.address=127.0.0.1 -jar target/sinergia-client-doc-1.9.1.jar
