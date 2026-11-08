#!/usr/bin/env bash
# Local acceptance environment only. Fresh path, independent ports, no restore.
set -euo pipefail
ROOT="${1:?New empty runtime directory required}"
[[ "$ROOT" == /tmp/sinergia-acceptance-* ]] || exit 2
[[ ! -e "$ROOT/postgresql" && ! -e "$ROOT/mongodb" ]] || {
  echo 'Refusing to initialize an existing test environment' >&2; exit 2;
}
mkdir -p "$ROOT/mongodb"
initdb -D "$ROOT/postgresql" --username=postgres --auth=trust --encoding=UTF8 --no-locale >/dev/null
pg_ctl -D "$ROOT/postgresql" -l "$ROOT/postgresql.log" -o "-h 127.0.0.1 -p 55433 -k $ROOT" start >/dev/null
createdb -h 127.0.0.1 -p 55433 -U postgres sinergia_acceptance
mongod --replSet rsSinergiaAcceptance --dbpath "$ROOT/mongodb" --bind_ip 127.0.0.1 \
  --port 27029 --logpath "$ROOT/mongodb.log" &
MONGO_PID=$!
trap 'kill "$MONGO_PID" 2>/dev/null || true; pg_ctl -D "$ROOT/postgresql" stop -m fast >/dev/null' EXIT
until mongo --quiet 'mongodb://127.0.0.1:27029/?directConnection=true' --eval 'db.adminCommand({ping:1}).ok' >/dev/null 2>&1; do sleep 1; done
mongo --quiet 'mongodb://127.0.0.1:27029/?directConnection=true' \
  --eval 'assert.commandWorked(rs.initiate({_id:"rsSinergiaAcceptance",members:[{_id:0,host:"127.0.0.1:27029"}]}))' >/dev/null
until mongo --quiet 'mongodb://127.0.0.1:27029/?directConnection=true' --eval 'db.hello().isWritablePrimary' | grep -qx true; do sleep 1; done
echo 'CLEAN_DATABASES_READY PostgreSQL :55433 MongoDB replica set :27029'
wait "$MONGO_PID"