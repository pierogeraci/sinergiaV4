---
name: zoon-engine infra setup
description: Come avviare l'infrastruttura richiesta da zoon-engine su Replit
---

# Infrastruttura zoon-engine su Replit

## ⚠️ Rebuild obbligatorio dopo modifiche sorgenti
Il workflow `zoon-engine` originariamente lanciava il JAR direttamente senza `mvn clean package`. Ora corretto nel `.replit`. Se le modifiche Java non hanno effetto, verificare che il JAR sia più recente dei sorgenti. Rebuild manuale: `cd /home/runner/workspace/zoon-engine && JAVA_HOME=/home/runner/services/jdk24 mvn clean package -DskipTests -q`.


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

## Aggiornamenti (ago 2026)
- **KIE pronto e testato**: con WildFly+kie-server.war installati e il documento KieServerConfig (db ZoonEngine) per il tenant, la pagina Workflow carica senza TECHNICAL_ERROR_FAILED_RETRIVE_ACTIVE_PROCESSES; lista container vuota è normale senza processi deployati.
- **/home/runner/services può essere ripulito tra sessioni**: WildFly era sparito; reinstallare da https://github.com/wildfly/wildfly/releases (26.1.3.Final) + kie-server-7.74.1.Final-ee8.war da Maven Central in standalone/deployments.
- **RAM limite (~8GB, 10 JVM attive)**: Business Central (~2-3GB heap) NON può girare insieme a tutti i microservizi → deployare solo kie-server.war. JAVA_OPTS in standalone.conf: -Xmx1g -XX:MaxMetaspaceSize=512m.
- **Utente KIE**: add-user.sh -a -u <user> -p <password> -g kie-server,admin,rest-all (credenziali negli env del workflow zoon-engine).
- **KieServerConfig per-tenant in Mongo** (db ZoonEngine, collection KieServerConfig): serve un documento per il tenant del JWT (es. "master") con url/username/password del KIE Server, altrimenti NO_KIE_CONFIG_FOR_TENANT.
- **Download in background muoiono col termine della shell**: scaricare in foreground con timeout adeguato.
- **Ripristino dopo reset del container**: `bash zoon-infra/scripts/bootstrap.sh` reinstalla JDK24/Keycloak, installa zoon-utils e ricopia infrastructure-start.sh in /home/runner/services; poi `zoon-infra/db/mongodb/init-mongo.sh` ricrea le collection. ATTENZIONE: il dbpath Mongo è sotto /home/runner/services → **i dati Mongo si perdono al reset** (i seed di test vanno ricreati); Postgres (helium, Replit-managed) invece sopravvive, incluso testadmin/pwd_hash. Il primo login può fallire finché zoon-user-manager non è completamente su.
- **Post-merge**: script `scripts/post-merge.sh` configurato in .replit (no-op + install zoon-utils se manca); i workflow ricompilano da soli al riavvio.
- **Compatibilità Java di WildFly/KIE**: non trattare ogni JDK ≥17 come incompatibile. WildFly 26.1.3 con KIE 7.74.1 è stato avviato correttamente anche con GraalVM Java 19; JDK24 resta incompatibile con i vecchi script per la rimozione di `Policy.setPolicy`. **Why:** il limite «solo JDK11» era troppo restrittivo rispetto all'avvio effettivamente verificato. **How to apply:** mantenere separata la JVM di KIE da quella JDK24 dell'Engine; usare il runtime compatibile già collaudato o JDK11, senza sostituirlo implicitamente.
- **BPMN per jBPM 7**: evitare ioSpecification/dataInput senza itemDefinition (NPE del parser).
- **CORS: il browser dei test usa `http://127.0.0.1:5000`** (non localhost) → CORS_URL deve includere entrambi; dopo modifica riavviare TUTTI i servizi che leggono CORS_URL, non solo engine.
