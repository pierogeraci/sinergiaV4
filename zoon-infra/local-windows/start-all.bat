@echo off
REM =============================================================================
REM start-all.bat - Avvia tutti i microservizi Zoon + Admin UI su Windows
REM
REM Ogni servizio parte in una finestra separata (start "titolo").
REM I log su console restano visibili nelle singole finestre.
REM
REM Prerequisiti gia' avviati: PostgreSQL, MongoDB (rs0), WildFly/KIE (start-kie.bat)
REM =============================================================================
setlocal
call "%~dp0env.local.bat"

echo === ZOON Start (Windows) ===
echo.

REM --- Strato 1: log-manager (tutti gli altri vi scrivono i log) ---
echo [1/10] log-manager :8080
start "zoon log-manager :8080" cmd /k ^
  "set SERVER_PORT=8080&& "%JAVA11_HOME%\bin\java" -Dserver.address=127.0.0.1 -jar "%BUILDS%\log-manager-1.6.0.jar""
timeout /t 20 /nobreak >nul

REM --- Strato 2: servizi autonomi ---
echo [2/10] communicator :8099
start "zoon communicator :8099" cmd /k ^
  "set SERVER_PORT=8099&& "%JAVA11_HOME%\bin\java" -Dserver.address=127.0.0.1 -jar "%BUILDS%\communicator-1.7.0.jar""

echo [3/10] zoon-configurator :8087
start "zoon configurator :8087" cmd /k ^
  "set SERVER_PORT=8087&& "%JAVA11_HOME%\bin\java" -Dserver.address=127.0.0.1 -jar "%BUILDS%\zoon-configurator-1.9.0.jar""

echo [4/10] zoon-entity :8084
start "zoon entity :8084" cmd /k ^
  "set SERVER_PORT=8084&& "%JAVA11_HOME%\bin\java" -Dserver.address=127.0.0.1 -jar "%BUILDS%\zoon-entity-1.8.1.jar""

echo [5/10] zoon-user-manager :8082
start "zoon user-manager :8082" cmd /k ^
  "set SERVER_PORT=8082&& "%JAVA11_HOME%\bin\java" -Dserver.address=127.0.0.1 -jar "%BUILDS%\zoon-user-manager-1.10.0-SNAPSHOT.jar""

timeout /t 25 /nobreak >nul

REM --- Strato 3: client ---
echo [6/10] zoon-client :8083
start "zoon client :8083" cmd /k ^
  "set SERVER_PORT=8083&& "%JAVA11_HOME%\bin\java" -Dserver.address=127.0.0.1 -jar "%BUILDS%\zoon-client-1.9.1.jar""

REM --- Strato 4: core ---
echo [7/10] zoon-core :8088
start "zoon core :8088" cmd /k ^
  "set SERVER_PORT=8088&& "%JAVA11_HOME%\bin\java" -Dserver.address=127.0.0.1 -jar "%BUILDS%\zoon-core-1.9.1.jar""

timeout /t 15 /nobreak >nul

REM --- Strato 5: api + engine ---
echo [8/10] zoon-api :8090
start "zoon api :8090" cmd /k ^
  "set SERVER_PORT=8090&& set PORT=8090&& "%JAVA11_HOME%\bin\java" -Dserver.address=127.0.0.1 -jar "%BUILDS%\zoon-api-1.9.0.jar""

echo [9/10] zoon-engine :8085 (JDK 24)
start "zoon engine :8085" cmd /k ^
  "set SERVER_PORT=8085&& "%JAVA24_HOME%\bin\java" -Dserver.address=127.0.0.1 -jar "%BUILDS%\zoon-engine-0.0.1-SNAPSHOT.jar""

REM Il seed usa esclusivamente le API amministrative e ritenta finche' engine
REM e user-manager sono disponibili. Il log resta in %TEMP% per diagnosi.
if /I not "%SEED_TAG_ENTITY%"=="false" (
  echo [seed] Entita' tag in background (log: %TEMP%\zoon-tag-seed.log)
  start "zoon tag seed" /b cmd /c ^
    ""node" "%~dp0..\scripts\seed-tag-entity.js" > "%TEMP%\zoon-tag-seed.log" 2>&1"
)

REM --- Admin UI ---
echo [10/10] Admin UI :5000
call "%~dp0start-admin-ui.bat"
call "%~dp0start-client-ui.bat"

echo.
echo === Avvio lanciato: attendere ~2 minuti che tutti i servizi siano pronti ===
echo.
echo   Admin UI     : http://localhost:5000
echo   Client UI    : http://localhost:4200
echo   Engine       : http://localhost:8085/v3/api-docs
echo   KIE Server   : http://localhost:8180/kie-server/services/rest/server
echo.
echo   Login: admin / Test1234!
echo.
echo Verifica: check-status.bat
