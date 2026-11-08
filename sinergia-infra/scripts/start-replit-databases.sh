#!/usr/bin/env bash
# Ordinary startup never initializes or restores. A pinned, one-use operator
# request may restore and, if necessary, initialize EMPTY directories only.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
DATA="$ROOT/sinergia-infra/local/replit-runtime"
STATE="$ROOT/sinergia-infra/db-backup"
trap 'if [[ -f "$STATE/restore-next-start.json" ]]; then
  echo "Avvio o ripristino fallito" > "$STATE/restore-next-start.failed"
fi' ERR
if [[ -f "$STATE/restore-next-start.json" ]]; then
  # Validate every archived file before touching database directories.
  python3 "$ROOT/sinergia-infra/scripts/restore-replit-once.py" --check-only || {
    echo "Backup non valido" > "$STATE/restore-next-start.failed"
    exit 1
  }
  rm -f "$STATE/restore-next-start.failed"
  mkdir -p "$DATA"
  for kind in postgresql mongodb; do
    marker=PG_VERSION
    [[ "$kind" != mongodb ]] || marker=WiredTiger
    if [[ ! -f "$DATA/$kind/$marker" ]]; then
      if [[ -d "$DATA/$kind" ]] && [[ -n "$(ls -A "$DATA/$kind")" ]]; then
        echo "Directory $kind non vuota ma non valida: nessuna cancellazione" >&2
        echo "Directory dati non valida" > "$STATE/restore-next-start.failed"
        exit 1
      fi
      mkdir -p "$DATA/$kind"
      if [[ "$kind" == postgresql ]]; then
        initdb -D "$DATA/postgresql" -U postgres --no-locale --encoding=UTF8 --auth=trust \
          >> "$DATA/postgresql-init.log" 2>&1
      fi
    fi
  done
  # The one-use request is the explicit authorization for recovery from empty data.
  touch "$DATA/INITIALIZATION_APPROVED"
fi
test -f "$DATA/postgresql/PG_VERSION" &&
  test -f "$DATA/INITIALIZATION_APPROVED" &&
  { test -f "$DATA/mongodb/WiredTiger" || test -f "$STATE/restore-next-start.json"; } || {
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
if [[ -f "$STATE/restore-next-start.json" ]]; then
  ready=0
  for ((attempt=0; attempt<90; attempt++)); do
    kill -0 "${children[0]}" "${children[1]}" 2>/dev/null || break
    if pg_isready -h 127.0.0.1 -p 55433 -U postgres -d template1 >/dev/null 2>&1 &&
       (echo >/dev/tcp/127.0.0.1/27029) 2>/dev/null; then
      ready=1
      break
    fi
    sleep 1
  done
  if [[ "$ready" != 1 ]]; then
    echo "Database non disponibili" > "$STATE/restore-next-start.failed"
    exit 1
  fi
  # stderr/stdout contain status only. Never print restored SQL or BSON documents.
  python3 "$ROOT/sinergia-infra/scripts/restore-replit-once.py" \
    >> "$STATE/restore-next-start.log" 2>&1 || exit 1
fi
wait -n