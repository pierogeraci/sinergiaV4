# Sinergia — Installazione su Windows (pacchetto con build precompilati)

Questo pacchetto contiene **tutti i build già compilati** della piattaforma Sinergia e gli script per avviarla su una macchina Windows (testato per: Intel Core i7, 32 GB RAM, Windows 10/11 64-bit).

I JAR Java e la build Angular sono **multipiattaforma**: gli stessi file compilati su Linux funzionano su Windows senza ricompilazione.

---

## Contenuto del pacchetto

```
local-windows\
├── README.md               ← questa guida
├── env.local.bat           ← variabili d'ambiente (DA PERSONALIZZARE)
├── db-init.bat             ← inizializza PostgreSQL + MongoDB (prima volta)
├── start-kie.bat           ← avvia WildFly/KIE Server
├── start-keycloak.bat      ← avvia Keycloak (opzionale)
├── start-all.bat           ← avvia tutti i microservizi + Admin UI
├── restore-db.bat          ← ripristina PostgreSQL + MongoDB dallo snapshot
├── start-admin-ui.bat      ← avvia solo l'Admin UI (:5000)
├── start-client-ui.bat     ← avvia solo la Client UI (:4200)
├── stop-all.bat            ← ferma tutti i servizi
├── check-status.bat        ← verifica che tutto risponda
│
├── builds\                 ← BUILD PRECOMPILATI
│   ├── log-manager-1.6.0.jar
│   ├── communicator-1.7.0.jar
│   ├── sinergia-configurator-1.9.0.jar
│   ├── sinergia-entity-1.8.1.jar
│   ├── sinergia-user-manager-1.10.0-SNAPSHOT.jar
│   ├── sinergia-client-1.9.1.jar
│   ├── sinergia-core-1.9.1.jar
│   ├── sinergia-api-1.9.0.jar
│   ├── sinergia-engine-0.0.1-SNAPSHOT.jar     ← richiede JDK 24
│   ├── sinergia-workflows-1.0.0.jar           ← KJAR processi BPMN per il KIE Server
│   ├── admin-ui\                          ← build Angular Admin UI (statica, :5000)
│   └── client-ui\                         ← build Angular Client UI (statica, :4200)
│
├── data-snapshot\          ← dati di esempio (dump PG + collection MongoDB in JSON
│                             + mongo-import.js per importarle: node mongo-import.js <dir>)
│
└── sql\                    ← script di inizializzazione database
    ├── 00_create_db_user.sql
    ├── log-manager.sql, communicator.sql, sinergia-configurator.sql,
    │   sinergia-entity.sql, sinergia-user-manager.sql, sinergia-client-schema.sql
    ├── seed-admin-user.sql  ← utente admin / Test1234!
    └── init-sinergiagine.js     ← collection + indici MongoDB
```

### Porte utilizzate

| Porta | Servizio |
|---|---|
| 5432 | PostgreSQL |
| 27017 | MongoDB (Replica Set rs0) |
| 8180 | KIE Server (WildFly) |
| 8081 | KIE Workbench / Business Central |
| 8000 | Keycloak (opzionale) |
| 8080 | log-manager |
| 8082 | sinergia-user-manager |
| 8083 | sinergia-client |
| 8084 | sinergia-entity |
| 8085 | sinergia-engine |
| 8087 | sinergia-configurator |
| 8088 | sinergia-core |
| 8090 | sinergia-api |
| 8099 | communicator |
| 5000 | Admin UI |
| 4200 | Client UI |

### Requisiti RAM (32 GB: ampiamente sufficienti)

~9 JVM microservizi (~500 MB–1 GB ciascuna) + WildFly (~1 GB) + MongoDB + PostgreSQL ≈ **10–12 GB** in esercizio.

---

## 1. Installazione Java (JDK 11 + JDK 24)

Servono **due JDK**: JDK 11 per tutti i servizi tranne sinergia-engine, che richiede JDK 24.

