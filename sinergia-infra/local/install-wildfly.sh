#!/usr/bin/env bash
# =============================================================================
# install-wildfly.sh — Installa WildFly 26.1.3 + KIE Server 7.74.1 in locale
#
# Uso:
#   bash sinergia-infra/local/install-wildfly.sh [--dir /opt/sinergia-services]
#
# Default install dir: /opt/sinergia-services (modificabile con --dir)
# Richiede: curl, tar, JDK 11 nel PATH (o JAVA_HOME impostato)
# =============================================================================

set -euo pipefail

INSTALL_DIR="/opt/sinergia-services"
while [[ $# -gt 0 ]]; do
  case "$1" in
    --dir) INSTALL_DIR="$2"; shift 2 ;;
    *) shift ;;
  esac
done

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
[ -z "${JAVA11_HOME:-}" ] && source "$SCRIPT_DIR/env.local.sh" 2>/dev/null || true

KIE_USER="${KIE_SERVER_USER:-admin}"
KIE_PASS="${KIE_SERVER_PASSWORD:-admin1!}"
WF_VERSION="26.1.3.Final"
KIE_VERSION="7.74.1.Final"
WF_DIR="$INSTALL_DIR/wildfly/wildfly-$WF_VERSION"

echo "=== Installazione WildFly $WF_VERSION + KIE Server $KIE_VERSION ==="
echo "    Directory: $INSTALL_DIR"
echo ""

mkdir -p "$INSTALL_DIR/wildfly"

# --------------------------------------------------------------------------
# 1. WildFly
# --------------------------------------------------------------------------
if [ -f "$WF_DIR/bin/standalone.sh" ]; then
  echo "[OK] WildFly già installato in $WF_DIR"
else
  echo "[DOWNLOAD] WildFly $WF_VERSION (~200 MB)..."
  TMP=$(mktemp -d)
  curl -fsSL -o "$TMP/wf.tgz" \
    "https://github.com/wildfly/wildfly/releases/download/$WF_VERSION/wildfly-$WF_VERSION.tar.gz"
  echo "[EXTRACT] ..."
  tar -xzf "$TMP/wf.tgz" -C "$INSTALL_DIR/wildfly"
  rm -rf "$TMP"
  echo "[OK] WildFly installato in $WF_DIR"
fi

# --------------------------------------------------------------------------
# 2. KIE Server WAR
# --------------------------------------------------------------------------
WAR="$WF_DIR/standalone/deployments/kie-server.war"
if [ -f "$WAR" ]; then
  echo "[OK] kie-server.war già presente"
else
  echo "[DOWNLOAD] kie-server-$KIE_VERSION-ee8.war (~100 MB)..."
  curl -fsSL -o "$WAR" \
    "https://repo1.maven.org/maven2/org/kie/server/kie-server/$KIE_VERSION/kie-server-$KIE_VERSION-ee8.war"
  echo "[OK] kie-server.war deployato"
fi

# --------------------------------------------------------------------------
# 3. Utente applicativo KIE
# --------------------------------------------------------------------------
echo "[CONFIG] Utente KIE '$KIE_USER'..."
JAVA_HOME="${JAVA11_HOME:-$(dirname $(dirname $(which java)))}" \
  "$WF_DIR/bin/add-user.sh" -a \
    -u "$KIE_USER" -p "$KIE_PASS" \
    -g "kie-server,admin,rest-all" \
  >/dev/null 2>&1 \
  && echo "[OK] Utente KIE configurato" \
  || echo "[WARN] add-user.sh fallito — verificare manualmente"

# --------------------------------------------------------------------------
# 4. Ottimizzazione heap (ambienti con poca RAM)
# --------------------------------------------------------------------------
CONF="$WF_DIR/bin/standalone.conf"
if ! grep -q "MaxMetaspaceSize=512m" "$CONF"; then
  cat >> "$CONF" <<'EOF'
# Heap ridotto per coesistenza con altri servizi JVM
JAVA_OPTS="-Xms256m -Xmx1g -XX:MaxMetaspaceSize=512m -Djava.net.preferIPv4Stack=true"
EOF
  echo "[OK] JAVA_OPTS configurati in standalone.conf"
fi

# --------------------------------------------------------------------------
# Fine
# --------------------------------------------------------------------------
echo ""
echo "=== Installazione completata ==="
echo ""
echo "  WildFly:    $WF_DIR"
echo "  KIE Server: $WAR"
echo ""
echo "  Avvio manuale:"
echo "    $WF_DIR/bin/standalone.sh -c standalone-full.xml -b 127.0.0.1 -Djboss.http.port=8180"
echo ""
echo "  Oppure avvia tutto con: bash sinergia-infra/local/start-local.sh"
echo ""
echo "  Verifica: curl http://localhost:8180/kie-server/services/rest/server -u $KIE_USER:'$KIE_PASS'"
