@echo off
REM =============================================================================
REM restore-db.bat — Ripristina PostgreSQL e MongoDB dallo snapshot incluso
REM
REM Uso:
REM   restore-db.bat              Ripristina entrambi i DB
REM   restore-db.bat --pg-only   Solo PostgreSQL
REM   restore-db.bat --mongo-only  Solo MongoDB
REM
REM Prerequisiti:
REM   - PostgreSQL in esecuzione  (pg_restore nel PATH)
REM   - MongoDB in esecuzione     (mongod / replica set rs0)
REM   - Node.js nel PATH
REM
REM ATTENZIONE: sovrascrive i dati attuali senza possibilita' di annullare.
REM =============================================================================
setlocal enabledelayedexpansion
call "%~dp0env.local.bat"

set SNAPSHOT_DIR=%~dp0data-snapshot
set MONGO_DIR=%SNAPSHOT_DIR%\mongo
set PG_DUMP=%SNAPSHOT_DIR%\pg-heliumdb.dump
set MONGO_IMPORT=%SNAPSHOT_DIR%\mongo-import-win.js
set NODEMOD=%TEMP%\mongonode

REM --- Routing ---
if "%1"=="--pg-only"    goto :pg
if "%1"=="--mongo-only" goto :mongo_check

echo === ZOON DB Restore ===
echo Snapshot: %SNAPSHOT_DIR%
echo.

:pg
REM =============================================================================
echo [1/2] Ripristino PostgreSQL (heliumdb)...
echo.
where pg_restore >nul 2>&1 || (
  echo [ERR] pg_restore non trovato nel PATH.
  echo       Aggiungi es. C:\Program Files\PostgreSQL\16\bin
  goto :err
)
if not exist "%PG_DUMP%" (
  echo [ERR] Dump non trovato: %PG_DUMP%
  goto :err
)

set PGPASSWORD=%PGPASSWORD%
pg_restore ^
  --host=%PGHOST% ^
  --port=%PGPORT% ^
  --username=%PGUSER% ^
  --dbname=%PGDATABASE% ^
  --clean ^
  --if-exists ^
  --no-owner ^
  --no-privileges ^
  "%PG_DUMP%"
if errorlevel 1 (
  echo.
  echo [WARN] pg_restore ha riportato avvisi ^(spesso innocui su DROP IF EXISTS^).
  echo        Verifica l'output sopra. Procedo con MongoDB.
  echo.
)
echo [OK] PostgreSQL ripristinato.
echo.
if "%1"=="--pg-only" goto :done

:mongo_check
REM =============================================================================
where node >nul 2>&1 || (
  echo [ERR] Node.js non trovato nel PATH.
  echo       Installa Node.js LTS da https://nodejs.org/
  goto :err
)
if not exist "%MONGO_DIR%" (
  echo [ERR] Directory mongo non trovata: %MONGO_DIR%
  goto :err
)

echo [2/2] Ripristino MongoDB (database: master)...
echo.

REM --- Installa il modulo mongodb in TEMP se non c'e' gia' ---
if not exist "%NODEMOD%\node_modules\mongodb" (
  echo       Installazione modulo mongodb in %NODEMOD%...
  mkdir "%NODEMOD%" 2>nul
  pushd "%NODEMOD%"
  echo {"name":"db-restore","version":"1.0.0"} > package.json
  call npm install mongodb --silent
  if errorlevel 1 (popd & goto :err)
  popd
  echo       Modulo installato.
  echo.
)

