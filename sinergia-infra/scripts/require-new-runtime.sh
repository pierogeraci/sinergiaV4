#!/usr/bin/env bash
set -euo pipefail
# Deliberately no defaults: old shared PG/Mongo connections are not opt-in.
: "${SINERGIA_RUNTIME_CONFIG:?Configure an explicit new-installation runtime file before starting backend workflows}"
test -f "$SINERGIA_RUNTIME_CONFIG" || { echo "Runtime configuration file missing" >&2; exit 1; }
# Check only provenance marker, never print connection settings.
grep -q '^SINERGIA_FRESH_INSTALLATION=1$' "$SINERGIA_RUNTIME_CONFIG" || {
  echo "Runtime configuration must identify a fresh Sinergia installation" >&2; exit 1;
}
for key in PGHOST PGPORT PGDATABASE PGUSER POSTGRES_URI SPRING_DATA_MONGODB_URI; do
  grep -q "^${key}=" "$SINERGIA_RUNTIME_CONFIG" || {
    echo "Explicit new-installation setting required: $key" >&2; exit 1;
  }
done
set -a
source "$SINERGIA_RUNTIME_CONFIG"
set +a
: "${POSTGRES_URI:?Missing PostgreSQL URL}"
: "${SPRING_DATA_MONGODB_URI:?Missing MongoDB URL}"
: "${SINERGIA_ENGINE_API_URL:?Explicit engine API URL required (ending in /ws-impl)}"
export MONGODB_URI="$SPRING_DATA_MONGODB_URI"
# Infrastructure coordinates the database restore; all backends wait before
# compiling or opening a connection to potentially half-restored databases.
if [[ "${SINERGIA_RESTORE_COORDINATOR:-0}" != 1 ]]; then
  bash "$(dirname "${BASH_SOURCE[0]}")/wait-replit-restore.sh"
fi
bash "$(dirname "${BASH_SOURCE[0]}")/ensure-replit-maven-artifacts.sh"# Chiavi del JWT locale: non versionate, generate al primo avvio se mancano.
bash "$(dirname "${BASH_SOURCE[0]}")/ensure-local-jwt-keys.sh"
