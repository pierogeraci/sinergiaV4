#!/bin/bash
# =============================================================================
# infrastructure-start.sh — Avvia MongoDB (RS), Keycloak e KIE Server (WildFly)
#
# Questo file è la copia canonica dello script di infrastruttura.
# bootstrap.sh lo copia automaticamente in /home/runner/services/ ad ogni reset.
# Il workflow Replit 'infrastructure' punta a /home/runner/services/infrastructure-start.sh
# =============================================================================
set -o pipefail

# Path hardcoded — evita find /nix/store lento
MONGOD_BIN=/nix/store/c3l5axlpfsvn0cj281si9dqvncai0r3n-mongodb-7.0.16/bin/mongod
DBPATH=/home/runner/services/mongodb
POSTGRES_BIN=/nix/store/bgwr5i8jf8jpg75rr53rz3fqv5k8yrwp-postgresql-16.10/bin
PGDATA=/home/runner/services/postgresql
export PGHOST=127.0.0.1
export PGPORT=5432
export PGUSER=postgres
export PGDATABASE=postgres

# ---- Setup Node.js per RS init ----
mkdir -p /tmp/mongonode
if [ ! -f /tmp/mongonode/node_modules/mongodb/package.json ]; then
  cd /tmp/mongonode
  echo '{"name":"rs-init","version":"1.0.0"}' > package.json
  npm install mongodb --silent 2>/dev/null
fi
cat > /tmp/mongonode/rs-init.js << 'JSEOF'
const { MongoClient } = require('mongodb');
(async () => {
  const uri = 'mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=5000';
  for (let i = 0; i < 20; i++) {
    try {
      const c = new MongoClient(uri);
      await c.connect();
      try {
        const s = await c.db('admin').command({ replSetGetStatus: 1 });
        console.log('[infra] RS OK: set=' + s.set + ' state=' + s.myState);
        await c.close(); process.exit(0);
      } catch(e) {
        if (e.code === 94 || e.codeName === 'NotYetInitialized') {
          await c.db('admin').command({ replSetInitiate: { _id:'rs0', members:[{_id:0,host:'localhost:27017'}] } });
          console.log('[infra] RS initialized');
          await c.close(); process.exit(0);
        }
        console.log('[infra] RS err:', e.message);
      }
      await c.close();
    } catch(e) { process.stdout.write('.'); }
    await new Promise(r => setTimeout(r, 2000));
  }
  console.error('[infra] RS init failed'); process.exit(1);
})();
JSEOF

# ---- MongoDB: avvia solo se non già in esecuzione ----
MONGOD_PID=$(pgrep -x mongod 2>/dev/null | head -1)
if [ -n "$MONGOD_PID" ]; then
  echo "[infra] MongoDB già in esecuzione (PID=$MONGOD_PID)"
else
  mkdir -p $DBPATH
  $MONGOD_BIN --replSet rs0 --dbpath $DBPATH --bind_ip_all --port 27017 \
    --logpath /tmp/mongod.log --logappend &
  MONGOD_PID=$!
  echo "[infra] MongoDB avviato PID=$MONGOD_PID"
  sleep 4
fi

# RS init con retry
cd /tmp/mongonode && node rs-init.js && echo "[infra] MongoDB + RS pronti"

# ---- PostgreSQL locale -------------------------------------------------------
# Il modulo PostgreSQL rende disponibili i binari ma non avvia un server. I dati
# vivono sotto /home/runner/services, quindi il riavvio è idempotente.
if "$POSTGRES_BIN/pg_ctl" -D "$PGDATA" status >/dev/null 2>&1; then
  echo "[infra] PostgreSQL già in esecuzione"
else
  if [ ! -f "$PGDATA/PG_VERSION" ]; then
    echo "[infra] Inizializzo PostgreSQL locale..."
    mkdir -p "$PGDATA"
    "$POSTGRES_BIN/initdb" -D "$PGDATA" --username=postgres --auth=trust --encoding=UTF8 --no-locale
  fi

  echo "[infra] Avvio PostgreSQL su :5432..."
  "$POSTGRES_BIN/pg_ctl" -D "$PGDATA" -l /tmp/postgresql.log \
    -o "-h 127.0.0.1 -p 5432 -k /tmp" start
fi

for _ in $(seq 1 15); do
  if "$POSTGRES_BIN/pg_isready" -h 127.0.0.1 -p 5432 -U postgres >/dev/null 2>&1; then
    echo "[infra] PostgreSQL pronto"
    break
  fi
  sleep 1
done

if ! "$POSTGRES_BIN/pg_isready" -h 127.0.0.1 -p 5432 -U postgres >/dev/null 2>&1; then
  echo "[infra] ERRORE: PostgreSQL non disponibile su :5432"
  exit 1
