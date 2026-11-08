#!/usr/bin/env bash
# UI hosting is independent of database provisioning. Never restore old snapshots.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
children=()
cleanup() { for pid in "${children[@]}"; do kill "$pid" 2>/dev/null || true; done; }
trap cleanup EXIT INT TERM
if [[ -n "${SINERGIA_RUNTIME_CONFIG:-}" ]]; then
  SINERGIA_RESTORE_COORDINATOR=1 source "$ROOT/sinergia-infra/scripts/require-new-runtime.sh"
  # Optional operator-provided launcher for freshly installed database/KIE services.
  if [[ -n "${SINERGIA_INFRA_START_SCRIPT:-}" ]]; then
    if [[ -f "$ROOT/sinergia-infra/db-backup/restore-next-start.json" ]]; then
      # A previous failure must not win the race against the new DB child.
      # Verify the pinned authorization synchronously before clearing its old
      # failure marker; the pending request still blocks every backend.
      python3 "$ROOT/sinergia-infra/scripts/restore-replit-once.py" --check-only
      rm -f "$ROOT/sinergia-infra/db-backup/restore-next-start.failed"
    fi
    bash "$SINERGIA_INFRA_START_SCRIPT" &
    children+=("$!")
  fi
fi
# Do not start KIE or expose the UIs until an explicitly armed restore succeeds.
bash "$ROOT/sinergia-infra/scripts/wait-replit-restore.sh"
# An explicitly supplied service launcher (for example KIE) shares this
# workflow's lifecycle without enabling Keycloak or database provisioning.
if (( $# > 0 )); then
  "$@" &
  children+=("$!")
fi
serve_ui() {
  local kind="$1" name="${2:-sinergia-$1-ui}"
  local directory="$ROOT/$name"
  local index="$directory/dist/$name/index.html"
  [[ ! -f "$directory/dist/$name/browser/index.html" ]] ||
    index="$directory/dist/$name/browser/index.html"
  local inputs=() file
  for file in "$directory/src" "$directory/public" "$directory/angular.json" \
      "$directory/package.json" "$directory/package-lock.json" \
      "$directory/node_modules/.package-lock.json" "$directory"/tsconfig*.json; do
    [[ ! -e "$file" ]] || inputs+=("$file")
  done
  # Cold builds can be prepared before starting the workflow. Reuse ONLY an
  # output newer than all local source/config/dependency-lock inputs.
  if [[ ! -f "$index" ]] || (( ${#inputs[@]} == 0 )) ||
      find "${inputs[@]}" -type f -newer "$index" -print -quit | grep -q .; then
    (cd "$directory" && npm run build) || return
  fi
  exec node "$ROOT/sinergia-infra/scripts/serve-ui.js" "$kind"
}
# Il Documentale sostituisce il Client originale anche nell'avvio generale.
# Un errore di build/avvio di client-doc non deve fermare l'intero workflow infrastructure.
echo "Avvio sinergia-client-doc (:8086) e sinergia-client-ui-doc (:5000); Client originale disabilitato."
(
  trap 'kill $(jobs -p) 2>/dev/null || true' EXIT
  bash "$ROOT/sinergia-infra/scripts/start-client-doc.sh" || echo "sinergia-client-doc terminato con errore" >&2
  sleep infinity & wait
) &
children+=("$!")
serve_ui admin &
children+=("$!")
serve_ui client-doc sinergia-client-ui-doc &
children+=("$!")
wait -n