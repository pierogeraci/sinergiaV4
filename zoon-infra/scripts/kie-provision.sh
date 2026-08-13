#!/bin/bash
# =============================================================================
# kie-provision.sh — Provisioning idempotente del contenuto KIE
#  1. Attende che il KIE Server risponda (readiness + auth check)
#  2. Builda/installa il kjar zoon-workflows nel repo Maven locale
#  3. Deploya (idempotente) il container zoon-workflows_1.0.0
#  4. Seedda in Mongo (db ZoonEngine) KieServerConfig/BusinessCentralServerConfig
#     per il tenant (default: master)
#  5. Verifica che il processo zoon.ApprovalProcess sia disponibile
# Uso: bash zoon-infra/scripts/kie-provision.sh
# =============================================================================
set -euo pipefail

WORKSPACE=${WORKSPACE:-/home/runner/workspace}
KIE_URL=${KIE_URL:-http://localhost:8180/kie-server/services/rest/server}
KIE_USER="${KIE_SERVER_USER:-admin}"
KIE_PASS="${KIE_SERVER_PASSWORD:-admin1!}"
TENANT_ID="${KIE_TENANT_ID:-master}"
CONTAINER_ID="zoon-workflows_1.0.0"
PROCESS_ID="zoon.ApprovalProcess"

echo "=== KIE provisioning $(date '+%Y-%m-%d %H:%M:%S') ==="

# ---- 1. Readiness + auth check (fino a ~3 minuti) ----
echo "[WAIT] KIE Server su $KIE_URL ..."
for i in $(seq 1 36); do
  code=$(curl -s -o /dev/null -w '%{http_code}' -u "$KIE_USER:$KIE_PASS" "$KIE_URL" || true)
  [[ "$code" == "200" ]] && break
  if [[ "$code" == "401" || "$code" == "403" ]]; then
    echo "[ERROR] KIE Server risponde ma le credenziali '$KIE_USER' sono rifiutate ($code)" >&2
    exit 1
  fi
  sleep 5
done
if [[ "${code:-}" != "200" ]]; then
  echo "[ERROR] KIE Server non pronto dopo il timeout (ultimo status: ${code:-n/a})" >&2
  exit 1
fi
echo "[OK] KIE Server pronto e autenticato"

# ---- 2. Build/install kjar ----
KJAR_DIR="$WORKSPACE/zoon-infra/kie/zoon-kjar"
echo "[BUILD] kjar zoon-workflows..."
(cd "$KJAR_DIR" && mvn install -q -DskipTests)
echo "[OK] kjar installato nel repo Maven locale"

# ---- 3. Deploy container (idempotente) ----
status=$(curl -s -u "$KIE_USER:$KIE_PASS" -H 'Accept: application/json' \
  "$KIE_URL/containers/$CONTAINER_ID" | grep -o '"status" *: *"STARTED"' || true)
if [[ -n "$status" ]]; then
  echo "[OK] container $CONTAINER_ID già STARTED"
else
  echo "[DEPLOY] container $CONTAINER_ID..."
  resp=$(curl -s -u "$KIE_USER:$KIE_PASS" -X PUT "$KIE_URL/containers/$CONTAINER_ID" \
    -H 'Content-Type: application/json' \
    -d '{"container-id":"'"$CONTAINER_ID"'","release-id":{"group-id":"it.hndigee.zoon","artifact-id":"zoon-workflows","version":"1.0.0"}}')
  echo "$resp" | grep -q '"type" *: *"SUCCESS"' || { echo "[ERROR] deploy fallito: $resp" >&2; exit 1; }
  echo "[OK] container deployato"
fi

# ---- 4. Seed Mongo KieServerConfig/BusinessCentralServerConfig ----
NODE_DIR=/tmp/mongonode
mkdir -p "$NODE_DIR"
if [ ! -f "$NODE_DIR/node_modules/mongodb/package.json" ]; then
  (cd "$NODE_DIR" && echo '{"name":"kie-seed","version":"1.0.0"}' > package.json && npm install mongodb --silent)
fi
KIE_URL="$KIE_URL" KIE_USER="$KIE_USER" KIE_PASS="$KIE_PASS" TENANT_ID="$TENANT_ID" \
node -e "
const { MongoClient } = require('/tmp/mongonode/node_modules/mongodb');
(async () => {
  const c = new MongoClient('mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=10000');
  await c.connect();
  const db = c.db('ZoonEngine');
  const t = process.env.TENANT_ID;
  await db.collection('KieServerConfig').updateOne({ tenantId: t },
    { \$set: { tenantId: t, type: 'KIE_SERVER', url: process.env.KIE_URL, username: process.env.KIE_USER, password: process.env.KIE_PASS } }, { upsert: true });
  await db.collection('BusinessCentralServerConfig').updateOne({ tenantId: t },
    { \$set: { tenantId: t, type: 'BUSINESS_CENTRAL', url: 'http://localhost:8081', username: process.env.KIE_USER, password: process.env.KIE_PASS } }, { upsert: true });
  console.log('[OK] KieServerConfig/BusinessCentralServerConfig seeddate per tenant ' + t);
  await c.close();
})().catch(e => { console.error('[ERROR] seed Mongo fallito:', e.message); process.exit(1); });
"

# ---- 5. Verifica processo disponibile ----
procs=$(curl -s -u "$KIE_USER:$KIE_PASS" -H 'Accept: application/json' \
  "$KIE_URL/queries/processes/definitions?page=0&pageSize=100")
echo "$procs" | grep -q "$PROCESS_ID" || { echo "[ERROR] processo $PROCESS_ID non trovato dopo il deploy" >&2; exit 1; }
echo "[OK] processo $PROCESS_ID disponibile"
echo "=== KIE provisioning completato ==="
