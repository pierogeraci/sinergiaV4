#!/usr/bin/env bash
set -euo pipefail
cd /home/runner/workspace
root="$PWD"
base="$root/generated-artifacts/sinergiapa-librerie"
stamp="$(date -u +%Y%m%dT%H%M%SZ)"
export MAVEN_OPTS="-Xmx768m -XX:ActiveProcessorCount=2"
for module in sinergia-utils log-manager communicator sinergia-user-manager sinergia-configurator sinergia-entity sinergia-engine sinergia-core sinergia-api sinergia-client sinergia-client-doc sinergia-client-api; do
  export JAVA_HOME="$root/sinergia-infra/linux/cache/jdk11"
  if [[ "$module" == sinergia-engine ]]; then
    export JAVA_HOME="$root/sinergia-infra/linux/cache/jdk24"
  fi
  goal=package
  if [[ "$module" == sinergia-utils ]]; then goal=install; fi
  echo "BUILD $module"
  (cd "$root/$module" && PATH="$JAVA_HOME/bin:$PATH" mvn -B --no-transfer-progress -s "$root/maven-settings.xml" clean "$goal" -Dmaven.test.skip=true) > "$base/build-$module.log" 2>&1 || {
    echo "BUILD FAILED: $module (vedere build-$module.log)"
    exit 1
  }
  echo "BUILD SUCCESS $module"
done
echo "BUILD sinergia-admin-ui"
(cd "$root/sinergia-admin-ui" && NG_BUILD_MAX_WORKERS=2 NODE_OPTIONS=--max-old-space-size=2048 \
  npm run build -- --configuration development --optimization=true --source-map=false \
  --extract-licenses=true --output-hashing=all --output-path="$base/admin-build") > "$base/build-sinergia-admin-ui.log" 2>&1
echo "BUILD SUCCESS" >> "$base/build-sinergia-admin-ui.log"
python3 -m unittest discover -s sinergia-infra/client-workspace -p test_binary_update.py > "$base/updater-tests.log" 2>&1
new="$base/pacchetto-new-$stamp"
python3 sinergia-infra/client-workspace/binary_update.py build --root "$root" --logs "$base" --output "$new" --admin-ui-dist "$base/admin-build" > "$base/package-result-new.json"
(cd "$new/sinergiapa-librerie" && sha256sum -c SHA256SUMS)
(cd "$new" && sha256sum -c sinergiapa-librerie.zip.sha256)
if [[ -e "$base/pacchetto" ]]; then
  mv "$base/pacchetto" "$base/pacchetto-previous-$stamp"
fi
mv "$new" "$base/pacchetto"
python3 - "$base" <<'PY'
import json, sys
from pathlib import Path
base = Path(sys.argv[1])
result = json.loads((base / "package-result-new.json").read_text())
result["zip"] = str(base / "pacchetto/sinergiapa-librerie.zip")
(base / "package-result.json").write_text(json.dumps(result, indent=2) + "\n")
(base / "package-result-new.json").unlink()
print(json.dumps(result, indent=2))
PY
