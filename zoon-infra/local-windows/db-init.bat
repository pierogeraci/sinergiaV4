@echo off
REM =============================================================================
REM db-init.bat - Inizializza PostgreSQL e MongoDB per Zoon (prima volta)
REM
REM Prerequisiti:
REM   - PostgreSQL avviato e psql nel PATH
REM   - MongoDB avviato con Replica Set rs0 (vedi README, sezione MongoDB)
REM   - Node.js nel PATH (per il seed MongoDB)
REM
REM Uso:  db-init.bat            (schemi + seed, DB gia' esistente)
REM       db-init.bat --create-db (crea anche utente zoon e database heliumdb,
REM                                richiede la password del superuser postgres)
REM =============================================================================
setlocal enabledelayedexpansion
call "%~dp0env.local.bat"
set SQL=%ZOON_HOME%sql
REM Salva la password dell'utente zoon (usata nei passi 1-7)
set PGPASSWORD_ZOON=%PGPASSWORD%

echo === ZOON DB Init (Windows) ===

REM --- 0. Creazione utente/database (opzionale) ---
if "%1"=="--create-db" goto :create_db
goto :schemas

:create_db
echo [0] Creazione utente 'zoon' e database 'heliumdb'...
echo.
echo     Inserisci la password del superuser PostgreSQL ^(utente "postgres"^).
echo     E' la password scelta durante l'installazione di PostgreSQL.
echo.
set /p PGPASSWORD="    Password postgres: "
psql -h %PGHOST% -p %PGPORT% -U postgres -d postgres -f "%SQL%\00_create_db_user.sql"
if errorlevel 1 goto :err
REM Ripristina la password dell'utente zoon per i passi successivi
set PGPASSWORD=%PGPASSWORD_ZOON%

:schemas

REM --- 1..6 Schemi PostgreSQL ---
echo [1] Schema log_manager...
psql -h %PGHOST% -p %PGPORT% -U %PGUSER% -d %PGDATABASE% -v ON_ERROR_STOP=1 -f "%SQL%\log-manager.sql"
if errorlevel 1 goto :err

echo [2] Schema communicator...
psql -h %PGHOST% -p %PGPORT% -U %PGUSER% -d %PGDATABASE% -v ON_ERROR_STOP=1 -f "%SQL%\communicator.sql"
if errorlevel 1 goto :err

echo [3] Schema zoon_configurator...
psql -h %PGHOST% -p %PGPORT% -U %PGUSER% -d %PGDATABASE% -v ON_ERROR_STOP=1 -f "%SQL%\zoon-configurator.sql"
if errorlevel 1 goto :err

echo [4] Schema zoon_entity...
psql -h %PGHOST% -p %PGPORT% -U %PGUSER% -d %PGDATABASE% -v ON_ERROR_STOP=1 -f "%SQL%\zoon-entity.sql"
if errorlevel 1 goto :err

echo [5] Schema zoon_user_manager...
psql -h %PGHOST% -p %PGPORT% -U %PGUSER% -d %PGDATABASE% -v ON_ERROR_STOP=1 -f "%SQL%\zoon-user-manager.sql"
if errorlevel 1 goto :err

echo [6] Schema zoon_client...
psql -h %PGHOST% -p %PGPORT% -U %PGUSER% -d %PGDATABASE% -v ON_ERROR_STOP=1 -f "%SQL%\zoon-client-schema.sql"
if errorlevel 1 goto :err

echo [7] Seed utente admin (admin / Test1234!)...
psql -h %PGHOST% -p %PGPORT% -U %PGUSER% -d %PGDATABASE% -v ON_ERROR_STOP=1 -f "%SQL%\seed-admin-user.sql"
if errorlevel 1 goto :err

REM --- 8. MongoDB: collection + indici ZoonEngine ---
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

REM --- 9. Seed KieServerConfig + BusinessCentralServerConfig ---
echo [9] Seed configurazione KIE per tenant master...
pushd "%TEMP%\mongonode"
node -e "const{MongoClient}=require('mongodb');(async()=>{const c=new MongoClient('mongodb://localhost:27017/?directConnection=true');await c.connect();const db=c.db('ZoonEngine');await db.collection('KieServerConfig').updateOne({tenantId:'master'},{$set:{tenantId:'master',type:'KIE_SERVER',url:'http://localhost:8180/kie-server/services/rest/server',username:process.env.KIE_SERVER_USER,password:process.env.KIE_SERVER_PASSWORD}},{upsert:true});await db.collection('BusinessCentralServerConfig').updateOne({tenantId:'master'},{$set:{tenantId:'master',type:'BUSINESS_CENTRAL',url:process.env.BUSINESS_CENTRAL_URL,username:process.env.KIE_SERVER_USER,password:process.env.KIE_SERVER_PASSWORD}},{upsert:true});console.log('[OK] Seed KIE completato');await c.close();})().catch(e=>{console.error(e.message);process.exit(1)});"
popd

echo.
echo === DB Init completato ===
echo Prossimo passo: start-all.bat
goto :eof

:err
echo.
echo *** ERRORE durante l'inizializzazione - vedi messaggio sopra ***
exit /b 1