1. Scarica gli installer MSI da [Adoptium](https://adoptium.net/temurin/releases/):
   - **Temurin 11 (LTS)** — JDK, Windows x64, `.msi`
   - **Temurin 24** — JDK, Windows x64, `.msi`
2. Installa in percorsi semplici, ad esempio:
   - `C:\Java\jdk-11`
   - `C:\Java\jdk-24`
3. Aggiorna i path in **`env.local.bat`**:
   ```bat
   set JAVA11_HOME=C:\Java\jdk-11
   set JAVA24_HOME=C:\Java\jdk-24
   ```

> **Nota su Janino:** Janino è una libreria Java (compilatore embedded usato da Logback per i filtri condizionali). È **già inclusa dentro i JAR** — non va installata separatamente.

---

## 2. Installazione PostgreSQL

1. Scarica l'installer da [postgresql.org/download/windows](https://www.postgresql.org/download/windows/) (versione 14 o superiore, installer EDB).
2. Durante l'installazione:
   - imposta la password del superuser `postgres` (ricordala: serve per `db-init.bat --create-db`);
   - porta: **5432** (default);
   - spunta l'installazione dei **Command Line Tools** (per avere `psql`).
3. Aggiungi `psql` al PATH di sistema:
   `C:\Program Files\PostgreSQL\16\bin`
4. PostgreSQL si installa come **servizio Windows** e parte automaticamente all'avvio.

Verifica:
```bat
psql -U postgres -c "SELECT version();"
```

---

## 3. Installazione MongoDB (con Replica Set obbligatorio)

sinergia-engine usa transazioni multi-documento: MongoDB **deve** girare come Replica Set (`rs0`), anche a nodo singolo.

1. Scarica **MongoDB Community Server 7.x** (MSI) da [mongodb.com/try/download/community](https://www.mongodb.com/try/download/community).
2. Installa scegliendo **Complete** + "Install MongoDB as a Service".
3. Installa anche **mongosh** (shell) se non incluso.
4. **Abilita il Replica Set**: apri `C:\Program Files\MongoDB\Server\7.0\bin\mongod.cfg` come amministratore e aggiungi:
   ```yaml
   replication:
     replSetName: "rs0"
   ```
5. Riavvia il servizio:
   ```bat
   net stop MongoDB
   net start MongoDB
   ```
6. Inizializza il Replica Set (**una sola volta**):
   ```bat
   mongosh --eval "rs.initiate({_id:'rs0',members:[{_id:0,host:'localhost:27017'}]})"
   ```
7. Verifica (deve stampare `1` = PRIMARY):
   ```bat
   mongosh --eval "rs.status().myState"
   ```

---

## 4. Installazione Node.js

Serve per il seed MongoDB (`db-init.bat`) e per servire l'Admin UI.

1. Scarica **Node.js 18+ LTS** da [nodejs.org](https://nodejs.org/) (installer MSI).
2. Installa con le opzioni di default (npm incluso, PATH aggiornato automaticamente).

Verifica: `node --version` e `npm --version`.

---

## 5. Installazione WildFly + KIE Server

1. Scarica **WildFly 26.1.3.Final** (zip):
   [github.com/wildfly/wildfly/releases/download/26.1.3.Final/wildfly-26.1.3.Final.zip](https://github.com/wildfly/wildfly/releases/download/26.1.3.Final/wildfly-26.1.3.Final.zip)
2. Scompatta in `C:\sinergia\wildfly\` → otterrai `C:\sinergia\wildfly\wildfly-26.1.3.Final\`
3. Scarica il **KIE Server WAR** (versione ee8):
   [repo1.maven.org/maven2/org/kie/server/kie-server/7.74.1.Final/kie-server-7.74.1.Final-ee8.war](https://repo1.maven.org/maven2/org/kie/server/kie-server/7.74.1.Final/kie-server-7.74.1.Final-ee8.war)
4. Copialo **rinominandolo** in:
   `C:\sinergia\wildfly\wildfly-26.1.3.Final\standalone\deployments\kie-server.war`
5. Crea l'utente applicativo KIE (prompt dei comandi, con `JAVA_HOME` che punta al JDK 11):
   ```bat
   set JAVA_HOME=C:\Java\jdk-11
   cd C:\sinergia\wildfly\wildfly-26.1.3.Final\bin
   add-user.bat -a -u admin -p admin1! -g kie-server,admin,rest-all
   ```
6. (Consigliato) Limita l'heap: apri `bin\standalone.conf.bat` e aggiungi in fondo:
   ```bat
   set "JAVA_OPTS=-Xms256m -Xmx1g -XX:MaxMetaspaceSize=512m"
   ```

**Avvio:** usa `start-kie.bat` (già configurato con `standalone-full.xml`, porta 8180 e credenziali).

> **Importante:** il profilo deve essere `standalone-full.xml` (non `standalone.xml`): serve il message broker per il task-lifecycle di jBPM. Lo script `start-kie.bat` lo fa già.

### Deploy del container dei processi (dopo il primo avvio del KIE)

Il file `builds\sinergia-workflows-1.0.0.jar` è il KJAR dei processi BPMN. Va installato nel repository Maven locale del KIE Server e deployato:

```bat
REM 1. Copia il KJAR nel repo Maven locale di Windows (%USERPROFILE%\.m2)
mkdir "%USERPROFILE%\.m2\repository\it\csa\sinergia\sinergia-workflows\1.0.0" 2>nul
copy builds\sinergia-workflows-1.0.0.jar "%USERPROFILE%\.m2\repository\it\csa\sinergia\sinergia-workflows\1.0.0\"

REM 2. Deploya il container via REST (a KIE avviato)
curl -u admin:admin1! -X PUT http://localhost:8180/kie-server/services/rest/server/containers/sinergia-workflows_1.0.0 ^
  -H "Content-Type: application/json" ^
  -d "{\"container-id\":\"sinergia-workflows_1.0.0\",\"release-id\":{\"group-id\":\"it.csa.sinergia\",\"artifact-id\":\"sinergia-workflows\",\"version\":\"1.0.0\"}}"
```

---

## 6. Installazione KIE Workbench (Business Central)

Il Workbench è il designer grafico BPMN — **opzionale** (serve solo per modificare i processi; il KJAR è già compilato).

### Opzione A — Docker Desktop (consigliata)

1. Installa [Docker Desktop per Windows](https://www.docker.com/products/docker-desktop/).
2. Avvia il Workbench:
   ```bat
   docker run -d --name kie-workbench -p 8081:8080 ^
     -e KIE_ADMIN_USER=admin -e KIE_ADMIN_PWD=admin ^
     quay.io/kiegroup/business-central-workbench-showcase:7.74.1.Final
   ```
3. Accesso: [http://localhost:8081/business-central](http://localhost:8081/business-central) — `admin` / `admin`

### Opzione B — WAR su un secondo WildFly

Scarica `business-central-7.74.1.Final-wildfly23.war` da [download.jboss.org/drools](https://download.jboss.org/drools/release/7.74.1.Final/) e deployalo su una **seconda** istanza WildFly con offset porta (`-Djboss.socket.binding.port-offset=1` → porta 8081). L'opzione Docker è molto più semplice.

---

## 7. Installazione Keycloak (OPZIONALE)

Con `AUTH_MODE=local` (default di questo pacchetto) **Keycloak non è necessario**: il login avviene con JWT locali emessi da sinergia-engine. Installa Keycloak solo se vuoi usare `AUTH_MODE=keycloak`.

1. Scarica **Keycloak 24.0.4** (zip): [github.com/keycloak/keycloak/releases/download/24.0.4/keycloak-24.0.4.zip](https://github.com/keycloak/keycloak/releases/download/24.0.4/keycloak-24.0.4.zip)
2. Scompatta in `C:\sinergia\keycloak\` → `C:\sinergia\keycloak\keycloak-24.0.4\`
3. Avvia con `start-keycloak.bat` (porta 8000, admin/admin).

---

## 8. Configurazione

Apri **`env.local.bat`** e verifica/adatta:

| Variabile | Default | Da cambiare se... |
|---|---|---|
| `JAVA11_HOME` | `C:\Java\jdk-11` | JDK installato altrove |
| `JAVA24_HOME` | `C:\Java\jdk-24` | JDK installato altrove |
| `PGPASSWORD` | `sinergia` | hai scelto un'altra password per l'utente sinergia |
| `KIE_SERVER_PASSWORD` | `admin1!` | hai scelto un'altra password in add-user.bat |

In `start-kie.bat` e `start-keycloak.bat` verifica anche `WILDFLY_HOME` e `KC_HOME`.

---

## 9. Inizializzazione database (prima volta)

Con PostgreSQL e MongoDB **già avviati**:

```bat
cd local-windows

REM Prima installazione assoluta (crea anche utente sinergia + database heliumdb;
REM chiede la password del superuser postgres):
db-init.bat --create-db

REM Se utente/database esistono gia':
db-init.bat
```

Lo script crea: 6 schemi PostgreSQL, l'utente **admin / Test1234!**, le collection MongoDB `SinergiaEngine` con indici e la configurazione KIE per il tenant `master`.

> Non rieseguire lo script su un database già popolato.

---

## 10. Avvio della piattaforma

Ordine di avvio consigliato:

```bat
cd local-windows

REM 1. KIE Server (attendere 1-2 minuti che sia pronto)
start-kie.bat

REM 2. Tutti i microservizi + Admin UI (finestre separate, ordine automatico)
start-all.bat

REM 3. Verifica (dopo ~2 minuti)
check-status.bat
```

Ogni servizio parte in una **finestra separata** con i log visibili. Per fermare tutto: `stop-all.bat` (oppure chiudi le singole finestre).

### Accesso

- **Admin UI**: [http://localhost:5000](http://localhost:5000)
- **Client UI**: [http://localhost:4200](http://localhost:4200) — login `admin` / `Test1234!`
- **Login**: `admin` / `Test1234!`

---

## 11. Risoluzione dei problemi

| Problema | Soluzione |
|---|---|
| `'psql' non riconosciuto` | Aggiungi `C:\Program Files\PostgreSQL\16\bin` al PATH |
| MongoDB: `not primary` | Replica Set non inizializzato — vedi sezione 3, punto 6 |
| KIE risponde 401/403 | Credenziali diverse da `add-user.bat` — rilancia il comando della sezione 5 punto 5 |
| sinergia-engine non parte | Verifica che `JAVA24_HOME` punti a un JDK **24** (`"%JAVA24_HOME%\bin\java" -version`) |
| Porta occupata | `netstat -ano | findstr :8085` poi `taskkill /PID <pid> /F` |
| Admin/Client UI: errore CORS | `CORS_URL` in `env.local.bat` deve contenere gli URL usati nel browser, separati da virgola (`http://localhost:5000,http://localhost:4200`) |
| Workflow: `NO_KIE_CONFIG_FOR_TENANT` | Riesegui il punto 9 di `db-init.bat` (seed KIE) |
| Workflow: `FAILED_RETRIVE_ACTIVE_PROCESSES` | Container non deployato — vedi sezione 5, "Deploy del container" |
| Firewall Windows chiede conferma | Consenti l'accesso alle reti private per java.exe e node.exe |

### Note

- Gli utenti creati dall'Admin UI vengono salvati in MongoDB ma **non** in PostgreSQL: per farli accedere al login locale va inserita la riga corrispondente in `sinergia_user_manager.ana_utn_tab` (limite noto della piattaforma).
- I JAR sono già compilati: per aggiornarli dopo modifiche al codice, ricompila sull'ambiente di sviluppo (`sinergia-infra/local/build-all.sh`) e sostituisci i file in `builds\`.

---

## Ripristino dei dati (restore da snapshot)

Il pacchetto include uno snapshot dei DB in `data-snapshot/` (PostgreSQL dump + 25 collection MongoDB).  
Per ripristinarlo usa:

```bat
restore-db.bat              ← ripristina entrambi
restore-db.bat --pg-only    ← solo PostgreSQL
restore-db.bat --mongo-only ← solo MongoDB
```

**Prerequisiti**: PostgreSQL e MongoDB in esecuzione, Node.js nel PATH.  
**Attenzione**: i dati attuali vengono sovrascritti senza possibilità di annullare.

Lo script installa automaticamente il modulo Node.js `mongodb` in `%TEMP%\mongonode` la prima volta.  
Al termine: `start-kie.bat` → `start-all.bat` → login `admin / Test1234!`.

