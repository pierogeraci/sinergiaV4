# Sinergia — Guida all'installazione locale

Questa guida descrive come installare e avviare la piattaforma Sinergia su un PC di sviluppo (Linux o macOS). Tutti gli script si trovano in questa cartella (`sinergia-infra/local/`).

---

## Indice

1. [Prerequisiti di sistema](#1-prerequisiti-di-sistema)
2. [Struttura dei servizi e porte](#2-struttura-dei-servizi-e-porte)
3. [Installazione di PostgreSQL](#3-installazione-di-postgresql)
4. [Installazione di MongoDB](#4-installazione-di-mongodb)
5. [Installazione di WildFly + KIE Server](#5-installazione-di-wildfly--kie-server)
6. [Installazione di KIE Workbench (Business Central)](#6-installazione-di-kie-workbench-business-central)
7. [Configurazione delle variabili d'ambiente](#7-configurazione-delle-variabili-dambiente)
8. [Inizializzazione dei database](#8-inizializzazione-dei-database)
9. [Build di tutti i servizi](#9-build-di-tutti-i-servizi)
10. [Avvio della piattaforma](#10-avvio-della-piattaforma)
11. [Verifica](#11-verifica)
12. [Script disponibili — riepilogo](#12-script-disponibili--riepilogo)
13. [Risoluzione dei problemi](#13-risoluzione-dei-problemi)

---

## 1. Prerequisiti di sistema

| Software | Versione minima | Usato da |
|---|---|---|
| **JDK 11** (Adoptium Temurin consigliato) | 11.0.x | tutti i servizi eccetto sinergia-engine |
| **JDK 24** (Adoptium Temurin) | 24.0.x | sinergia-engine |
| **Apache Maven** | 3.8+ | build |
| **Node.js** | 18+ | Admin UI (Angular), seed MongoDB |
| **npm** | 9+ | Admin UI |
| **PostgreSQL** | 14+ | user-manager, entity, configurator, communicator, log-manager, client |
| **MongoDB** | 7.x | sinergia-engine (richiede Replica Set) |
| **curl** | qualunque | script di verifica e provisioning KIE |

### Download JDK (Adoptium Temurin)

```bash
# Linux x64 — JDK 11
curl -fsSL -o jdk11.tar.gz \
  "https://github.com/adoptium/temurin11-binaries/releases/download/jdk-11.0.23%2B9/OpenJDK11U-jdk_x64_linux_hotspot_11.0.23_9.tar.gz"
sudo mkdir -p /opt/jdk-11 && sudo tar -xzf jdk11.tar.gz --strip-components=1 -C /opt/jdk-11

# Linux x64 — JDK 24
curl -fsSL -o jdk24.tar.gz \
  "https://github.com/adoptium/temurin24-binaries/releases/download/jdk-24.0.1%2B9/OpenJDK24U-jdk_x64_linux_hotspot_24.0.1_9.tar.gz"
sudo mkdir -p /opt/jdk-24 && sudo tar -xzf jdk24.tar.gz --strip-components=1 -C /opt/jdk-24
```

> **macOS con Homebrew:**
> ```bash
> brew install --cask temurin@11 temurin@24
> ```
>
> **macOS / Linux con SDKMAN!:**
> ```bash
> curl -s "https://get.sdkman.io" | bash
> sdk install java 11.0.23-tem
> sdk install java 24.0.1-tem
> ```

---

## 2. Struttura dei servizi e porte

```
Infrastruttura:
  :27017  MongoDB (Replica Set rs0)
  :5432   PostgreSQL (DB: heliumdb, utente: sinergia)
  :8180   KIE Server (WildFly 26.1.3.Final, kie-server-7.74.1.Final-ee8.war)
  :8081   KIE Workbench / Business Central (Docker)
  :8000   Keycloak (opzionale — non necessario in AUTH_MODE=local)

Microservizi Java:
  :8080   log-manager         (JDK 11)  ← tutti i servizi vi scrivono i log
  :8082   sinergia-user-manager   (JDK 11)
  :8083   sinergia-client         (JDK 11)
  :8084   sinergia-entity         (JDK 11)
  :8085   sinergia-engine         (JDK 24)  ← login, workflow, motore processi
  :8087   sinergia-configurator   (JDK 11)
  :8088   sinergia-core           (JDK 11)
  :8090   sinergia-api            (JDK 11)  ← entry point API pubbliche
  :8099   communicator        (JDK 11)

Interfacce web:
  :5000   Admin UI   (Angular 19, ng serve)
  :4200   Client UI  (Angular 17, ng serve — porta di sviluppo alternativa)
```

### Dipendenze inter-servizio (ordine di avvio)

```
log-manager
  ├── communicator
  ├── sinergia-configurator
  ├── sinergia-entity
  └── sinergia-user-manager
        └── sinergia-client
              └── sinergia-core
                    ├── sinergia-api
                    └── sinergia-engine
```

---

## 3. Installazione di PostgreSQL

### Linux (Ubuntu/Debian)

```bash
sudo apt update && sudo apt install -y postgresql postgresql-client
sudo systemctl start postgresql
sudo systemctl enable postgresql
```

### macOS (Homebrew)

```bash
brew install postgresql@14
brew services start postgresql@14
```

### Configurazione utente e database

```bash
# Accedi come superuser PostgreSQL
sudo -u postgres psql

# Oppure su macOS:
psql postgres
```

Nel prompt `psql` esegui (o usa lo script automatico al passo 8):

```sql
CREATE ROLE sinergia WITH LOGIN PASSWORD 'sinergia' NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE DATABASE heliumdb OWNER sinergia ENCODING 'UTF8';
GRANT ALL PRIVILEGES ON DATABASE heliumdb TO sinergia;
\q
```

> **Nota password:** `sinergia/sinergia` sono le credenziali di default per lo sviluppo locale.
> Cambiale in produzione e aggiorna `env.local.sh`.

---

## 4. Installazione di MongoDB

MongoDB deve girare in modalità **Replica Set** (rs0) perché sinergia-engine usa le transazioni multi-documento.

### Linux (Ubuntu/Debian)

```bash
# Importa la chiave GPG di MongoDB
curl -fsSL https://www.mongodb.org/static/pgp/server-7.0.asc \
  | sudo gpg --dearmor -o /usr/share/keyrings/mongodb-server-7.0.gpg

echo "deb [ arch=amd64,arm64 signed-by=/usr/share/keyrings/mongodb-server-7.0.gpg ] \
  https://repo.mongodb.org/apt/ubuntu jammy/mongodb-org/7.0 multiverse" \
  | sudo tee /etc/apt/sources.list.d/mongodb-org-7.0.list

sudo apt update && sudo apt install -y mongodb-org
```

### macOS (Homebrew)

```bash
brew tap mongodb/brew
brew install mongodb-community@7.0
```

### Abilitazione Replica Set (obbligatoria)

#### Opzione A — systemd (Linux)

Modifica `/etc/mongod.conf` e aggiungi/modifica:

```yaml
replication:
  replSetName: "rs0"
```

Poi:
```bash
sudo systemctl restart mongod
```

#### Opzione B — avvio manuale (qualunque OS)

```bash
mkdir -p /var/data/mongodb
mongod --replSet rs0 --dbpath /var/data/mongodb --bind_ip_all --port 27017 \
  --logpath /var/log/mongod.log --fork
```

#### Inizializzazione del Replica Set (una tantum)

```bash
mongosh --eval '
rs.initiate({
  _id: "rs0",
  members: [{ _id: 0, host: "localhost:27017" }]
});
'
```

Verifica:

```bash
mongosh --eval 'rs.status().myState'   # deve restituire 1 (PRIMARY)
```

### Alternativa: MongoDB via Docker

```bash
docker run -d --name mongodb \
  -p 27017:27017 \
  mongodb/mongodb-community-server:7.0 \
  --replSet rs0

# Inizializza RS
sleep 3
docker exec mongodb mongosh --eval \
  'rs.initiate({_id:"rs0",members:[{_id:0,host:"localhost:27017"}]})'
```

---

## 5. Installazione di WildFly + KIE Server

Il modulo Workflow di Sinergia si appoggia a un KIE Server deployato su WildFly. Lo script `install-wildfly.sh` automatizza l'installazione.

```bash
# Default install dir: /opt/sinergia-services
bash sinergia-infra/local/install-wildfly.sh

# Install dir personalizzata
bash sinergia-infra/local/install-wildfly.sh --dir /opt/mio-dir
```

Lo script:
1. Scarica WildFly 26.1.3.Final da GitHub (~200 MB)
2. Scarica `kie-server-7.74.1.Final-ee8.war` da Maven Central (~100 MB) e lo deploya in `standalone/deployments/`
3. Crea l'utente applicativo KIE (default: `admin` / `admin1!`) via `add-user.sh`
4. Ottimizza l'heap JVM per coesistere con gli altri servizi (`-Xmx1g`)

### Avvio manuale di WildFly/KIE

```bash
/opt/sinergia-services/wildfly/wildfly-26.1.3.Final/bin/standalone.sh \
  -c standalone-full.xml \
  -b 127.0.0.1 \
  -Djboss.http.port=8180 \
  -Dorg.kie.server.id=kie-server \
  -Dorg.kie.server.user=admin \
  -Dorg.kie.server.pwd='admin1!' \
  -Dorg.kie.server.location=http://localhost:8180/kie-server/services/rest/server \
  -Dorg.kie.server.bypass.auth.user=true
```

> **Importante:** usare sempre `standalone-full.xml` (non `standalone.xml`). Il profilo `full` include
> il message broker JBoss necessario per il task-lifecycle di jBPM.

Verifica:

```bash
curl -u admin:'admin1!' http://localhost:8180/kie-server/services/rest/server
# deve restituire 200 con JSON del server info
```

---

## 6. Installazione di KIE Workbench (Business Central)

KIE Workbench (Business Central) è il designer grafico dei processi BPMN. È opzionale per lo sviluppo se i KJAR sono già pre-compilati; è necessario solo per modificare i diagrammi BPMN.

### Via Docker (consigliato)

```bash
docker run -d --name kie-workbench \
  -p 8081:8080 \
  -e KIE_ADMIN_USER=admin \
  -e KIE_ADMIN_PWD=admin \
  quay.io/kiegroup/business-central-workbench-showcase:7.74.1.Final
```

Accesso: [http://localhost:8081/business-central](http://localhost:8081/business-central)
Credenziali: `admin` / `admin`

### Seed della configurazione in Mongo

Il seed viene eseguito automaticamente da `db-init.sh`. Se Business Central è su una porta diversa, aggiorna `BUSINESS_CENTRAL_URL` in `env.local.sh`:

```bash
export BUSINESS_CENTRAL_URL=http://localhost:8081
```

---

## 7. Configurazione delle variabili d'ambiente

Il file `env.local.sh` contiene tutte le variabili d'ambiente. Modificalo una sola volta adattando i path alle tue JDK e alle credenziali desiderate, poi caricalo in ogni terminale:

```bash
# Modifica i path JDK
nano sinergia-infra/local/env.local.sh

# Carica in sessione corrente
source sinergia-infra/local/env.local.sh
```

Variabili da verificare obbligatoriamente:

| Variabile | Valore default | Note |
|---|---|---|
| `JAVA11_HOME` | `/opt/jdk-11` | Adatta al tuo path |
| `JAVA24_HOME` | `/opt/jdk-24` | Adatta al tuo path |
| `PGHOST` | `localhost` | — |
| `PGPASSWORD` | `sinergia` | — |
| `KIE_SERVER_USER` | `admin` | Deve combaciare con add-user.sh |
| `KIE_SERVER_PASSWORD` | `admin1!` | — |
| `CORS_URL` | `http://localhost:5000` | URL dell'Admin UI |

---

## 8. Inizializzazione dei database

**Prima e unica volta**, dopo aver avviato PostgreSQL e MongoDB:

```bash
source sinergia-infra/local/env.local.sh

# Crea utente/DB PostgreSQL (richiede superuser) + inizializza tutti gli schemi + seed MongoDB
bash sinergia-infra/local/db-init.sh --create-db

# Se utente/DB esiste già (es. reinstallazione):
bash sinergia-infra/local/db-init.sh
```

Lo script esegue in sequenza:
1. (con `--create-db`) Crea l'utente `sinergia` e il database `heliumdb`
2. Schema `log_manager` — da `log-manager/log-manager.sql`
3. Schema `communicator`
4. Schema `sinergia_configurator`
5. Schema `sinergia_entity`
6. Schema `sinergia_user_manager` + migrazioni Flyway (V1, V2)
7. Schema `sinergia_client` (tabella user_login)
8. **Seed utente admin** (`admin` / `Test1234!`) — da `seed-admin-user.sql`
9. Collection MongoDB in `SinergiaEngine` con indici
10. Seed `KieServerConfig` + `BusinessCentralServerConfig` per il tenant `master`

> **Attenzione:** non rieseguire lo script se i dati sono già presenti.
> Per un reset completo del database MongoDB usa `--drop-mongo`.

### Seed manuale utente admin (alternativa)

Se vuoi un hash password diverso:

```bash
# Genera hash BCrypt con Python
python3 -c "
import bcrypt
pw = b'LaTuaPassword'
print(bcrypt.hashpw(pw, bcrypt.gensalt(10)).decode())
"

# Aggiorna il campo nel seed-admin-user.sql, poi riesegui:
psql -h localhost -U sinergia -d heliumdb -f sinergia-infra/local/seed-admin-user.sql
```

---

## 9. Build di tutti i servizi

```bash
source sinergia-infra/local/env.local.sh

# Build completa (tutti i servizi + Admin UI + Client UI)
bash sinergia-infra/local/build-all.sh

# Build senza test (più veloce)
bash sinergia-infra/local/build-all.sh --skip-tests

# Build solo un servizio
bash sinergia-infra/local/build-all.sh --service sinergia-engine
bash sinergia-infra/local/build-all.sh --service admin-ui

# Build con test inclusi
bash sinergia-infra/local/build-all.sh --with-tests

# Clean + build
bash sinergia-infra/local/build-all.sh --clean --skip-tests
```

### Ordine di build (rispettato automaticamente dallo script)

```
1. sinergia-utils       — libreria condivisa (mvn install nel repo locale)
2. log-manager
3. communicator
4. sinergia-configurator
5. sinergia-entity
6. sinergia-user-manager
7. sinergia-client
8. sinergia-core
9. sinergia-api
10. sinergia-engine      ← JDK 24
11. sinergia-workflows   ← KJAR per KIE Server
12. sinergia-admin-ui    ← Angular 19 (npm + ng build)
13. sinergia-client-ui   ← Angular 17 (npm + ng build)
```

> **Tempo stimato** (senza test, hardware moderno): ~5-10 minuti per la build completa.

---

## 10. Avvio della piattaforma

### Avvio completo

```bash
source sinergia-infra/local/env.local.sh

bash sinergia-infra/local/start-local.sh
```

Lo script avvia nell'ordine corretto:
- MongoDB (se non già in esecuzione)
- WildFly/KIE Server (se installato)
- `log-manager` → attende readiness
- `communicator`, `sinergia-configurator`, `sinergia-entity`, `sinergia-user-manager`
- `sinergia-client`
- `sinergia-core`
- `sinergia-api`, `sinergia-engine`
- Admin UI (`ng serve` su :5000)

### Avvio parziale

```bash
# Solo un servizio
bash sinergia-infra/local/start-local.sh --service sinergia-engine

# Senza riavviare l'infrastruttura (MongoDB/KIE già attivi)
bash sinergia-infra/local/start-local.sh --no-infra

# Avvia e segui il log di un servizio
bash sinergia-infra/local/start-local.sh --service sinergia-engine --tail sinergia-engine
```

### Log

I log vengono scritti in `/tmp/sinergia-logs/`:

```bash
tail -f /tmp/sinergia-logs/sinergia-engine.log
tail -f /tmp/sinergia-logs/log-manager.log
tail -f /tmp/sinergia-logs/admin-ui.log
tail -f /tmp/sinergia-logs/wildfly.log
```

### Stop

```bash
# Ferma tutti i microservizi
bash sinergia-infra/local/stop-local.sh

# Ferma tutto incluso MongoDB e WildFly
bash sinergia-infra/local/stop-local.sh --all

# Ferma solo un servizio
bash sinergia-infra/local/stop-local.sh --service sinergia-engine
```

---

## 11. Verifica

Dopo l'avvio, verifica che i servizi rispondano:

```bash
# Swagger/OpenAPI di ogni microservizio
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8080/v3/api-docs   # log-manager
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8082/v3/api-docs   # user-manager
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8083/v3/api-docs   # client
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8084/v3/api-docs   # entity
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8085/v3/api-docs   # engine ← più lento
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8087/v3/api-docs   # configurator
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8088/v3/api-docs   # core
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8090/v3/api-docs   # api
curl -s -o /dev/null -w '%{http_code}\n' http://localhost:8099/v3/api-docs   # communicator

# KIE Server
curl -u admin:'admin1!' -s -o /dev/null -w '%{http_code}\n' \
  http://localhost:8180/kie-server/services/rest/server
```

### Login di test (AUTH_MODE=local)

```bash
TOKEN=$(curl -s -X POST http://localhost:8085/public/local-auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Test1234!"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin).get('accessToken',''))")

echo "Token: ${TOKEN:0:50}..."

# Decodifica il claim profile-roles
python3 -c "
import base64, json
parts = '$TOKEN'.split('.')
if len(parts) >= 2:
  p = parts[1] + '=' * (-len(parts[1]) % 4)
  print(json.dumps(json.loads(base64.urlsafe_b64decode(p)), indent=2))
"
```

### Primo accesso Admin UI

1. Aprire [http://localhost:5000](http://localhost:5000)
2. Login: `admin` / `Test1234!`
3. L'Admin UI usa AUTH_MODE=local — non è necessario Keycloak

---

## 12. Script disponibili — riepilogo

### Setup e infrastruttura

| Script | Descrizione |
|---|---|
| `env.local.sh` | Variabili d'ambiente — caricare con `source` prima di tutto |
| `install-wildfly.sh` | Installa WildFly 26.1.3 + kie-server WAR + utente KIE |
| `db-init.sh` | Inizializza schemi PostgreSQL e collection MongoDB (prima volta) |
| `seed-admin-user.sql` | SQL di seed dell'utente admin in PostgreSQL |
| `start-local.sh` | Avvia tutti i servizi in background |
| `stop-local.sh` | Ferma tutti i servizi |

### Build — script collettivo

| Script | Descrizione |
|---|---|
| `build-all.sh` | Build di tutti i moduli in sequenza (supporta `--service`, `--clean`, `--skip-tests`, `--parallel`) |

### Build — script individuali per servizio

Ogni script carica automaticamente `env.local.sh`, entra nella directory del modulo ed esegue `mvn clean package -DskipTests`.

| Script | JAR prodotto | JDK |
|---|---|---|
| `build-sinergia-utils.sh` | `~/.m2/.../sinergia-utils-1.0.0.jar` (install) | 11 |
| `build-log-manager.sh` | `log-manager/target/log-manager-1.6.0.jar` | 11 |
| `build-communicator.sh` | `communicator/target/communicator-1.7.0.jar` | 11 |
| `build-sinergia-configurator.sh` | `sinergia-configurator/target/sinergia-configurator-1.9.0.jar` | 11 |
| `build-sinergia-entity.sh` | `sinergia-entity/target/sinergia-entity-1.8.1.jar` | 11 |
| `build-sinergia-user-manager.sh` | `sinergia-user-manager/target/sinergia-user-manager-1.10.0-SNAPSHOT.jar` | 11 |
| `build-sinergia-client.sh` | `sinergia-client/target/sinergia-client-1.9.1.jar` | 11 |
| `build-sinergia-core.sh` | `sinergia-core/target/sinergia-core-1.9.1.jar` | 11 |
| `build-sinergia-api.sh` | `sinergia-api/target/sinergia-api-1.9.0.jar` | 11 |
| `build-sinergia-engine.sh` | `sinergia-engine/target/sinergia-engine-*.jar` | **24** |
| `build-sinergia-kjar.sh` | `~/.m2/.../sinergia-workflows-1.0.0.jar` (install) | 11 |
| `build-admin-ui.sh` | `sinergia-admin-ui/dist/` | Node.js |
| `build-client-ui.sh` | `sinergia-client-ui/dist/` | Node.js |

Uso tipico — ricompilare solo un servizio dopo una modifica:

```bash
source sinergia-infra/local/env.local.sh
bash sinergia-infra/local/build-sinergia-engine.sh
```

### Script esistenti in `sinergia-infra/scripts/`

| Script | Descrizione |
|---|---|
| `bootstrap.sh` | Bootstrap Replit (JDK24, Keycloak, WildFly, uitls) |
| `kie-provision.sh` | Deploya il KJAR e fa il seed di KieServerConfig |
| `start-all.sh` | Avvia tutti i microservizi (ambiente Replit) |
| `stop-all.sh` | Ferma tutti i microservizi (ambiente Replit) |
| `status.sh` | Verifica stato di tutti i servizi |

### Script esistenti in `sinergia-infra/backup/`

| Script | Descrizione |
|---|---|
| `backup-postgres.sh` | Dump PostgreSQL |
| `restore-postgres.sh` | Restore PostgreSQL |
| `backup-mongo.sh` | Dump MongoDB |
| `restore-mongo.sh` | Restore MongoDB |

---

## 13. Risoluzione dei problemi

### MongoDB: "not primary and secondaryOk=false"

Il Replica Set non è inizializzato. Esegui:

```bash
mongosh --eval 'rs.initiate({_id:"rs0",members:[{_id:0,host:"localhost:27017"}]})'
```

### KIE Server: risponde 401 o 403

Le credenziali non corrispondono a quelle configurate con `add-user.sh`. Riesegui:

```bash
/opt/sinergia-services/wildfly/wildfly-26.1.3.Final/bin/add-user.sh \
  -a -u admin -p 'admin1!' -g kie-server,admin,rest-all
```

E riavvia WildFly.

### Errore `required a single bean, but 2 were found` su sinergia-engine

Aggiornare al commit più recente: il bean `UserManagementInterface` richiede
`@Qualifier("userServiceTXFacade")` per disambiguare i due bean esposti da `BeanConfig`.

### Login locale: "Utente non trovato" o token con profile-roles vuoto

L'utente esiste in MongoDB ma non in PostgreSQL (`zoo_user_manager.ana_utn_tab`).
Eseguire `seed-admin-user.sql` o inserire l'utente manualmente. Gli utenti creati
dall'Admin UI vivono solo in MongoDB e non vengono propagati automaticamente in Postgres
(questo è un limite noto — vedi task #22).

### Admin UI: errore CORS

Verifica che `CORS_URL` in `env.local.sh` corrisponda all'URL esatto da cui apri il browser
(es. `http://localhost:5000`). Riavvia il microservizio interessato dopo la modifica.

### Porta già in uso

```bash
# Trova il processo che usa la porta
lsof -i :8085 -sTCP:LISTEN

# Oppure
ss -tlnp | grep 8085
```

### Build Maven fallisce con "package not found"

Assicurati di aver eseguito `build-all.sh` (o almeno la build di `sinergia-utils`)
**prima** degli altri moduli. La libreria interna `sinergia-utils` deve essere installata
nel repository Maven locale (`~/.m2`) prima di poter essere usata come dipendenza.

```bash
bash sinergia-infra/local/build-all.sh --service sinergia-utils
```
