#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
: "${MONGODB_URI:?Explicit new MongoDB URI required}"
exec node "$SCRIPT_DIR/init-sinergia-engine.js" "$@"