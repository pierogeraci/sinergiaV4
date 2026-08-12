---
name: zoon-engine infra setup
description: Come avviare l'infrastruttura richiesta da zoon-engine su Replit
---

# Infrastruttura zoon-engine su Replit

## Percorsi installati (hardcoded — evitare find /nix/store che è lento)
- **JDK 24**: `/home/runner/services/jdk24/bin/java`
- **mongod**: `/nix/store/c3l5axlpfsvn0cj281si9dqvncai0r3n-mongodb-7.0.16/bin/mongod`
- **Keycloak 24.0.4**: `/home/runner/services/keycloak/keycloak-24.0.4/bin/kc.sh`
- **WildFly 26.1.3**: `/home/runner/services/wildfly/wildfly-26.1.3.Final/bin/standalone.sh`
- **KIE Server WAR**: già deployato in `wildfly-26.1.3.Final/standalone/deployments/kie-server.war`

## MongoDB Replica Set init
Usare **Node.js** con `directConnection=true` (NON il mongo shell Nix che va in timeout):
```javascript
const c = new MongoClient('mongodb://localhost:27017/?directConnection=true&serverSelectionTimeoutMS=5000');
await c.db('admin').command({ replSetInitiate: { _id:'rs0', members:[{_id:0,host:'localhost:27017'}] } });
```
- Pacchetto npm: installato in `/tmp/mongonode/node_modules/mongodb`
- Script: `/tmp/mongonode/rs-init.js`

## KIE Server su WildFly
Richiede **standalone-full.xml** (NON standalone.xml) — altrimenti fallisce con `jboss.ejb.default-resource-adapter-name-service not found`.

## JbpmConfig fix
`@Lazy` aggiunto al bean `kieServicesClient()` in `JbpmConfig.java` — evita che il startup fallisca se KIE Server non è ancora pronto.

## Workflow limit (10/10)
MongoDB + Keycloak + KIE Server sono unificati nel workflow `infrastructure` (bash /home/runner/services/infrastructure-start.sh).
`zoon-engine` usa il workflow dedicato con `JAVA_HOME=/home/runner/services/jdk24`.

## zoo-engine porta
`SERVER_PORT=8085` — risponde 401 (OAuth2 JWT richiesto) quando avviato correttamente.
