#!/usr/bin/env bash
# =============================================================================
# ensure-local-jwt-keys.sh — Genera le chiavi RSA del JWT locale se mancano
#
# Le chiavi servono solo con AUTH_MODE=local (sinergia-engine firma, gli altri
# servizi verificano) e per i token di integrazione di sinergia-api/client-api.
# Non sono versionate: ogni macchina genera le proprie al primo avvio.
#
# Uso:  bash sinergia-infra/scripts/ensure-local-jwt-keys.sh [cartella]
#       cartella predefinita: $LOCAL_JWT_DIR oppure sinergia-infra/config/local-jwt
# Rigenerare: cancellare i file .pem e rilanciare (i token emessi decadono).
# =============================================================================
set -euo pipefail

KEY_DIR="${1:-${LOCAL_JWT_DIR:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../config" && pwd)/local-jwt}}"
PRIV="$KEY_DIR/private_pkcs8.pem"
PUB="$KEY_DIR/public.pem"

if [[ -s "$PRIV" && -s "$PUB" ]]; then
  exit 0
fi

command -v openssl >/dev/null 2>&1 || { echo "[local-jwt] openssl non trovato: impossibile generare le chiavi" >&2; exit 1; }

mkdir -p "$KEY_DIR"
umask 077
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$PRIV" 2>/dev/null
openssl pkey -in "$PRIV" -pubout -out "$PUB" 2>/dev/null
chmod 600 "$PRIV"
chmod 644 "$PUB"
echo "[local-jwt] Generate nuove chiavi RSA in $KEY_DIR"
