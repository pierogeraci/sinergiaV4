@echo off
REM =============================================================================
REM env.local.bat - Variabili d'ambiente per esecuzione locale di Sinergia su Windows
REM Richiamato automaticamente dagli altri script (call env.local.bat)
REM Adatta i path alla tua installazione.
REM =============================================================================

REM --- Directory radice del pacchetto (cartella local-windows) ---
set SINERGIA_HOME=%~dp0
set BUILDS=%SINERGIA_HOME%builds

REM --- Java: JDK 11 per tutti i servizi eccetto sinergia-engine (JDK 24) ---
set JAVA11_HOME=C:\Java\jdk-11
set JAVA24_HOME=C:\Java\jdk-24

REM --- PostgreSQL ---
set PGHOST=localhost
set PGPORT=5432
set PGDATABASE=heliumdb
set PGUSER=sinergia
set PGPASSWORD=sinergia
set POSTGRES_URI=jdbc:postgresql://%PGHOST%:%PGPORT%/%PGDATABASE%
set POSTGRES_USER=%PGUSER%
set POSTGRES_PWD=%PGPASSWORD%

REM --- MongoDB (Replica Set rs0 obbligatorio) ---
set SPRING_DATA_MONGODB_URI=mongodb://localhost:27017/master?maxPoolSize=200^&retryWrites=false

REM --- Autenticazione: local = JWT locale senza Keycloak ---
set AUTH_MODE=local

REM --- Chiavi RSA per JWT locale (usate da sinergia-client e sinergia-engine) ---
set LOCAL_JWT_PRIVATE_KEY_PATH=%SINERGIA_HOME%keys\private_pkcs8.pem
set LOCAL_JWT_PUBLIC_KEY_PATH=%SINERGIA_HOME%keys\public.pem
REM Non versionate: generate al primo avvio se mancano
call "%~dp0ensure-local-jwt-keys.bat"

REM --- KIE Server (WildFly) ---
REM Adatta WILDFLY_HOME alla tua installazione locale (cartella che contiene \bin\standalone.bat)
set WILDFLY_HOME=C:\sinergia\wildfly\wildfly-26.1.3.Final
set KIE_SERVER_HOST=http://localhost
set KIE_SERVER_PORT=8180
set KIE_SERVER_USER=admin
set KIE_SERVER_PASSWORD=admin1!
set BUSINESS_CENTRAL_URL=http://localhost:8081

REM --- Keycloak (usato solo se AUTH_MODE=keycloak) ---
set KEYCLOAK_SERVER_URL=http://localhost:8000
set KEYCLOAK_REALM=master
set KEYCLOAK_ISSUER_URI=%KEYCLOAK_SERVER_URL%
set KEYCLOAK_ADMIN_USER=admin
set KEYCLOAK_ADMIN_PASSWORD=admin

REM --- CORS: URL da cui il browser apre Admin UI (:5000) e Client UI (:4200) ---
set CORS_URL=http://localhost:5000,http://localhost:4200

REM --- URL inter-servizio ---
set MICROSERVICE_LOG_SYSMANAGER_URL=http://localhost:8080
set MICROSERVICE_LOG_MANAGER_URL=http://localhost:8080
set MICROSERVICE_USER_MANAGER_URL=http://localhost:8082
set MICROSERVICE_CORE_URL=http://localhost:8088
set MICROSERVICE_CONFIGURATOR_URL=http://localhost:8087
set MICROSERVICE_ENTITY_URL=http://localhost:8084
set MICROSERVICE_COMMUNICATOR_URL=http://localhost:8099

REM --- Directory log ---
set LOG_DIR=%SINERGIA_HOME%logs
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"

echo [env] Variabili Sinergia caricate. JAVA11=%JAVA11_HOME%  JAVA24=%JAVA24_HOME%
