#!/bin/bash
# =============================================================================
# bootstrap.sh — Bootstrap completo dopo reset del container Replit
# Installa JDK24, Keycloak, prepara sinergia-utils e crea infrastructure-start.sh
# Uso: bash sinergia-infra/scripts/bootstrap.sh
# =============================================================================

set -euo pipefail

WORKSPACE=/home/runner/workspace
SERVICES_DIR=/home/runner/services

echo "=== SINERGIA Bootstrap $(date '+%Y-%m-%d %H:%M:%S') ==="

# --------------------------------------------------------------------------
# 1. Directory dei servizi
# --------------------------------------------------------------------------
mkdir -p "$SERVICES_DIR"

# --------------------------------------------------------------------------
# 2. JDK 24 (Eclipse Temurin)
# --------------------------------------------------------------------------
JDK24_DIR="$SERVICES_DIR/jdk24"
if [[ -f "$JDK24_DIR/bin/java" ]]; then
  echo "[OK] JDK24 già presente: $($JDK24_DIR/bin/java -version 2>&1 | head -1)"
else
  echo "[INSTALL] Download JDK 24 (Temurin)..."
  TMP_JDK=$(mktemp -d)
  curl -fsSL -o "$TMP_JDK/jdk24.tar.gz" \
    "https://github.com/adoptium/temurin24-binaries/releases/download/jdk-24.0.1%2B9/OpenJDK24U-jdk_x64_linux_hotspot_24.0.1_9.tar.gz"
  mkdir -p "$JDK24_DIR"
  tar -xzf "$TMP_JDK/jdk24.tar.gz" --strip-components=1 -C "$JDK24_DIR"
  rm -rf "$TMP_JDK"
  echo "[OK] JDK24 installato: $($JDK24_DIR/bin/java -version 2>&1 | head -1)"
fi

# --------------------------------------------------------------------------
# 3. Keycloak 24.0.4
# --------------------------------------------------------------------------
KC_DIR="$SERVICES_DIR/keycloak/keycloak-24.0.4"
if [[ -f "$KC_DIR/bin/kc.sh" ]]; then
  echo "[OK] Keycloak già presente"
else
  echo "[INSTALL] Download Keycloak 24.0.4..."
  mkdir -p "$SERVICES_DIR/keycloak"
  TMP_KC=$(mktemp -d)
  curl -fsSL -o "$TMP_KC/kc.tar.gz" \
    "https://github.com/keycloak/keycloak/releases/download/24.0.4/keycloak-24.0.4.tar.gz"
  tar -xzf "$TMP_KC/kc.tar.gz" -C "$SERVICES_DIR/keycloak"
  rm -rf "$TMP_KC"
  echo "[OK] Keycloak installato"
fi

# --------------------------------------------------------------------------
# 3b. WildFly 26.1.3 + KIE Server 7.74.1 (modulo Workflow)
# Credenziali KIE da env (default allineati al workflow sinergia-engine)
# --------------------------------------------------------------------------
WF_DIR="$SERVICES_DIR/wildfly/wildfly-26.1.3.Final"
KIE_USER="${KIE_SERVER_USER:-admin}"
KIE_PASS="${KIE_SERVER_PASSWORD:-admin1!}"
if [[ -f "$WF_DIR/bin/standalone.sh" ]]; then
  echo "[OK] WildFly già presente"
else
  echo "[INSTALL] Download WildFly 26.1.3.Final..."
  mkdir -p "$SERVICES_DIR/wildfly"
  TMP_WF=$(mktemp -d)
  curl -fsSL -o "$TMP_WF/wf.tgz" \
    "https://github.com/wildfly/wildfly/releases/download/26.1.3.Final/wildfly-26.1.3.Final.tar.gz"
  tar -xzf "$TMP_WF/wf.tgz" -C "$SERVICES_DIR/wildfly"
  rm -rf "$TMP_WF"
  echo "[OK] WildFly installato"
fi
if [[ -f "$WF_DIR/standalone/deployments/kie-server.war" ]]; then
  echo "[OK] kie-server.war già presente"
else
  echo "[INSTALL] Download kie-server 7.74.1.Final (ee8)..."
  curl -fsSL -o "$WF_DIR/standalone/deployments/kie-server.war" \
    "https://repo1.maven.org/maven2/org/kie/server/kie-server/7.74.1.Final/kie-server-7.74.1.Final-ee8.war"
  echo "[OK] kie-server.war deployato"
fi
# JDK 11 per WildFly/add-user.sh — JDK24 NON è supportato (Policy.setPolicy rimosso)
# Installazione deterministica sotto $SERVICES_DIR (nessuna dipendenza da hash Nix)
JDK11_DIR="$SERVICES_DIR/jdk11"
if [[ -x "$JDK11_DIR/bin/java" ]]; then
  echo "[OK] JDK11 già presente: $($JDK11_DIR/bin/java -version 2>&1 | head -1)"
else
  echo "[INSTALL] Download JDK 11 (Temurin)..."
  TMP_J11=$(mktemp -d)
  curl -fsSL -o "$TMP_J11/jdk11.tar.gz" \
    "https://github.com/adoptium/temurin11-binaries/releases/download/jdk-11.0.27%2B6/OpenJDK11U-jdk_x64_linux_hotspot_11.0.27_6.tar.gz"
  mkdir -p "$JDK11_DIR"
  tar -xzf "$TMP_J11/jdk11.tar.gz" --strip-components=1 -C "$JDK11_DIR"
  rm -rf "$TMP_J11"
fi
if [[ ! -x "$JDK11_DIR/bin/java" ]]; then
  echo "[ERROR] JDK 11 non disponibile: WildFly/KIE non può essere configurato" >&2
  exit 1
