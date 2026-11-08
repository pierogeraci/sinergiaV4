#!/bin/bash
# =============================================================================
# status.sh — Mostra stato HTTP di tutti i microservizi Sinergia
# =============================================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CONF="$SCRIPT_DIR/../config/services.conf"

# Path actuator per servizio
# log-manager/communicator/sinergia-client non espongono /actuator/health — si verifica
# solo che la porta sia aperta (qualsiasi risposta != 000 = servizio up)
declare -A HEALTH_PATH=(
  [log-manager]="/actuator/health"
  [communicator]="/actuator/health"
  [sinergia-configurator]="/sinergia-configurator/actuator/health"
  [sinergia-entity]="/sinergia-entity/actuator/health"
  [sinergia-client]="/actuator/health"
  [sinergia-user-manager]="/sinergia-user-manager/actuator/health"
  [sinergia-core]="/sinergia-core/actuator/health"
  [sinergia-api]="/sinergia-api/actuator/health"
  [sinergia-engine]="/actuator/health"
)

echo "=== SINERGIA status $(date '+%Y-%m-%d %H:%M:%S') ==="
printf "%-22s %-6s %-8s %s\n" "SERVIZIO" "PORTA" "HTTP" "STATO"
echo "─────────────────────────────────────────────────"

while IFS='|' read -r name port jar extra || [[ -n "$name" ]]; do
  [[ -z "$name" || "$name" =~ ^# ]] && continue

  path="${HEALTH_PATH[$name]:-/}"
  code=$(curl -s -o /dev/null -w "%{http_code}" \
         --max-time 3 "http://localhost:$port$path" 2>/dev/null)

  case "$code" in
    200)       status="✅ OK"       ;;
    401|403)   status="🔒 Auth OK"  ;;
    302|303)   status="↩ Redirect"  ;;
    404)       status="⚠ Up (no actuator)"  ;;
    000)       status="❌ Down"     ;;
    *)         status="? $code"     ;;
  esac

  printf "%-22s %-6s %-8s %s\n" "$name" ":$port" "$code" "$status"
done < <(grep -v '^#' "$CONF" | grep -v '^[[:space:]]*$')

echo ""
# Infrastruttura
echo "--- Infrastruttura ---"

# MongoDB
mongo_state=$(NODE_PATH=/tmp/mongonode/node_modules node -e "
const {MongoClient}=require('mongodb');
(async()=>{
  try{
    const c=new MongoClient('mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=2000');
    await c.connect();
    const s=await c.db('admin').command({replSetGetStatus:1});
    console.log('rs0 ' + (s.myState===1?'PRIMARY ✅':'state='+s.myState));
    await c.close();
  }catch(e){console.log('❌ '+e.message);}
})();
" 2>/dev/null || echo "❌ MongoDB non raggiungibile")
printf "%-22s %-6s %s\n" "MongoDB" ":27017" "$mongo_state"

# Keycloak
kc_code=$(curl -s -o /dev/null -w "%{http_code}" --max-time 3 http://localhost:8000/ 2>/dev/null)
case "$kc_code" in
  200|303) kc_status="✅ OK ($kc_code)" ;;
  000)     kc_status="❌ Down" ;;
  *)       kc_status="? $kc_code" ;;
esac
printf "%-22s %-6s %s\n" "Keycloak" ":8000" "$kc_status"

# KIE Server
kie_code=$(curl -s -o /dev/null -w "%{http_code}" --max-time 3 \
  http://localhost:8180/kie-server/services/rest/server 2>/dev/null)
case "$kie_code" in
  200|401) kie_status="✅ OK ($kie_code)" ;;
  000)     kie_status="❌ Down (opzionale)" ;;
  *)       kie_status="? $kie_code" ;;
esac
printf "%-22s %-6s %s\n" "KIE Server" ":8180" "$kie_status"

echo "═══════════════════════════════════════════════════"
