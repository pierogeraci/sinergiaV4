#!/usr/bin/env bash
# Local artifacts are not published on Maven Central. Rebuild missing entries
# after an environment recreation, before any consumer compiles or KIE starts.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
REPO="$HOME/.m2/repository"
UTILS="$REPO/it/csa/sinergia/utils/sinergia-utils/1.0.0/sinergia-utils-1.0.0"
KJAR="$REPO/it/csa/sinergia/sinergia-workflows/1.0.0/sinergia-workflows-1.0.0"

missing() { [[ ! -s "$1.jar" || ! -s "$1.pom" ]]; }
if ! missing "$UTILS" && ! missing "$KJAR"; then
  exit 0
fi

# All workflows can enter this check concurrently. Only one installs artifacts;
# the others wait and recheck instead of writing the same Maven files.
exec 9>"/tmp/sinergia-maven-bootstrap-$UID.lock"
flock -x 9
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:--XX:ActiveProcessorCount=2 -Xmx768m}"
if missing "$UTILS"; then
  echo "Ricostruzione della libreria locale sinergia-utils"
  (cd "$ROOT/sinergia-utils" &&
    mvn -s "$ROOT/maven-settings.xml" clean install -DskipTests -q)
  missing "$UTILS" && { echo "Installazione sinergia-utils incompleta" >&2; exit 1; }
fi
if missing "$KJAR"; then
  echo "Ricostruzione del modulo locale sinergia-workflows"
  export JAVA_HOME="$ROOT/sinergia-infra/linux/cache/jdk11"
  export PATH="$JAVA_HOME/bin:$PATH"
  (cd "$ROOT/sinergia-infra/kie/sinergia-kjar" &&
    mvn -s "$ROOT/maven-settings.xml" clean install -DskipTests -q)
  missing "$KJAR" && { echo "Installazione sinergia-workflows incompleta" >&2; exit 1; }
fi
echo "Artefatti Maven locali pronti"
