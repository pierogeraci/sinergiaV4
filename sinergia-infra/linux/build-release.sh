#!/usr/bin/env bash
# Run here/CI, never on the test server. Fail rather than package stale binaries.
set -euo pipefail
umask 022
export PYTHONDONTWRITEBYTECODE=1
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../.." && pwd)"
OUT="$HERE/out"
CACHE="$HERE/cache"
mkdir -p "$CACHE" "$OUT"
python3 -m unittest discover -s "$HERE" -p 'test_*.py'
python3 "$HERE/download-runtime.py" "$CACHE" --toolchains-only
for version in 11 24; do
  if [[ ! -x "$CACHE/jdk$version/bin/java" ]]; then
    mkdir -p "$CACHE/jdk$version"
    tar -xzf "$CACHE/jdk$version.tar.gz" --strip-components=1 -C "$CACHE/jdk$version"
  fi
done
JAVA11="$CACHE/jdk11"
JAVA24="$CACHE/jdk24"
# Nix development hosts need their dynamic linker; the archives remain unchanged
# and the extracted runtimes run normally on Rocky Linux.
if [[ -f /etc/NIXOS && ! -e /lib64/ld-linux-x86-64.so.2 ]]; then
  echo "Nix host: use JAVA11_BUILD_HOME and JAVA24_BUILD_HOME pointing to runnable JDKs." >&2
fi
JAVA11="${JAVA11_BUILD_HOME:-$JAVA11}"
JAVA24="${JAVA24_BUILD_HOME:-$JAVA24}"
"$JAVA11/bin/java" -version
"$JAVA24/bin/java" -version
MVN=(mvn --batch-mode --no-transfer-progress)
[[ ! -f "$ROOT/maven-settings.xml" ]] || MVN+=(-s "$ROOT/maven-settings.xml")
build() {
  local module="$1" java="$2" goal="${3:-package}"
  echo "BUILD $module"
  (cd "$ROOT/$module"; export JAVA_HOME="$java" PATH="$java/bin:$PATH"
   "${MVN[@]}" clean "$goal" -Dmaven.test.skip=true)
}
build sinergia-utils "$JAVA11" install
services=(log-manager communicator sinergia-user-manager sinergia-configurator sinergia-entity sinergia-client sinergia-client-doc sinergia-core sinergia-api sinergia-client-api sinergia-engine)
for service in "${services[@]}"; do
  java="$JAVA11"; [[ "$service" != sinergia-engine ]] || java="$JAVA24"
  build "$service" "$java"
done
build sinergia-infra/kie/sinergia-kjar "$JAVA11" install
for ui in admin client client-doc; do
  dir="sinergia-$ui-ui"; [[ "$ui" != client-doc ]] || dir=sinergia-client-ui-doc
  (cd "$ROOT/$dir"
   # Build against the lockfile; existing dependencies are usable only in an
   # explicitly selected workspace build.
   if [[ "${USE_INSTALLED_NODE_MODULES:-0}" != 1 ]]; then npm ci --legacy-peer-deps; fi
   npm run build)
done
python3 "$HERE/download-runtime.py" "$CACHE"
release="$OUT/sinergia-rocky10-$(date -u +%Y%m%dT%H%M%SZ)"
mkdir -p "$release"/{bin,jars,ui,runtime,sql,maven}
cp "$HERE/"*.py "$HERE/"*.sh "$HERE/"*.js "$release/bin/"
cp "$CACHE/"{jdk11.tar.gz,jdk24.tar.gz,wildfly.tar.gz,kie-server.war,business-central.war,runtime-lock.json} "$release/runtime/"
cp "$ROOT/sinergia-infra/scripts/serve-ui.js" "$release/bin/"
cp "$ROOT/sinergia-client-api/scripts/integration-keys.py" "$release/bin/client-api-integration-keys.py"
cp "$ROOT/sinergia-infra/scripts/provision-sinergia-kie.js" "$release/bin/"
cp "$ROOT/sinergia-infra/db/mongodb/init-sinergia-engine.js" "$release/bin/"
for service in "${services[@]}" sinergia-utils; do
  mapfile -t jars < <(find "$ROOT/$service/target" -maxdepth 1 -name '*.jar' ! -name '*sources*' ! -name '*javadoc*')
  [[ ${#jars[@]} = 1 ]] || { echo "Ambiguous/missing JAR: $service" >&2; exit 1; }
  cp "${jars[0]}" "$release/jars/$service.jar"
done
for ui in admin client client-doc; do
  mapfile -t indexes < <(find "$ROOT/$([[ "$ui" = client-doc ]] && echo sinergia-client-ui-doc || echo "sinergia-$ui-ui")/dist" -name index.html)
  [[ ${#indexes[@]} = 1 ]] || { echo "Missing/ambiguous UI: $ui" >&2; exit 1; }
  cp -R "$(dirname "${indexes[0]}")" "$release/ui/$ui"
done
# Walk all relative includes rather than maintaining a stale list of schemas.
python3 "$HERE/release_content.py" "$ROOT" "$release/sql"
cp "$ROOT/sinergia-infra/kie/sinergia-kjar/target/sinergia-workflows-1.0.0.jar" "$release/maven/"
cp "$ROOT/sinergia-infra/kie/sinergia-kjar/pom.xml" "$release/maven/sinergia-workflows-1.0.0.pom"
cp "$HERE/package.json" "$HERE/package-lock.json" "$release/bin/"
(cd "$release/bin"; npm ci --omit=dev --ignore-scripts --no-audit --no-fund)
cp "$ROOT/sinergia-wiki/installazione-rocky-linux."{md,html} "$release/"
cp "$ROOT/sinergia-wiki/verifica-installazione-rocky."{md,html} "$release/"
python3 "$HERE/release-manifest.py" "$release" "$ROOT"
(cd "$release/bin"; PYTHONDONTWRITEBYTECODE=1 SINERGIA_RELEASE="$release" SINERGIA_SOURCE="$ROOT" python3 -m unittest discover -p 'test_*.py')
(cd "$release"; find . -type f ! -name SHA256SUMS -print0 | sort -z | xargs -0 sha256sum > SHA256SUMS)
(cd "$release"; sha256sum --quiet -c SHA256SUMS)
tar -czf "$release.tar.gz" -C "$OUT" "$(basename "$release")"
(cd "$OUT"; sha256sum "$(basename "$release").tar.gz" > "$(basename "$release").tar.gz.sha256")
(cd "$OUT"; sha256sum -c "$(basename "$release").tar.gz.sha256")
printf 'RELEASE_READY=%s.tar.gz\n' "$release"