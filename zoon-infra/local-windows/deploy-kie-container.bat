@echo off
REM =============================================================================
REM deploy-kie-container.bat
REM Deploya il container zoon-workflows_1.0.0 su un KIE Server gia' avviato.
REM Attende che il server sia pronto prima di procedere.
REM Può essere lanciato manualmente oppure viene chiamato da start-kie.bat.
REM =============================================================================
setlocal
call "%~dp0env.local.bat"

set KIE_URL=http://localhost:%KIE_SERVER_PORT%/kie-server/services/rest/server
set CONTAINER_ID=zoon-workflows_1.0.0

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
  -d "{\"release-id\":{\"group-id\":\"it.hndigee.zoon\",\"artifact-id\":\"zoon-workflows\",\"version\":\"1.0.0\"}}" ^
  %KIE_URL%/containers/%CONTAINER_ID%

echo.
echo [KIE-DEPLOY] Verifica:
curl.exe -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% %KIE_URL%/containers/%CONTAINER_ID%

:END
echo.
echo [KIE-DEPLOY] Fatto.
