@echo off
REM =============================================================================
REM deploy-kie-container.bat
REM Deploya il container zoon-workflows_1.0.0 su un KIE Server gia' avviato.
REM Prima di fare il deploy installa il JAR nel repository Maven locale, che e'
REM l'unico posto in cui KIE Server sa cercarlo.
REM Puo' essere lanciato manualmente oppure viene chiamato da start-kie.bat.
REM =============================================================================
setlocal
call "%~dp0env.local.bat"

set KIE_URL=http://localhost:%KIE_SERVER_PORT%/kie-server/services/rest/server
set CONTAINER_ID=zoon-workflows_1.0.0
set GROUP_ID=it.hndigee.zoon
set ARTIFACT_ID=zoon-workflows
set VERSION=1.0.0

REM --- Installa il JAR nel repository Maven locale ---
set M2_REPO=%USERPROFILE%\.m2\repository\it\hndigee\zoon\%ARTIFACT_ID%\%VERSION%

echo [KIE-DEPLOY] Installo %ARTIFACT_ID%-%VERSION%.jar nel repository Maven locale...
if not exist "%M2_REPO%" mkdir "%M2_REPO%"

copy /Y "%BUILDS%\%ARTIFACT_ID%-%VERSION%.jar" "%M2_REPO%\%ARTIFACT_ID%-%VERSION%.jar" >NUL
if errorlevel 1 (
  echo [KIE-DEPLOY] ERRORE: impossibile copiare il JAR da "%BUILDS%". Il file esiste?
  exit /b 1
)

REM Crea un POM minimo (richiesto da KIE per risolvere le dipendenze Maven)
(
  echo ^<?xml version="1.0" encoding="UTF-8"?^>
  echo ^<project^>
  echo   ^<modelVersion^>4.0.0^</modelVersion^>
  echo   ^<groupId^>%GROUP_ID%^</groupId^>
  echo   ^<artifactId^>%ARTIFACT_ID%^</artifactId^>
  echo   ^<version^>%VERSION%^</version^>
  echo   ^<packaging^>kjar^</packaging^>
  echo ^</project^>
) > "%M2_REPO%\%ARTIFACT_ID%-%VERSION%.pom"

echo [KIE-DEPLOY] JAR e POM installati in: %M2_REPO%

REM --- Attendi che il server sia pronto ---
echo [KIE-DEPLOY] Attendo che KIE Server sia pronto su %KIE_URL% ...

:WAIT
curl.exe -s -o NUL -w "%%{http_code}" -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% %KIE_URL% | findstr "200" >NUL 2>&1
if errorlevel 1 (
  timeout /t 5 /nobreak >NUL
  goto WAIT
)

echo [KIE-DEPLOY] Server pronto. Verifico se il container esiste gia'...

curl.exe -s -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% ^
  %KIE_URL%/containers/%CONTAINER_ID% | findstr "STARTED" >NUL 2>&1

if not errorlevel 1 (
  echo [KIE-DEPLOY] Container '%CONTAINER_ID%' gia' avviato - nessuna azione necessaria.
  goto END
)

echo [KIE-DEPLOY] Deploy container '%CONTAINER_ID%'...

curl.exe -s -X PUT ^
  -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% ^
  -H "Content-Type: application/json" ^
  -d "{\"release-id\":{\"group-id\":\"%GROUP_ID%\",\"artifact-id\":\"%ARTIFACT_ID%\",\"version\":\"%VERSION%\"}}" ^
  %KIE_URL%/containers/%CONTAINER_ID%

echo.
echo [KIE-DEPLOY] Verifica:
curl.exe -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% %KIE_URL%/containers/%CONTAINER_ID%

:END
echo.
echo [KIE-DEPLOY] Fatto.