REM --- Script mongo-import con percorsi Windows ---
echo // generato da restore-db.bat > "%NODEMOD%\mongo-import-win.js"
echo const { MongoClient } = require('./node_modules/mongodb'); >> "%NODEMOD%\mongo-import-win.js"
echo const { EJSON }       = require('./node_modules/bson'); >> "%NODEMOD%\mongo-import-win.js"
echo const fs   = require('fs'); >> "%NODEMOD%\mongo-import-win.js"
echo const path = require('path'); >> "%NODEMOD%\mongo-import-win.js"
echo. >> "%NODEMOD%\mongo-import-win.js"
echo const MONGO_URI = 'mongodb://localhost:27017/?directConnection=true'; >> "%NODEMOD%\mongo-import-win.js"
echo const DB_NAME   = 'master'; >> "%NODEMOD%\mongo-import-win.js"
echo const inDir     = process.argv[2]; >> "%NODEMOD%\mongo-import-win.js"
echo. >> "%NODEMOD%\mongo-import-win.js"
echo const IMPORT_ORDER = ['GroupCollection','RoleCollection','ZoonApplicationRoleModel', >> "%NODEMOD%\mongo-import-win.js"
echo   'ProfileCollection','UserCollection','ZoonEntityModel','ZoonEntityHierarchy', >> "%NODEMOD%\mongo-import-win.js"
echo   'Property2Entity','Property2Structured','Layout2Entity','Component2Layout', >> "%NODEMOD%\mongo-import-win.js"
echo   'Component2Permission','Permission2Entity','Permission2Job','Action2Entity', >> "%NODEMOD%\mongo-import-win.js"
echo   'Action2Job','Job2Entity','Job2ApplicationRole','Job2Policy','Policy2Entity', >> "%NODEMOD%\mongo-import-win.js"
echo   'Policy2Workflow','Workflow2Entity','Events']; >> "%NODEMOD%\mongo-import-win.js"
echo. >> "%NODEMOD%\mongo-import-win.js"
echo (async () ^=^> { >> "%NODEMOD%\mongo-import-win.js"
echo   if (!inDir ^|^| !fs.existsSync(inDir)) { console.error('[ERR] Directory non trovata:', inDir); process.exit(1); } >> "%NODEMOD%\mongo-import-win.js"
echo   const client = new MongoClient(MONGO_URI); >> "%NODEMOD%\mongo-import-win.js"
echo   await client.connect(); >> "%NODEMOD%\mongo-import-win.js"
echo   const db = client.db(DB_NAME); >> "%NODEMOD%\mongo-import-win.js"
echo   const files = fs.readdirSync(inDir).filter(f =^> f.endsWith('.json')); >> "%NODEMOD%\mongo-import-win.js"
echo   const available = new Set(files.map(f =^> path.basename(f, '.json'))); >> "%NODEMOD%\mongo-import-win.js"
echo   const ordered   = IMPORT_ORDER.filter(c =^> available.has(c)); >> "%NODEMOD%\mongo-import-win.js"
echo   const remaining = [...available].filter(c =^> !IMPORT_ORDER.includes(c)); >> "%NODEMOD%\mongo-import-win.js"
echo   const seen = new Set(); >> "%NODEMOD%\mongo-import-win.js"
echo   const toImport = [...ordered,...remaining].filter(c=^>{ if(seen.has(c))return false; seen.add(c); return true; }); >> "%NODEMOD%\mongo-import-win.js"
echo   console.log('[mongo-import] DB:', DB_NAME, ' file trovati:', files.length); >> "%NODEMOD%\mongo-import-win.js"
echo   for (const name of toImport) { >> "%NODEMOD%\mongo-import-win.js"
echo     const inFile = path.join(inDir, name + '.json'); >> "%NODEMOD%\mongo-import-win.js"
echo     if (!fs.existsSync(inFile)) { console.log('  ' + name + ': file mancante, salto'); continue; } >> "%NODEMOD%\mongo-import-win.js"
echo     const docs = EJSON.parse(fs.readFileSync(inFile, 'utf8')); >> "%NODEMOD%\mongo-import-win.js"
echo     if (!Array.isArray(docs) ^|^| docs.length === 0) { console.log('  ' + name + ': vuoto, salto'); continue; } >> "%NODEMOD%\mongo-import-win.js"
echo     const col = db.collection(name); >> "%NODEMOD%\mongo-import-win.js"
echo     await col.deleteMany({}); >> "%NODEMOD%\mongo-import-win.js"
echo     await col.insertMany(docs, { ordered: false }); >> "%NODEMOD%\mongo-import-win.js"
echo     console.log('  ' + name + ': ' + docs.length + ' documenti'); >> "%NODEMOD%\mongo-import-win.js"
echo   } >> "%NODEMOD%\mongo-import-win.js"
echo   await client.close(); >> "%NODEMOD%\mongo-import-win.js"
echo   console.log('[mongo-import] completato'); >> "%NODEMOD%\mongo-import-win.js"
echo })().catch(e=^>{ console.error('[ERR]', e.message); process.exit(1); }); >> "%NODEMOD%\mongo-import-win.js"

pushd "%NODEMOD%"
node mongo-import-win.js "%MONGO_DIR%"
if errorlevel 1 (popd & goto :err)
popd

echo.
echo [OK] MongoDB ripristinato.

:done
echo.
echo === Restore completato ===
echo.
echo Prossimi passi:
echo   1. start-kie.bat  (se non e' gia' avviato)
echo   2. start-all.bat
echo   3. Login: http://localhost:5000  -  admin / Test1234!
echo.
goto :eof

:err
echo.
echo *** ERRORE durante il restore - vedi messaggio sopra ***
exit /b 1