fi
echo "[OK] JDK11 per WildFly: $JDK11_DIR"

# Utente applicativo KIE (idempotente) — DEVE riuscire, altrimenti KIE non è autenticabile
if ! JAVA_HOME="$JDK11_DIR" "$WF_DIR/bin/add-user.sh" -a -u "$KIE_USER" -p "$KIE_PASS" \
    -g kie-server,admin,rest-all >/dev/null 2>&1; then
  echo "[ERROR] add-user.sh fallito: utente KIE non configurato" >&2
  exit 1
fi
echo "[OK] utente KIE '$KIE_USER' configurato"

# Heap ridotto (~8GB RAM condivisi con 10 JVM) + JDK11 per l'avvio di WildFly
if ! grep -q "MaxMetaspaceSize=512m" "$WF_DIR/bin/standalone.conf"; then
  cat >> "$WF_DIR/bin/standalone.conf" <<WFEOF
JAVA_OPTS="-Xms256m -Xmx1g -XX:MaxMetaspaceSize=512m -XX:ActiveProcessorCount=2 -Djava.net.preferIPv4Stack=true"
WFEOF
  echo "[OK] JAVA_OPTS WildFly configurati"
fi
# Keep WildFly thread counts bounded when KIE runs alongside all microservices.
if ! grep -q "ActiveProcessorCount=2" "$WF_DIR/bin/standalone.conf"; then
  sed -i '/^JAVA_OPTS=/s/"$/ -XX:ActiveProcessorCount=2"/' "$WF_DIR/bin/standalone.conf"
  echo "[OK] WildFly CPU/thread limit configurato"
fi
# JAVA_HOME sempre allineato al JDK11 gestito (sovrascrive eventuali path stantii)
sed -i '/^JAVA_HOME=/d' "$WF_DIR/bin/standalone.conf"
echo "JAVA_HOME=$JDK11_DIR" >> "$WF_DIR/bin/standalone.conf"
echo "[OK] JAVA_HOME WildFly → $JDK11_DIR"

# --------------------------------------------------------------------------
# 4. sinergia-utils (install nel repo Maven locale)
# --------------------------------------------------------------------------
UTILS_DIR="$WORKSPACE/sinergia-utils"
MAVEN_SETTINGS="$WORKSPACE/maven-settings.xml"

# Un download Maven interrotto può lasciare JAR vuoti: Maven li considera già
# presenti e non tenta di scaricarli nuovamente. Eliminiamo soltanto questi
# artefatti impossibili, che Maven recupererà al build successivo.
if [[ -d "$HOME/.m2/repository" ]]; then
  find "$HOME/.m2/repository" -type f -name '*.jar' -size 0 -print -delete
fi

if [[ -d "$UTILS_DIR" ]]; then
  echo "[INSTALL] sinergia-utils → Maven local repo..."
  if [[ -f "$MAVEN_SETTINGS" ]]; then
    (cd "$UTILS_DIR" && mvn -s "$MAVEN_SETTINGS" install -q -DskipTests 2>&1 | tail -3)
  else
    (cd "$UTILS_DIR" && mvn install -q -DskipTests 2>&1 | tail -3)
  fi
  echo "[OK] sinergia-utils installato"
else
  echo "[SKIP] sinergia-utils non trovato in $UTILS_DIR"
fi

# --------------------------------------------------------------------------
# 5. Ricrea infrastructure-start.sh in /home/runner/services/
# --------------------------------------------------------------------------
INFRA_SRC="$WORKSPACE/sinergia-infra/infrastructure/infrastructure-start.sh"
INFRA_DEST="$SERVICES_DIR/infrastructure-start.sh"

if [[ -f "$INFRA_SRC" ]]; then
  printf '#!/usr/bin/env bash\nexec bash "%s" "$@"\n' "$INFRA_SRC" > "$INFRA_DEST"
  chmod +x "$INFRA_DEST"
  echo "[OK] infrastructure-start.sh copiato in $SERVICES_DIR"
else
  echo "[WARN] $INFRA_SRC non trovato"
fi

# --------------------------------------------------------------------------
# 6. MongoDB: verifica path binario
# --------------------------------------------------------------------------
MONGOD_BIN=/nix/store/c3l5axlpfsvn0cj281si9dqvncai0r3n-mongodb-7.0.16/bin/mongod
if [[ ! -f "$MONGOD_BIN" ]]; then
  echo "[WARN] mongod non trovato nel path hardcoded. Ricerca nel Nix store..."
  MONGOD_FOUND=$(find /nix/store -name "mongod" -path "*/mongodb*/bin/mongod" 2>/dev/null | head -1)
  if [[ -n "$MONGOD_FOUND" ]]; then
    echo "[FOUND] $MONGOD_FOUND"
    echo "        Aggiorna MONGOD_BIN in sinergia-infra/config/env.conf e infrastructure-start.sh"
  else
    echo "[ERROR] mongod non trovato — verificare che il pacchetto MongoDB sia in replit.nix"
  fi
else
  echo "[OK] mongod trovato: $MONGOD_BIN"
fi

# --------------------------------------------------------------------------
# Fine
# --------------------------------------------------------------------------
echo ""
echo "=== Bootstrap completato ==="
echo ""
echo "Prossimi passi:"
echo "  1. Avviare l'infrastruttura:  workflow 'infrastructure' oppure bash $INFRA_DEST"
echo "  2. Avviare i microservizi:    bash $WORKSPACE/sinergia-infra/scripts/start-all.sh"
echo "  3. Verificare lo stato:       bash $WORKSPACE/sinergia-infra/scripts/status.sh"
