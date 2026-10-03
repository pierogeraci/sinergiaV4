@echo off
echo Legacy mixed bootstrap disabled. See docs\installazione-postgresql-sinergia.md.
echo Use psql -X with zoon-infra\db\postgres\install.sql on a new empty database.
exit /b 2
REM =============================================================================
REM db-init.bat - Inizializza PostgreSQL e MongoDB per Zoon (prima volta)
REM
REM IMPORTANTE: i microservizi Zoon usano Liquibase per creare il proprio schema.
REM NON eseguire i dump SQL manualmente: causerebbe conflitti con Liquibase.
REM Basta creare l'utente/database vuoto con --create-db e avviare i servizi.
REM
REM Uso:
REM   db-init.bat --create-db   Prima installazione: crea utente/DB + MongoDB.
REM                             Poi avvia i servizi con start-all.bat:
REM                             Liquibase creera' gli schemi automaticamente.
REM
REM   db-init.bat --seed-admin  Crea l'utente admin (admin / Test1234!).
REM                             Da eseguire DOPO che zoon-user-manager e' avviato
REM                             e ha creato il proprio schema via Liquibase.
REM
REM   db-init.bat --mongo-only  Solo MongoDB (utente/DB PG gia' presenti).
REM
REM Sequenza completa:
REM   1. db-init.bat --create-db
REM   2. start-kie.bat
REM   3. start-all.bat          (attendere ~2 minuti)
REM   4. db-init.bat --seed-admin
REM =============================================================================
setlocal enabledelayedexpansion
call "%~dp0env.local.bat"
set SQL=%ZOON_HOME%sql
set PGPASSWORD_ZOON=%PGPASSWORD%

echo === ZOON DB Init (Windows) ===

REM --- Controllo prerequisiti ---
where psql >nul 2>&1 || (
  echo [ERR] psql non trovato nel PATH.
  echo       Es: C:\Program Files\PostgreSQL\16\bin
  exit /b 1
)

REM --- Routing ---
if "%1"=="--create-db"  goto :create_db
if "%1"=="--seed-admin" goto :seed_admin
if "%1"=="--mongo-only" goto :check_node

echo Uso:
echo   db-init.bat --create-db    Prima installazione ^(utente/DB + MongoDB^)
echo   db-init.bat --seed-admin   Seed utente admin ^(dopo avvio user-manager^)
echo   db-init.bat --mongo-only   Solo MongoDB
exit /b 0

REM =============================================================================
:create_db
REM =============================================================================
echo.
echo [0] Creazione utente 'zoon' e database 'heliumdb'...
echo.
echo     Inserisci la password del superuser PostgreSQL ^(utente "postgres"^).
echo     E' la password scelta durante l'installazione di PostgreSQL.
echo.
set /p PGPASSWORD="    Password postgres: "
psql -h %PGHOST% -p %PGPORT% -U postgres -d postgres -f "%SQL%\00_create_db_user.sql"
if errorlevel 1 goto :err
set PGPASSWORD=%PGPASSWORD_ZOON%

echo.
echo [OK] Database 'heliumdb' pronto con utente 'zoon'.
echo.
echo NOTA: gli schemi verranno creati automaticamente da Liquibase
echo       al primo avvio di ciascun microservizio.
echo.
goto :check_node

REM =============================================================================
:check_node
REM =============================================================================
where node >nul 2>&1
if errorlevel 1 (
  echo.
  echo [ATTENZIONE] Node.js non trovato nel PATH.
  echo   I passi MongoDB verranno saltati.
  echo   Installa Node.js LTS da https://nodejs.org/ e poi riesegui:
  echo       db-init.bat --mongo-only
  echo.
  goto :done
)

REM =============================================================================
:mongo
REM =============================================================================
echo [8] Inizializzazione MongoDB ZoonEngine...
if not exist "%TEMP%\mongonode\node_modules\mongodb" (
  mkdir "%TEMP%\mongonode" 2>nul
  pushd "%TEMP%\mongonode"
  echo {"name":"db-init","version":"1.0.0"} > package.json
  call npm install mongodb --silent
  popd
)
copy /Y "%SQL%\init-zoongine.js" "%TEMP%\mongonode\" >nul
pushd "%TEMP%\mongonode"
set MONGODB_URI=mongodb://localhost:27017/?directConnection=true^&serverSelectionTimeoutMS=5000
node init-zoongine.js
if errorlevel 1 (popd & goto :err)
popd

echo [9] Seed configurazione KIE per tenant master...
pushd "%TEMP%\mongonode"
node -e "const{MongoClient}=require('mongodb');(async()=>{const c=new MongoClient('mongodb://localhost:27017/?directConnection=true');await c.connect();const db=c.db('ZoonEngine');await db.collection('KieServerConfig').updateOne({tenantId:'master'},{$set:{tenantId:'master',type:'KIE_SERVER',url:'http://localhost:8180/kie-server/services/rest/server',username:process.env.KIE_SERVER_USER,password:process.env.KIE_SERVER_PASSWORD}},{upsert:true});await db.collection('BusinessCentralServerConfig').updateOne({tenantId:'master'},{$set:{tenantId:'master',type:'BUSINESS_CENTRAL',url:process.env.BUSINESS_CENTRAL_URL,username:process.env.KIE_SERVER_USER,password:process.env.KIE_SERVER_PASSWORD}},{upsert:true});console.log('[OK] Seed KIE completato');await c.close();})().catch(e=>{console.error(e.message);process.exit(1)});"
popd
goto :done

REM =============================================================================
:seed_admin
REM =============================================================================
echo [7] Seed utente admin (admin / Test1234^^!)...
echo.
echo     Verifica che zoon-user-manager sia avviato e raggiungibile su :8082
echo     prima di procedere. Premi CTRL+C per annullare, INVIO per continuare.
pause >nul
set PGPASSWORD=%PGPASSWORD_ZOON%
psql -h %PGHOST% -p %PGPORT% -U %PGUSER% -d %PGDATABASE% -v ON_ERROR_STOP=1 -f "%SQL%\seed-admin-user.sql"
if errorlevel 1 goto :err
goto :done

REM =============================================================================
:done
echo.
echo === DB Init completato ===
if "%1"=="--create-db" (
  echo.
  echo Prossimi passi:
  echo   1. start-kie.bat           ^(WildFly / KIE Server^)
  echo   2. start-all.bat           ^(tutti i microservizi + Admin UI^)
  echo   3. Attendi ~2 minuti che tutti i servizi siano pronti
  echo   4. db-init.bat --seed-admin
  echo.
  echo   Poi accedi a http://localhost:5000  -  admin / Test1234^^!
)
goto :eof

:err
echo.
echo *** ERRORE durante l'inizializzazione - vedi messaggio sopra ***
exit /b 1
