#!/usr/bin/env bash
# Start only explicitly initialized workspace databases. Never init or restore.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
DATA="$ROOT/sinergia-infra/local/replit-runtime"
test -f "$DATA/postgresql/PG_VERSION" &&
  test -f "$DATA/INITIALIZATION_APPROVED" &&
  test -f "$DATA/mongodb/WiredTiger" || {
    echo "Database Replit non inizializzati: nessuna creazione automatica" >&2
    exit 1
  }
children=()
cleanup() {
  trap - EXIT INT TERM
  # PostgreSQL SIGTERM is a smart shutdown: live backend pools can prevent exit.
  # SIGINT performs a fast, clean shutdown, preserving the workspace data.
  if (( ${#children[@]} > 0 )); then kill -INT "${children[0]}" 2>/dev/null || true; fi
  for pid in "${children[@]:1}"; do kill "$pid" 2>/dev/null || true; done
  for pid in "${children[@]}"; do wait "$pid" 2>/dev/null || true; done
}
trap cleanup EXIT
trap 'exit 0' INT TERM
postgres -D "$DATA/postgresql" -h 127.0.0.1 -p 55433 -k "$DATA" \
  -c shared_buffers=64MB -c max_connections=100 \
  -c max_worker_processes=4 -c max_parallel_workers=2 \
  >> "$DATA/postgresql.log" 2>&1 &
children+=("$!")
mongod --dbpath "$DATA/mongodb" --bind_ip 127.0.0.1 --port 27029 \
  --replSet rsSinergiaAcceptance --wiredTigerCacheSizeGB 0.25 \
  --logpath "$DATA/mongodb.log" --logappend \
  >> "$DATA/mongodb-console.log" 2>&1 &
children+=("$!")
echo "Avvio DB Replit dal workspace (PostgreSQL 55433, MongoDB 27029)"
wait -n