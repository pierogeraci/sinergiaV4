---
name: Replit infra bootstrap
description: Come avviare l'ambiente Replit da zero dopo un reset (script, path, JDK24, Admin UI proxy).
---

# Replit infra bootstrap

## Regola
Ad ogni reset dell'ambiente Replit, `/home/runner/services/` è vuoto. Il workflow `infrastructure` punta a `/home/runner/services/infrastructure-start.sh` ma lo script originale è in `zoon-infra/infrastructure/infrastructure-start.sh`.

**Why:** L'ambiente Replit è effimero. Bootstrap.sh è previsto per copiare gli script e installare JDK24 automaticamente, ma non viene invocato automaticamente.

## Come avviare da zero (passi manuali finché non automatizzato — task #30)

1. Copia script infra:
   ```bash
   mkdir -p /home/runner/services
   cp /home/runner/workspace/zoon-infra/infrastructure/infrastructure-start.sh /home/runner/services/
   ```

2. Scarica JDK24 (richiede ~200MB, ~2min):
   ```bash
   mkdir -p /home/runner/services/jdk24
   curl -fsSL -o /tmp/jdk24.tar.gz \
     "https://github.com/adoptium/temurin24-binaries/releases/download/jdk-24.0.1%2B9/OpenJDK24U-jdk_x64_linux_hotspot_24.0.1_9.tar.gz"
   tar -xzf /tmp/jdk24.tar.gz --strip-components=1 -C /home/runner/services/jdk24
   ```

3. Avvia workflow in ordine:
   - `infrastructure` (MongoDB RS + KieServerConfig seed + Admin UI ng serve)
   - `log-manager`
   - `communicator`, `zoon-configurator`, `zoon-entity`, `zoon-user-manager` (parallelo)
   - `zoon-client`, `zoon-core`, `zoon-api`, `zoon-engine` (parallelo)

## Admin UI su Replit
- Servita da `ng serve` sul sorgente Angular in `/home/runner/workspace/zoon-admin-ui/`
- Usa proxy (`proxy.conf.json`): `/api/*` e `/public/*` → `http://localhost:8085` (zoon-engine)
- `BASE_PATH_BE: ""` in `environment.json` funziona perché il proxy gestisce il routing
- Su Windows invece non c'è proxy → `BASE_PATH_BE` deve essere `http://localhost:8085`

## KIE Server
- Bootstrap installa WildFly 26.1.3, KIE Server 7.74.1 e JDK 11 sotto `/home/runner/services`; `START_KEYCLOAK=false` lascia Keycloak spento.
- Il controllo del processo WildFly deve cercare `standalone.sh` reale, non la stringa generica `standalone`, altrimenti lo script può saltare erroneamente l’avvio e bloccare il provisioning.
- Il provisioning completo verifica container `zoon-workflows_1.0.0` e processo `zoon.ApprovalProcess`; `KieServerConfig` viene seedato in MongoDB per il tenant `master`.

**How to apply:** Prima di avviare i workflow dopo un reset, esegui i passi 1-2.

## Aggiornamento (15 ago 2026) — passi extra dopo reset
- Anche `~/.m2` sparisce → `cd zoon-utils && mvn install -DskipTests` PRIMA di riavviare i servizi (altrimenti tutti falliscono su zoon-utils:1.0.0).
- Dopo un reset può restare un JAR Maven vuoto/corrotto con errore `ZipException`; rimuovere quel JAR e i relativi `.lastUpdated` prima del build.
- Keycloak 26.0.7 va riscaricato: `curl -L https://github.com/keycloak/keycloak/releases/download/26.0.7/keycloak-26.0.7.tar.gz | tar xz -C /home/runner/services/`; il client zoon-app+mapper viene ricreato in automatico da keycloak-setup.sh (copiarlo in /home/runner/services insieme a infrastructure-start.sh).
- MongoDB riparte VUOTO (dbpath in /home/runner/services): eseguire il seed completo da **`mongo-seed-post-reset.md`** (ZoonApplicationRoleModel → GroupCollection → RoleCollection → ProfileCollection → UserCollection con profileList embedded e searchable:true). Postgres invece persiste.
- I fat jar in target/ sopravvivono: zoon-engine non ricompila nel workflow, il jar esistente basta.

## Ordine di avvio dopo un reset Mongo (15 ago 2026)
- In auth.mode=local, zoon-engine risolve gli header di contesto (x-role-id/x-group-id/x-profile-id) dal primo documento delle collection Mongo **una sola volta** e li cachea per tutta la vita del processo (LocalContextHeadersFilter).
- **Why:** se l'engine parte con Mongo vuoto e ruolo/profilo vengono creati dopo, la cache resta vuota → 500 su tutti gli endpoint /ws-impl (bootstrap Workplace della Client UI fallisce con spinner infinito, ma il login riesce).
- **How to apply:** dopo aver (ri)creato ruolo/profilo in Mongo, riavviare zoon-engine. Inoltre riallineare Postgres: `zoon_user_manager.ana_pfl_utn_tab.jcr_uuid` e `ana_rol_tab.jcr_uuid` devono contenere gli ObjectId Mongo correnti di profilo e ruolo.
- Da ago 2026 esiste un dump completo Mongo (master+ZoonEngine, EJSON) in `zoon-infra/db-dumps/` con script dump/restore: dopo un reset usare `mongo-restore.js` invece del seed manuale, poi riavviare zoon-engine (vedi README nella cartella).

## CORS_URL e dominio replit.dev (15 ago 2026)
- Il dominio di anteprima `$REPLIT_DEV_DOMAIN` cambia a ogni reset dell'ambiente; l'env condiviso `CORS_URL` (letto da zoon-client e altri servizi) resta col dominio vecchio → il login dalla preview esterna fallisce con **403 "Invalid CORS request"** (da localhost:4200 invece funziona).
- **How to apply:** dopo un reset aggiornare CORS_URL includendo il dominio corrente **con le porte**: `https://$REPLIT_DEV_DOMAIN`, `...:4200`, `...:5000` (l'Origin del browser include la porta), poi riavviare zoon-client.

## Backup/restore DB (verificato 17/08/2026 su reset reale)
- Backup: `bash zoon-infra/db-backup/backup-db.sh [etichetta]` → snapshot in `zoon-infra/db-backup/snapshots/<ts>/` + aggiornare symlink `latest`.
- Auto-restore: hook già in `infrastructure-start.sh` — se Mongo UserCollection o PG ana_utn_tab sono vuoti, ripristina da `snapshots/latest`. Funziona: dopo reset del 17/08 ha reimportato 25 collection senza intervento.
- PG (helium) PERSISTE ai reset; solo Mongo (dbpath in /home/runner/services) va perso. Il symlink `latest` va aggiornato dopo ogni backup significativo, altrimenti il restore usa dati vecchi.
- Dopo reset: `bash zoon-infra/scripts/bootstrap.sh` → riavvia workflow `infrastructure` (auto-restore) → riavvia gli altri workflow. Fallimenti Maven `.jar.part (No such file or directory)` al primo build sono transitori: basta riavviare il workflow.