fi

# ---- Auto-restore DB se i dati mancano (es. dopo reset ambiente) ----
# Controlla se MongoDB (UserCollection) e PostgreSQL (ana_utn_tab) sono vuoti.
# Se vuoti → ripristina automaticamente dall'ultimo snapshot in db-backup/snapshots/latest.
DB_BACKUP_DIR=/home/runner/workspace/zoon-infra/db-backup
RESTORE_SCRIPT=$DB_BACKUP_DIR/restore-db.sh
LATEST_SNAP=$DB_BACKUP_DIR/snapshots/latest

if [ -f "$RESTORE_SCRIPT" ] && [ -d "$LATEST_SNAP" ]; then
  MONGO_EMPTY=$(node -e "
const {MongoClient}=require('mongodb');
(async()=>{
  const c=new MongoClient('mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=3000');
  try { await c.connect(); const n=await c.db('master').collection('UserCollection').countDocuments(); console.log(n); await c.close(); }
  catch(e){ console.log(0); }
})();" 2>/dev/null || echo "0")

  PG_EMPTY=$(psql -U postgres -d heliumdb -t -A \
    -c "SELECT count(*) FROM zoon_user_manager.ana_utn_tab" 2>/dev/null || echo "0")
  PG_EMPTY=$(echo "$PG_EMPTY" | tr -d '[:space:]')

  if [ "${MONGO_EMPTY:-0}" = "0" ] || [ "${PG_EMPTY:-0}" = "0" ]; then
    echo "[infra] ⚠ DB vuoti (Mongo UserCollection=$MONGO_EMPTY, PG ana_utn_tab=$PG_EMPTY)"
    echo "[infra] Avvio restore automatico da: $LATEST_SNAP"
    bash "$RESTORE_SCRIPT" "$LATEST_SNAP" 2>&1 | sed 's/^/[infra] /'
    echo "[infra] Restore completato"
    NEEDS_WIDGET_SEED=true
  else
    echo "[infra] DB già popolati (Mongo UserCollection=$MONGO_EMPTY utenti, PG ana_utn_tab=$PG_EMPTY utenti) — restore non necessario"
  fi
else
  echo "[infra] db-backup non trovato — salto restore automatico (esegui backup-db.sh per creare uno snapshot)"
fi

# ---- Seed entità widget della workplace ----
# In produzione le crea zoon-entity via PUT /sync/entities/config/, ma quella
# rotta apre prima una sessione sul Documentale (JCR/WildFly) che qui non c'è.
# Senza queste righe la workplace non ha configurazione e i box dinamici
# (myItems, myFavoritesItems, ...) restano vuoti. Lo script è idempotente.
WIDGET_SEED=/home/runner/workspace/zoon-infra/local/seed-workplace-widgets.sql
if [ -f "$WIDGET_SEED" ]; then
  WIDGET_COUNT=$(psql -U postgres -d heliumdb -t -A \
    -c "SELECT count(*) FROM zoon_entity.ana_ent_tab WHERE tpl_ent = '1'" 2>/dev/null || echo "0")
  WIDGET_COUNT=$(echo "$WIDGET_COUNT" | tr -d '[:space:]')
  if [ "${NEEDS_WIDGET_SEED:-false}" = "true" ] || [ "${WIDGET_COUNT:-0}" = "0" ]; then
    echo "[infra] Seed entità widget workplace (presenti: ${WIDGET_COUNT:-0})..."
    if psql -U postgres -d heliumdb -q -f "$WIDGET_SEED" >/dev/null 2>&1; then
      echo "[infra] Seed widget workplace OK"
    else
      echo "[infra] ⚠ Seed widget workplace fallito — la workplace resterà senza box dinamici"
    fi
  else
    echo "[infra] Entità widget workplace già presenti ($WIDGET_COUNT) — seed non necessario"
  fi
fi

# ---- Keycloak (background) — opzionale; disabilitato di default in AUTH_MODE=local ----
# Senza KIE Server i servizi girano in AUTH_MODE=local e Keycloak non serve.
WF=/home/runner/services/wildfly/wildfly-26.1.3.Final
if [ "${START_KEYCLOAK:-false}" != "true" ]; then
  echo "[infra] Keycloak saltato (START_KEYCLOAK=${START_KEYCLOAK:-false})"
elif [ ! -f "$WF/bin/standalone.sh" ]; then
  echo "[infra] WildFly non installato — Keycloak saltato"
else
  if pgrep -f "kc.sh\|quarkus-run.jar" > /dev/null 2>&1; then
    echo "[infra] Keycloak già in esecuzione"
  else
    KC_HOME=/home/runner/services/keycloak-26.0.7
    if [ -f "$KC_HOME/bin/kc.sh" ]; then
      JAVA_HOME=/home/runner/services/jdk24 PATH=/home/runner/services/jdk24/bin:$PATH \
      JAVA_OPTS_APPEND="-Dnet.bytebuddy.experimental=true" \
      KC_BOOTSTRAP_ADMIN_USERNAME=admin KC_BOOTSTRAP_ADMIN_PASSWORD=admin \
        $KC_HOME/bin/kc.sh start-dev --http-port=8000 >> /tmp/keycloak.log 2>&1 &
      echo "[infra] Keycloak avviato PID=$!"
    else
      echo "[infra] Keycloak non installato, salto (esegui bootstrap.sh)"
    fi
  fi

  # Setup idempotente client zoon-app + mapper (in background, attende KC pronto)
  SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
  for KC_SETUP in "$SCRIPT_DIR/keycloak-setup.sh" /home/runner/workspace/zoon-infra/infrastructure/keycloak-setup.sh; do
    if [ -f "$KC_SETUP" ]; then
      bash "$KC_SETUP" >> /tmp/keycloak-setup.log 2>&1 &
      echo "[infra] keycloak-setup.sh lanciato in background"
      break
    fi
  done
fi

# ---- KIE Server su WildFly con standalone-full.xml ----
# NOTA: richiede standalone-full.xml (non standalone.xml)
# Causa errore: jboss.ejb.default-resource-adapter-name-service not found
# Credenziali KIE uniche per add-user (bootstrap), avvio WildFly e provisioning
KIE_USER="${KIE_SERVER_USER:-admin}"
KIE_PASS="${KIE_SERVER_PASSWORD:-admin1!}"
WF=/home/runner/services/wildfly/wildfly-26.1.3.Final

# Crea utente KIE direttamente nei file properties (add-user.sh non funziona con JDK 24)
# Hash MD5 di admin:ApplicationRealm:admin1! calcolato una volta sola
if [ -f "$WF/standalone/configuration/application-users.properties" ]; then
  if ! grep -q "^${KIE_USER}=" "$WF/standalone/configuration/application-users.properties" 2>/dev/null; then
    HASH=$(echo -n "${KIE_USER}:ApplicationRealm:${KIE_PASS}" | md5sum | cut -d' ' -f1)
    echo "${KIE_USER}=${HASH}" >> "$WF/standalone/configuration/application-users.properties"
    echo "${KIE_USER}=kie-server,admin,rest-all" >> "$WF/standalone/configuration/application-roles.properties"
    echo "[infra] Utente KIE '${KIE_USER}' creato nei file WildFly"
  else
    echo "[infra] Utente KIE '${KIE_USER}' già presente"
  fi
fi

# Match the actual WildFly launcher only. Matching the generic word
# "standalone" also matches this script's own source/command line and can
# incorrectly skip the KIE Server startup.
# Inspect the actual process arguments. Avoid pgrep -f here: the workflow
# wrapper can contain the search expression itself and cause a false positive,
# which would skip WildFly startup and leave KIE provisioning waiting forever.
if ps -eo args= | grep -E '/bin/standalone\.sh( |$)' | grep -v '/bin/grep' > /dev/null 2>&1; then
  echo "[infra] KIE Server già in esecuzione"
elif [ -f "$WF/bin/standalone.sh" ]; then
  $WF/bin/standalone.sh \
    -c standalone-full.xml \
    -b 127.0.0.1 \
    -Djboss.http.port=8180 \
    "-Dorg.kie.server.id=kie-server" \
    "-Dorg.kie.server.user=$KIE_USER" \
    "-Dorg.kie.server.pwd=$KIE_PASS" \
    "-Dorg.kie.server.location=http://localhost:8180/kie-server/services/rest/server" \
    "-Dorg.kie.server.bypass.auth.user=true" \
    >> /tmp/wildfly.log 2>&1 &
  echo "[infra] KIE Server avviato PID=$!"
else
  echo "[infra] ERRORE: WildFly non installato — eseguire zoon-infra/scripts/bootstrap.sh (modulo Workflow NON disponibile)"
fi

# ---- Provisioning contenuto KIE (kjar + container + seed Mongo) ----
# Bloccante: attende readiness del KIE Server, deploya zoon-workflows e seedda
# KieServerConfig in Mongo. Un fallimento è segnalato chiaramente nei log del
# workflow e in /tmp/kie-provision.failed.
if [ -f "$WF/bin/standalone.sh" ] && [ -f /home/runner/workspace/zoon-infra/scripts/kie-provision.sh ]; then
  echo "[infra] KIE provisioning in corso (log: /tmp/kie-provision.log)..."
  rm -f /tmp/kie-provision.failed
  if KIE_SERVER_USER="$KIE_USER" KIE_SERVER_PASSWORD="$KIE_PASS" \
      bash /home/runner/workspace/zoon-infra/scripts/kie-provision.sh > /tmp/kie-provision.log 2>&1; then
    echo "[infra] KIE provisioning OK: container zoon-workflows_1.0.0 e KieServerConfig pronti"
  else
    touch /tmp/kie-provision.failed
    echo "[infra] ############################################################"
    echo "[infra] ERRORE: KIE provisioning FALLITO — il modulo Workflow NON funzionerà."
    echo "[infra] Dettagli (ultime righe di /tmp/kie-provision.log):"
    tail -5 /tmp/kie-provision.log | sed 's/^/[infra]   /'
    echo "[infra] ############################################################"
  fi
fi

# ---- Seed idempotente KieServerConfig (tenant master) ----
# Senza questo documento l'engine risponde NO_KIE_CONFIG_FOR_TENANT.
KIE_USER="${KIE_SERVER_USER:-admin}"
KIE_PASS="${KIE_SERVER_PASSWORD:-admin1!}"
cat > /tmp/mongonode/seed-kie.js << 'JSEOF'
const { MongoClient } = require('mongodb');
(async () => {
  const c = new MongoClient('mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=5000');
  await c.connect();
  await c.db('ZoonEngine').collection('KieServerConfig').updateOne(
    { tenantId: 'master' },
    { $set: { tenantId: 'master', type: 'kie-server',
              url: 'http://localhost:8180/kie-server/services/rest/server',
              username: process.env.KIE_USER, password: process.env.KIE_PASS } },
    { upsert: true });
  console.log('[infra] KieServerConfig seed OK (tenant master)');
  await c.close();
})().catch(e => { console.error('[infra] KieServerConfig seed err:', e.message); process.exit(0); });
JSEOF
(cd /tmp/mongonode && KIE_USER="$KIE_USER" KIE_PASS="$KIE_PASS" node seed-kie.js)

# ---- Admin UI (Angular dev server su :5000) ----
if lsof -i :5000 -sTCP:LISTEN -t >/dev/null 2>&1; then
  echo "[infra] Admin UI già in ascolto su :5000"
else
  cd /home/runner/workspace/zoon-admin-ui
  echo "[infra] Avvio Admin UI (ng serve :5000)..."
  ./node_modules/.bin/ng serve --host 0.0.0.0 --port 5000 --disable-host-check \
    --proxy-config proxy.conf.json >> /tmp/admin-ui.log 2>&1 &
  echo "[infra] Admin UI PID=$!"
fi

# ---- Client UI (Angular dev server su :4200) ----
if lsof -i :4200 -sTCP:LISTEN -t >/dev/null 2>&1; then
  echo "[infra] Client UI già in ascolto su :4200"
else
  cd /home/runner/workspace/zoon-client-ui
  if [ -d node_modules ]; then
    echo "[infra] Avvio Client UI (ng serve :4200)..."
    # Angular può terminare se avviato direttamente come figlio del workflow
    # durante il bootstrap parallelo dei microservizi. setsid/nohup separano
    # il dev server dal terminale, mantenendolo attivo per tutta la sessione.
    nohup setsid ./node_modules/.bin/ng serve --host 0.0.0.0 --port 4200 --disable-host-check \
      --proxy-config proxy.conf.json >> /tmp/client-ui.log 2>&1 < /dev/null &
    echo "[infra] Client UI PID=$!"
  else
    echo "[infra] Client UI: node_modules mancante — eseguire npm install in zoon-client-ui"
  fi
fi

# L'engine è avviato da un workflow separato in Replit. Il seed riprova finché
# l'engine e l'utente admin sono disponibili, senza mutare Mongo direttamente.
if [[ "${AUTH_MODE:-local}" == "local" && "${SEED_TAG_ENTITY:-true}" != "false" \
      && -f /home/runner/workspace/zoon-infra/scripts/seed-tag-entity.js ]]; then
  echo "[infra] Avvio seed API entità tag (log: /tmp/tag-seed.log)..."
  nohup node /home/runner/workspace/zoon-infra/scripts/seed-tag-entity.js \
    >> /tmp/tag-seed.log 2>&1 < /dev/null &
  echo "[infra] Tag seed PID=$!"
fi

# Mantieni processo vivo
wait $MONGOD_PID 2>/dev/null || tail -f /tmp/mongod.log
