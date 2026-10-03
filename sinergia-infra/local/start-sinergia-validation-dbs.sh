#!/usr/bin/env bash
# Database isolati per verificare una nuova installazione Sinergia.
# Non usa l'infrastruttura/restore dei database correnti (:5432 e :27017).
set -euo pipefail

ROOT=/home/runner/services/sinergia-validation
PGDATA="$ROOT/postgresql"
MONGODATA="$ROOT/mongodb"
PGPORT=55432
MONGOPORT=27028
PGDATABASE=sinergia_validation
MONGO_RS=rsSinergiaValidation

for executable in initdb pg_ctl pg_isready psql createdb mongod mongo; do
  command -v "$executable" >/dev/null || { echo "Manca $executable" >&2; exit 1; }
done

# Con tutti i microservizi attivi, il runner può esaurire i PID. Lasciare
# spazio anche ai thread dei servizi esistenti prima di avviare due nuovi DB.
if [ -r /sys/fs/cgroup/pids.current ] && [ -r /sys/fs/cgroup/pids.max ]; then
  current_pids=$(cat /sys/fs/cgroup/pids.current)
  max_pids=$(cat /sys/fs/cgroup/pids.max)
  if [[ "$max_pids" =~ ^[0-9]+$ ]] && (( max_pids - current_pids < 180 )); then
    echo "Avvio isolato bloccato: solo $((max_pids - current_pids)) PID liberi su $max_pids; ne servono almeno 180." >&2
    echo "Sospendere prima alcuni workflow applicativi; non vengono modificati database esistenti." >&2
    exit 1
  fi
fi

mkdir -p "$ROOT"

if [ ! -f "$PGDATA/PG_VERSION" ]; then
  if [ -d "$PGDATA" ] && [ -n "$(ls -A "$PGDATA")" ]; then
    echo "Directory PostgreSQL non vuota ma non inizializzata: $PGDATA" >&2
    exit 1
  fi
  initdb -D "$PGDATA" --username=postgres --auth=trust --encoding=UTF8 --no-locale >/dev/null
fi

if ! pg_ctl -D "$PGDATA" status >/dev/null 2>&1; then
  pg_ctl -D "$PGDATA" -l "$ROOT/postgresql.log" \
    -o "-h 127.0.0.1 -p $PGPORT -k /tmp" start >/dev/null
fi
pg_isready -h 127.0.0.1 -p "$PGPORT" -U postgres >/dev/null

if ! psql -h 127.0.0.1 -p "$PGPORT" -U postgres -d postgres -Atqc \
    "SELECT 1 FROM pg_database WHERE datname = '$PGDATABASE'" | grep -qx 1; then
  createdb -h 127.0.0.1 -p "$PGPORT" -U postgres "$PGDATABASE"
fi

mkdir -p "$MONGODATA"
if [ -f "$ROOT/mongod.pid" ] && kill -0 "$(cat "$ROOT/mongod.pid")" 2>/dev/null; then
  pid=$(cat "$ROOT/mongod.pid")
  if ! tr '\0' ' ' < "/proc/$pid/cmdline" | grep -Fq -- "$MONGODATA"; then
    echo "Il PID MongoDB non appartiene all'istanza isolata: $pid" >&2
    exit 1
  fi
else
  mongod --replSet "$MONGO_RS" --dbpath "$MONGODATA" --bind_ip 127.0.0.1 \
    --port "$MONGOPORT" --fork --logpath "$ROOT/mongodb.log" \
    --pidfilepath "$ROOT/mongod.pid" >/dev/null
fi

MONGO_URI="mongodb://127.0.0.1:$MONGOPORT/?directConnection=true&serverSelectionTimeoutMS=2000"
for _ in $(seq 1 20); do
  if mongo --quiet "$MONGO_URI" --eval 'db.adminCommand({ping: 1}).ok' 2>/dev/null | grep -qx 1; then
    break
  fi
  sleep 1
done

mongo --quiet "$MONGO_URI" --eval "
  const state = db.adminCommand({replSetGetStatus: 1});
  if (!state.ok && (state.code === 94 || state.codeName === 'NotYetInitialized')) {
    const result = rs.initiate({_id: '$MONGO_RS',
      members: [{_id: 0, host: '127.0.0.1:$MONGOPORT'}]});
    if (!result.ok) throw new Error('Replica set non inizializzato: ' + tojson(result));
  } else if (!state.ok) {
    throw new Error('Replica set non disponibile: ' + tojson(state));
  } else if (state.set !== '$MONGO_RS') {
    throw new Error('Replica set inatteso: ' + state.set);
  }
" >/dev/null

ready=false
for _ in $(seq 1 30); do
  if mongo --quiet "$MONGO_URI" --eval 'db.hello().isWritablePrimary' 2>/dev/null | grep -qx true; then
    ready=true
    break
  fi
  sleep 1
done
if [ "$ready" != true ]; then
  echo "MongoDB isolato non è diventato PRIMARY" >&2
  exit 1
fi

echo "PostgreSQL isolato: 127.0.0.1:$PGPORT/$PGDATABASE ($PGDATA)"
echo "MongoDB isolato: mongodb://127.0.0.1:$MONGOPORT/?directConnection=true ($MONGODATA)"
echo "Nessun restore o seed applicato."

# Nel runner Replit i processi figli possono essere terminati quando la shell
# che li ha avviati finisce. Usare --serve con una shell in background per
# mantenerli disponibili tra una verifica e l'altra.
if [ "${1:-}" = "--serve" ]; then
  echo "Istanza di verifica attiva; mantenere in esecuzione questo comando."
  while sleep 30; do
    if ! pg_ctl -D "$PGDATA" status >/dev/null 2>&1 ||
       ! mongo --quiet "$MONGO_URI" --eval 'db.adminCommand({ping: 1}).ok' 2>/dev/null | grep -qx 1; then
      echo "Una delle istanze di verifica non è più disponibile." >&2
      exit 1
    fi
  done
fi