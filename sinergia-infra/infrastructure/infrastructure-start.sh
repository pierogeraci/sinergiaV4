#!/usr/bin/env bash
# UI hosting is independent of database provisioning. Never restore old snapshots.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
children=()
cleanup() { for pid in "${children[@]}"; do kill "$pid" 2>/dev/null || true; done; }
trap cleanup EXIT INT TERM
if [[ -n "${SINERGIA_RUNTIME_CONFIG:-}" ]]; then
  source "$ROOT/sinergia-infra/scripts/require-new-runtime.sh"
  # Optional operator-provided launcher for freshly installed database/KIE services.
  if [[ -n "${SINERGIA_INFRA_START_SCRIPT:-}" ]]; then
    bash "$SINERGIA_INFRA_START_SCRIPT" &
    children+=("$!")
  fi
fi
# An explicitly supplied service launcher (for example KIE) shares this
# workflow's lifecycle without enabling Keycloak or database provisioning.
if (( $# > 0 )); then
  "$@" &
  children+=("$!")
fi
(cd "$ROOT/sinergia-admin-ui" && npm run build && exec node "$ROOT/sinergia-infra/scripts/serve-ui.js" admin) &
children+=("$!")
(cd "$ROOT/sinergia-client-ui" && npm run build && exec node "$ROOT/sinergia-infra/scripts/serve-ui.js" client) &
children+=("$!")
wait -n