#!/bin/bash
# =============================================================================
# bootstrap.sh — Bootstrap completo dopo reset del container Replit
# Installa JDK24, Keycloak, prepara zoon-utils e crea infrastructure-start.sh
# Uso: bash zoon-infra/scripts/bootstrap.sh
# =============================================================================

set -euo pipefail

WORKSPACE=/home/runner/workspace
SERVICES_DIR=/home/runner/services

echo "=== ZOON Bootstrap $(date '+%Y-%m-%d %H:%M:%S') ==="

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
# 4. zoon-utils (install nel repo Maven locale)
# --------------------------------------------------------------------------
UTILS_DIR="$WORKSPACE/zoon-utils"
if [[ -d "$UTILS_DIR" ]]; then
  echo "[INSTALL] zoon-utils → Maven local repo..."
  (cd "$UTILS_DIR" && mvn install -q -DskipTests 2>&1 | tail -3)
  echo "[OK] zoon-utils installato"
else
  echo "[SKIP] zoon-utils non trovato in $UTILS_DIR"
fi

# --------------------------------------------------------------------------
# 5. Ricrea infrastructure-start.sh in /home/runner/services/
# --------------------------------------------------------------------------
INFRA_SRC="$WORKSPACE/zoon-infra/infrastructure/infrastructure-start.sh"
INFRA_DEST="$SERVICES_DIR/infrastructure-start.sh"

if [[ -f "$INFRA_SRC" ]]; then
  cp "$INFRA_SRC" "$INFRA_DEST"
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
    echo "        Aggiorna MONGOD_BIN in zoon-infra/config/env.conf e infrastructure-start.sh"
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
echo "  2. Avviare i microservizi:    bash $WORKSPACE/zoon-infra/scripts/start-all.sh"
echo "  3. Verificare lo stato:       bash $WORKSPACE/zoon-infra/scripts/status.sh"
