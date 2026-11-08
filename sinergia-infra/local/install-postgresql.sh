#!/usr/bin/env bash
# No env.local.sh, defaults, restore, MongoDB, or existing-service restart.
set -euo pipefail
if [ "$#" -ne 4 ]; then
  echo "Usage: $0 HOST PORT NEW_EMPTY_DATABASE ADMIN_USER" >&2
  echo "Authentication: use your PostgreSQL password file. This never creates or resets a database." >&2
  exit 2
fi
root="$(cd "$(dirname "$0")/../.." && pwd)"
exec psql -X -h "$1" -p "$2" -d "$3" -U "$4" \
  -v ON_ERROR_STOP=1 -v "CONFIRM_NEW_DATABASE=$3" \
  -f "$root/sinergia-infra/db/postgres/install.sql"