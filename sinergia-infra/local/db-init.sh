#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
source "$ROOT/sinergia-infra/scripts/require-new-runtime.sh"
: "${SINERGIA_TENANT:?Explicit tenant required}"
psql -X -v ON_ERROR_STOP=1 -v "CONFIRM_NEW_DATABASE=$PGDATABASE" -f "$ROOT/sinergia-infra/db/postgres/install.sql"
node "$ROOT/sinergia-infra/db/mongodb/init-sinergia-engine.js" "$SINERGIA_TENANT"