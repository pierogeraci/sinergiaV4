#!/bin/bash
# Setup idempotente di Keycloak per Sinergia:
#  - client pubblico "sinergia-app" (standard flow + direct grant)
#  - protocol mapper: realm (hardcoded), preferred_username, groups, profile-roles, realm roles
# Richiamato da infrastructure-start.sh dopo l'avvio di Keycloak.
# NB: KC26 emette token "lightweight" per admin-cli (senza claim custom):
#     per questo serve un client dedicato con i mapper.
set -u
KC_URL="${KEYCLOAK_URL:-http://localhost:8000}"
REALM="${KEYCLOAK_REALM:-master}"
CLIENT_ID="sinergia-app"

# Attende Keycloak (max ~120s)
for i in $(seq 1 60); do
  curl -sf "$KC_URL/realms/$REALM" >/dev/null && break
  sleep 2
done
curl -sf "$KC_URL/realms/$REALM" >/dev/null || { echo "[kc-setup] Keycloak non raggiungibile, salto"; exit 0; }

TOKEN=$(curl -s -X POST "$KC_URL/realms/master/protocol/openid-connect/token" \
  -d 'grant_type=password' -d 'client_id=admin-cli' \
  -d "username=${KEYCLOAK_ADMIN:-admin}" -d "password=${KEYCLOAK_ADMIN_PASSWORD:-admin}" \
  | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')
[ -n "$TOKEN" ] || { echo "[kc-setup] impossibile ottenere token admin, salto"; exit 0; }

AUTH="Authorization: Bearer $TOKEN"
BASE="$KC_URL/admin/realms/$REALM"

# Client sinergia-app (crea se assente)
# NB: parsing con python — la risposta include anche i protocolMappers, ognuno con un
# proprio campo "id": un sed generico estrarrebbe l'id sbagliato.
client_uuid() {
  curl -s -H "$AUTH" "$BASE/clients?clientId=$CLIENT_ID" \
    | python3 -c "import json,sys; cs=json.load(sys.stdin); print(cs[0]['id'] if cs else '')"
}
EXISTING=$(client_uuid)
if [ -z "$EXISTING" ]; then
  curl -s -o /dev/null -H "$AUTH" -H 'Content-Type: application/json' -X POST "$BASE/clients" -d '{
    "clientId": "sinergia-app",
    "publicClient": true,
    "standardFlowEnabled": true,
    "directAccessGrantsEnabled": true,
    "redirectUris": ["http://localhost:5000/*", "http://localhost:4200/*", "*"],
    "webOrigins": ["*"]
  }'
  EXISTING=$(client_uuid)
  echo "[kc-setup] client sinergia-app creato ($EXISTING)"
else
  echo "[kc-setup] client sinergia-app già presente ($EXISTING)"
fi
[ -n "$EXISTING" ] || exit 0

add_mapper() { # $1=json
  curl -s -o /dev/null -H "$AUTH" -H 'Content-Type: application/json' \
    -X POST "$BASE/clients/$EXISTING/protocol-mappers/models" -d "$1"
}

# Dedup per claim.name (non per nome mapper, che può variare)
MAPPERS=$(curl -s -H "$AUTH" "$BASE/clients/$EXISTING/protocol-mappers/models" \
  | python3 -c "import json,sys; print(' '.join(m.get('config',{}).get('claim.name','') for m in json.load(sys.stdin)))")
has_claim() { echo " $MAPPERS " | grep -q " $1 "; }

has_claim realm || add_mapper '{
  "name":"realm","protocol":"openid-connect","protocolMapper":"oidc-hardcoded-claim-mapper",
  "config":{"claim.name":"realm","claim.value":"'"$REALM"'","jsonType.label":"String",
  "access.token.claim":"true","id.token.claim":"true","userinfo.token.claim":"true"}}'

has_claim preferred_username || add_mapper '{
  "name":"preferred_username","protocol":"openid-connect","protocolMapper":"oidc-usermodel-property-mapper",
  "config":{"user.attribute":"username","claim.name":"preferred_username","jsonType.label":"String",
  "access.token.claim":"true","id.token.claim":"true","userinfo.token.claim":"true"}}'

# NB: i servizi Sinergia leggono il claim "groupMembership" (jwt.group-claim-name)
has_claim groupMembership || add_mapper '{
  "name":"groupMembership","protocol":"openid-connect","protocolMapper":"oidc-group-membership-mapper",
  "config":{"claim.name":"groupMembership","full.path":"false",
  "access.token.claim":"true","id.token.claim":"true","userinfo.token.claim":"true"}}'

has_claim profile-roles || add_mapper '{
  "name":"profile-roles","protocol":"openid-connect","protocolMapper":"oidc-usermodel-attribute-mapper",
  "config":{"user.attribute":"profile-roles","claim.name":"profile-roles","jsonType.label":"String",
  "multivalued":"true","access.token.claim":"true","id.token.claim":"true","userinfo.token.claim":"true"}}'

has_claim roles || add_mapper '{
  "name":"roles","protocol":"openid-connect","protocolMapper":"oidc-usermodel-realm-role-mapper",
  "config":{"claim.name":"roles","multivalued":"true","jsonType.label":"String",
  "access.token.claim":"true","id.token.claim":"true","userinfo.token.claim":"true"}}'

echo "[kc-setup] completato"
