---
name: WildFly KIE user creation on Replit
description: add-user.sh non funziona con JDK 24; bisogna scrivere direttamente nei file properties
---

## Regola
`add-user.sh` di WildFly 26 lancia una JVM con Security Manager che JDK 24 rifiuta
(`UnsupportedOperationException: Setting a system-wide Policy object is not supported`).
Il comando sembra completare ma l'utente NON viene scritto nel file.

## Come applicare
Scrivere direttamente nei file properties di WildFly con hash MD5:

```bash
KIE_USER=admin
KIE_PASS="admin1!"
HASH=$(echo -n "${KIE_USER}:ApplicationRealm:${KIE_PASS}" | md5sum | cut -d' ' -f1)
echo "${KIE_USER}=${HASH}" >> $WF/standalone/configuration/application-users.properties
echo "${KIE_USER}=kie-server,admin,rest-all" >> $WF/standalone/configuration/application-roles.properties
```

**Why:** WildFly 26 richiede JDK 11; Replit ha solo JDK 24. L'approccio diretto al file bypassa la JVM di add-user.sh.

**How to apply:** già integrato in `infrastructure-start.sh` (blocco "Crea utente KIE" prima dell'avvio di standalone.sh). Si esegue automaticamente ad ogni reset se WildFly è installato.

## WildFly su Replit — path e note
- Path: `/home/runner/services/wildfly/wildfly-26.1.3.Final`
- KIE Server WAR: `standalone/deployments/kie-server.war` (kie-server-7.74.1.Final-ee8.war rinominato)
- Heap limitato: aggiunta riga `JAVA_OPTS="-Xms128m -Xmx768m -XX:MaxMetaspaceSize=256m"` in `bin/standalone.conf`
- WildFly **non** sopravvive al reset Replit (installato in /home/runner/services) → va reinstallato via bootstrap
- Provisioning KJAR: `bash zoon-infra/scripts/kie-provision.sh` (idempotente)
