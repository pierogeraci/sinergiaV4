# sinergia-client-doc

Microservizio Spring Boot per il frontend/Client UI di ZOON. Fornisce endpoint REST per autenticazione, gestione utenti, note, item e configurazioni, con tracciamento richieste (Sleuth) e documentazione OpenAPI/Swagger.

Versione applicazione: 1.9.1

## Requisiti
- Java 11 (JDK 11)
- Maven 3.6+
- (Opzionale) Docker 20+

## Configurazione
Le principali proprietà sono in `src/main/resources/application.yml`.
- Porta di default: `8086`
- Context path: `/sinergia-client-doc`
- Profilo attivo di default: `dev`
- Log file: `logs/sinergia-client-doc.log`
- Variabili d'ambiente supportate:
  - `MICROSERVICE_LOG_SYSMANAGER_URL` (default: `http://localhost:8086/log-manager/logs/system/`)
  - `MICROSERVICE_CORE_URL` (default: `http://localhost:8088/zoon-core/`)
  - `SPRING_PROFILES_ACTIVE` per selezionare il profilo (`dev`/`prod`)

## Build
Eseguire dalla root del progetto:
```
mvn clean package
```
L'artefatto generato sarà in `target/sinergia-client-doc-1.9.1.jar`.

## Esecuzione
- Via Maven (comodo in sviluppo):
```
mvn spring-boot:run
```
- Via JAR:
```
java -jar target/sinergia-client-doc-1.9.1.jar
```
- Con variabili d'ambiente personalizzate:
```
MICROSERVICE_CORE_URL=http://localhost:8088/zoon-core/ \
MICROSERVICE_LOG_SYSMANAGER_URL=http://localhost:8086/log-manager/logs/system/ \
SPRING_PROFILES_ACTIVE=dev \
java -jar target/sinergia-client-doc-1.9.1.jar
```

L'applicazione sarà raggiungibile su:
- Base URL: http://localhost:8086/sinergia-client-doc
- Swagger UI: 
  - http://localhost:8086/sinergia-client-doc/swagger-ui.html
  - oppure http://localhost:8086/sinergia-client-doc/swagger-ui/index.html

Nota: in profilo `prod` la Swagger UI è disabilitata (vedi `application.yml`).

## Docker
Build dell'immagine (usa il Dockerfile incluso):
```
docker build -t sinergia-client-doc:1.9.1 .
```
Esecuzione del container:
```
docker run --rm -p 8086:8086 \
  -e SPRING_PROFILES_ACTIVE=dev \
  -e MICROSERVICE_CORE_URL=http://host.docker.internal:8088/zoon-core/ \
  -e MICROSERVICE_LOG_SYSMANAGER_URL=http://host.docker.internal:8086/log-manager/logs/system/ \
  -v %cd%\logs:/app/logs \
  sinergia-client-doc:1.9.1
```
Su Linux/macOS sostituire il bind dei log con `-v $(pwd)/logs:/app/logs`.

## Struttura del progetto (alto livello)
- `it.csa.sinergia.client_doc.controllers` — Controller REST (Auth, Utenti, Config, Note, Item, App)
- `it.csa.sinergia.client_doc.services` — Logica applicativa e integrazione con ZOON Core
- `it.csa.sinergia.client_doc.filter` / `interceptor` — Filtri e intercettori (header, tracing)
- `it.csa.sinergia.client_doc.config` — Configurazioni Spring e Swagger
- `src/main/resources/application.yml` — Configurazione ambienti

## Comandi utili
- Avvio in profilo dev: `mvn spring-boot:run -Dspring-boot.run.profiles=dev`
- Test: `mvn test`
- Report coverage (profilo attivo di default): `mvn verify`

## Troubleshooting
- Porta occupata: modificare `server.port` in `application.yml` o passare `--server.port=XXXX` all'avvio.
- Swagger non raggiungibile: verificare che il profilo non sia `prod` e che l’URL includa il context path `/sinergia-client-doc`.
- Variabili d’ambiente non applicate: confermare `SPRING_PROFILES_ACTIVE` e i valori attesi nel log di avvio.

## Licenza e stato
Progetto interno CSA S.c.p.a. per la piattaforma Sinergia. Stato: attivo.
