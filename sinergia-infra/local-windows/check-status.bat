@echo off
REM =============================================================================
REM check-status.bat - Verifica che tutti i servizi Sinergia rispondano
REM Richiede curl (incluso in Windows 10/11)
REM =============================================================================
setlocal
call "%~dp0env.local.bat" >nul

echo === SINERGIA Status ===
echo.

REM helper: check_svc <label> <port> <path>
REM (path include il context-path, es. /log-manager/v3/api-docs)

call :check "log-manager     " 8080 /log-manager/v3/api-docs
call :check "user-manager    " 8082 /sinergia-user-manager/v3/api-docs
call :check "sinergia-client     " 8083 /sinergia-client/v3/api-docs
call :check "sinergia-entity     " 8084 /sinergia-entity/v3/api-docs
call :check "sinergia-engine     " 8085 /v3/api-docs
call :check "configurator    " 8087 /sinergia-configurator/v3/api-docs
call :check "sinergia-core       " 8088 /sinergia-core/v3/api-docs
call :check "sinergia-api        " 8090 /sinergia-api/v3/api-docs
call :check "communicator    " 8099 /communicator/v3/api-docs

echo.
REM KIE Server (autenticazione basic)
for /f %%c in ('curl -s -o nul -w "%%{http_code}" -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% http://localhost:8180/kie-server/services/rest/server 2^>nul') do (
  if "%%c"=="200" (
    echo   [OK ]  KIE Server      :8180
  ) else if "%%c"=="000" (
    echo   [-- ]  KIE Server      :8180  (non avviato - esegui start-kie.bat^)
  ) else (
    echo   [!!!]  KIE Server      :8180  (HTTP %%c^)
  )
)

REM Admin UI
for /f %%c in ('curl -s -o nul -w "%%{http_code}" http://localhost:5000 2^>nul') do (
  if "%%c"=="200" (echo   [OK ]  Admin UI        :5000) else (echo   [!!!]  Admin UI        :5000  (HTTP %%c^))
)

echo.
pause
goto :eof

REM --- subroutine ---
:check
set _lbl=%~1
set _port=%~2
set _path=%~3
for /f %%c in ('curl -s -o nul -w "%%{http_code}" http://localhost:%_port%%_path% 2^>nul') do (
  if "%%c"=="200" (
    echo   [OK ]  %_lbl%  :%_port%
  ) else if "%%c"=="000" (
    echo   [-- ]  %_lbl%  :%_port%  (non avviato^)
  ) else (
    echo   [!!!]  %_lbl%  :%_port%  (HTTP %%c^)
  )
)
goto :eof
