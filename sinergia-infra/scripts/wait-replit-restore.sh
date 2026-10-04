#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
STATE="${1:-$ROOT/sinergia-infra/db-backup}"
start=$SECONDS
while [[ -f "$STATE/restore-next-start.json" ]]; do
  if [[ -f "$STATE/restore-next-start.failed" ]]; then
    echo "Ripristino Replit fallito: servizi bloccati; consultare restore-next-start.log" >&2
    exit 1
  fi
  if (( SECONDS - start > 600 )); then
    echo "Timeout in attesa del ripristino Replit: nessun avvio con dati parziali" >&2
    exit 1
  fi
  sleep 1
done