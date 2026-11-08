#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd)"
# No implicit Mongo target, credentials, tenant, restore, or business-central URL.
: "${MONGODB_URI:?Explicit new MongoDB target required}"
: "${KIE_URL:?KIE URL required}"
: "${KIE_SERVER_USER:?KIE user required}"
: "${KIE_SERVER_PASSWORD:?KIE password required}"
: "${KIE_TENANT_ID:?Real tenant required}"
mvn -s "$root/maven-settings.xml" -f "$root/sinergia-infra/kie/sinergia-kjar/pom.xml" install -DskipTests -q
exec node "$root/sinergia-infra/scripts/provision-sinergia-kie.js" "$@"