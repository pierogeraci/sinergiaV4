#!/usr/bin/env bash
set -euo pipefail
ROOT=/home/runner/workspace
OUT="$ROOT/generated-artifacts/reference-verification"
export JAVA_HOME="$ROOT/sinergia-infra/linux/cache/jdk24"
export PATH="$JAVA_HOME/bin:$PATH"
for module in sinergia-engine sinergia-core sinergia-entity sinergia-client-doc; do
  mkdir -p "$OUT/build/$module"
  cp "$ROOT/$module/pom.xml" "$OUT/build/$module/"
  cp -a "$ROOT/$module/src" "$OUT/build/$module/"
  echo "BUILD $module"
  (cd "$OUT/build/$module" && mvn -o -s "$ROOT/maven-settings.xml" package -DskipTests -q) > "$OUT/$module.log" 2>&1
  find "$OUT/build/$module/target" -maxdepth 1 -name '*.jar' -printf '%f %s bytes\n'
done
echo "BUILD sinergia-client-ui-doc"
(cd "$ROOT/sinergia-client-ui-doc" && npm run build) > "$OUT/ui.log" 2>&1
echo "ALL BUILDS PASSED"
