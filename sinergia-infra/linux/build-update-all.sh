#!/usr/bin/env bash
# Ricompila TUTTO (servizi, engine, KJAR, Admin UI, Client UI) e genera lo ZIP di
# aggiornamento Rocky. Da eseguire su Replit/CI, mai sul server Rocky.
# Uso: build-update-all.sh [DIRECTORY_OUTPUT]   (default: out/aggiornamento-rocky-DATA)
set -euo pipefail
umask 022
export PYTHONDONTWRITEBYTECODE=1
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../.." && pwd)"
OUT="$HERE/out"; CACHE="$HERE/cache"
FINAL="${1:-$OUT/aggiornamento-rocky-$(date -u +%Y%m%d-%H%M)}"
STAGE="$(mktemp -d /tmp/stage-codice.XXXXXX)"; rmdir "$STAGE"
for v in 11 24; do
  [[ -x "$CACHE/jdk$v/bin/java" ]] || { echo "JDK $v assente in $CACHE: eseguire download-runtime.py --toolchains-only" >&2; exit 1; }
done
MVN=(mvn --batch-mode --no-transfer-progress -Dmaven.test.skip=true)
[[ ! -f "$ROOT/maven-settings.xml" ]] || MVN+=(-s "$ROOT/maven-settings.xml")
mkdir -p "$OUT"
build() {  # modulo, jdk, goal, nome-log
  local dir="$1" jdk="$CACHE/jdk$2" goal="$3" log="$OUT/update-build-$4.log"
  echo "== BUILD $4 (JDK $2)"
  (cd "$ROOT/$dir"; JAVA_HOME="$jdk" PATH="$jdk/bin:$PATH" "${MVN[@]}" clean "$goal") > "$log" 2>&1 \
    || { tail -30 "$log" >&2; echo "Compilazione fallita: $4" >&2; exit 1; }
  grep -q "BUILD SUCCESS" "$log"
}
build sinergia-utils 11 install sinergia-utils
for s in log-manager communicator sinergia-user-manager sinergia-configurator sinergia-entity \
         sinergia-client sinergia-client-doc sinergia-core sinergia-api sinergia-client-api; do build "$s" 11 package "$s"; done
build sinergia-engine 24 package sinergia-engine
build sinergia-infra/kie/sinergia-kjar 11 install sinergia-kjar
for ui in admin client client-doc; do
  echo "== BUILD sinergia-$ui-ui (production)"
  dir="sinergia-$ui-ui"; [[ "$ui" != client-doc ]] || dir=sinergia-client-ui-doc
  (cd "$ROOT/$dir"
   [[ "${USE_INSTALLED_NODE_MODULES:-1}" = 1 ]] || npm ci --legacy-peer-deps
   npm run build) > "$OUT/ui-$ui.log" 2>&1 || { tail -30 "$OUT/ui-$ui.log" >&2; exit 1; }
done
echo "== ZIP"
python3 "$HERE/build-update-package.py" --output "$STAGE"
python3 "$HERE/build-full-update-package.py" --code-package "$STAGE/sinergia-rocky-code-update" --output "$FINAL"
rm -rf "$STAGE"
echo "Fatto. Il build UI production ha sostituito la dist servita da ng serve:"
echo "per la preview rifare: (cd sinergia-admin-ui && npx ng build --configuration development)"
