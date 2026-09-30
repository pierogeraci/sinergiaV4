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
set MONGO_SCRIPT=%SNAPSHOT_DIR%\mongo-import-win.js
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
if not exist "%MONGO_SCRIPT%" (
  echo [ERR] Script non trovato: %MONGO_SCRIPT%
  goto :err
)

echo [2/2] Ripristino MongoDB (database: master)...
echo.

REM --- Installa il modulo mongodb in TEMP se non c'e' gia' ---
if not exist "%NODEMOD%\node_modules\mongodb" (
  echo       Installazione modulo mongodb in %NODEMOD% ^(solo prima volta^)...
  mkdir "%NODEMOD%" 2>nul
  pushd "%NODEMOD%"
  echo {"name":"db-restore","version":"1.0.0"} > package.json
  call npm install mongodb --silent
  if errorlevel 1 (popd & goto :err)
  popd
  echo       Modulo installato.
  echo.
)

REM --- Copia lo script nella cartella con node_modules e avvialo ---
copy /Y "%MONGO_SCRIPT%" "%NODEMOD%\mongo-import-win.js" >nul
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
echo   1. start-kie.bat  ^(se non e' gia' avviato^)
echo   2. start-all.bat
echo   3. Login: http://localhost:5000  -  admin / Test1234^^!
echo.
goto :eof

:err
echo.
echo *** ERRORE durante il restore - vedi messaggio sopra ***
exit /b 1
