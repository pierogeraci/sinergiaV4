@echo off
REM =============================================================================
REM check-status.bat - Verifica che tutti i servizi rispondano
REM Richiede curl (incluso in Windows 10/11)
REM =============================================================================
setlocal enabledelayedexpansion
call "%~dp0env.local.bat" >nul

echo === ZOON Status ===
echo.

for %%S in (
  "log-manager;8080"
  "user-manager;8082"
  "zoon-client;8083"
  "zoon-entity;8084"
  "zoon-engine;8085"
  "configurator;8087"
  "zoon-core;8088"
  "zoon-api;8090"
  "communicator;8099"
) do (
  for /f "tokens=1,2 delims=;" %%a in (%%S) do (
    for /f %%c in ('curl -s -o nul -w "%%{http_code}" http://localhost:%%b/v3/api-docs 2^>nul') do (
      if "%%c"=="200" (echo   [OK ]  %%a  :%%b) else (echo   [!!!]  %%a  :%%b  ^(HTTP %%c^))
    )
  )
)

for /f %%c in ('curl -s -o nul -w "%%{http_code}" -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% http://localhost:8180/kie-server/services/rest/server 2^>nul') do (
  if "%%c"=="200" (echo   [OK ]  KIE Server :8180) else (echo   [!!!]  KIE Server :8180 ^(HTTP %%c^))
)

for /f %%c in ('curl -s -o nul -w "%%{http_code}" http://localhost:5000 2^>nul') do (
  if "%%c"=="200" (echo   [OK ]  Admin UI :5000) else (echo   [!!!]  Admin UI :5000 ^(HTTP %%c^))
)

echo.
pause
