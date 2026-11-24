#!/usr/bin/env bash
# Collaudo locale della regola InviaDocumentoPush contro il mock (porta 9301).
# Uso: bash collaudo.sh <itemId documento> [tenant]
# Prerequisiti: mock avviato (python3 ../mock_conservazione.py), engine su 127.0.0.1:8085, Mongo 27029.
set -euo pipefail
ITEM_ID="${1:?itemId del documento}"
TENANT="${2:-master}"
HERE="$(cd "$(dirname "$0")" && pwd)"
RULE_SRC="$HERE/../../../sinergia-wiki/esempi-regole/InviaDocumentoPush.java"
MONGO_URI="mongodb://127.0.0.1:27029/master?directConnection=true"
TMP="$(mktemp -d)"
trap 'mongo --quiet "$MONGO_URI" --eval "db.RuleModel.deleteMany({name:{\$in:[\"InviaDocumentoPushTest\",\"TestRunnerInviaDocumentoPush\"]}})" >/dev/null; rm -rf "$TMP"' EXIT
# Copia temporanea della regola: stessa logica, URL del mock.
sed -e 's/public class InviaDocumentoPush /public class InviaDocumentoPushTest /' \
    -e 's|"http://192.168.9.199:9301"|"http://127.0.0.1:9301"|' "$RULE_SRC" > "$TMP/InviaDocumentoPushTest.java"
python3 - "$TMP" "$HERE/TestRunnerInviaDocumentoPush.java" > "$TMP/ins.js" <<'PY'
import json, sys
tmp, runner = sys.argv[1], sys.argv[2]
rules = {"InviaDocumentoPushTest": open(tmp + "/InviaDocumentoPushTest.java").read(),
         "TestRunnerInviaDocumentoPush": open(runner).read()}
print("db.RuleModel.deleteMany({name:{$in:%s}});" % json.dumps(list(rules)))
for name, code in rules.items():
    print("db.RuleModel.insertOne({name:%s,description:'TEMP collaudo',code:%s,language:'Java',usage:'action',"
          "_class:'it.csa.sinergia.engine.infrastructure.persistence.entity.RuleDocument',creationDate:new Date()});"
          % (json.dumps(name), json.dumps(code)))
PY
mongo --quiet "$MONGO_URI" "$TMP/ins.js" >/dev/null
curl -s -m 120 -X POST http://127.0.0.1:8085/ws-impl/rules -H "X-Tenant-Id: $TENANT" \
  -H 'Content-Type: application/json' \
  -d "{\"name\":\"TestRunnerInviaDocumentoPush\",\"parameters\":{\"itemId\":\"$ITEM_ID\",\"tenantId\":\"$TENANT\"}}"
echo
