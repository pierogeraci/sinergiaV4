#!/usr/bin/env bash
# Local KIE only. No Keycloak, DB initialization, restore or provisioning
# (the jBPM database is created once by replit_kie_persistence.py install).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CACHE="$ROOT/sinergia-infra/linux/cache"
WF="$CACHE/wildfly-26.1.3.Final"
test -f "$WF/bin/standalone.sh" || { echo "Installare prima WildFly dalla cache verificata" >&2; exit 1; }
test -f "$WF/standalone/deployments/kie-server.war" || { echo "KIE WAR assente" >&2; exit 1; }
bash "$ROOT/sinergia-infra/scripts/ensure-replit-maven-artifacts.sh"
# Process instances, tasks and timers live in PostgreSQL (sinergia_jbpm), never
# in the in-memory H2 ExampleDS. Without the installed database KIE does not start.
python3 "$ROOT/sinergia-infra/scripts/replit_kie_persistence.py" prepare
export JAVA_HOME="$CACHE/jdk11"
export PATH="$JAVA_HOME/bin:$PATH"
PERSISTENCE_OPTS="-Dorg.kie.server.persistence.ds=java:jboss/datasources/SinergiaJbpmDS -Dorg.kie.server.persistence.dialect=org.hibernate.dialect.PostgreSQL95Dialect -Dorg.kie.persistence.postgresql.useBytea=true -Dorg.kie.persistence.postgresql.useText=true"
export JAVA_OPTS="-Xms128m -Xmx768m -XX:ActiveProcessorCount=2 -Djava.net.preferIPv4Stack=true -Dorg.kie.server.id=sinergia-replit -Dorg.kie.server.location=http://127.0.0.1:18180/kie-server/services/rest/server -Dkie.maven.settings.custom=$ROOT/maven-settings.xml $PERSISTENCE_OPTS"
exec bash "$WF/bin/standalone.sh" -c standalone-full.xml \
  -Djboss.socket.binding.port-offset=10100 -b 127.0.0.1 -bmanagement 127.0.0.1