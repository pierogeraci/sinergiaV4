@echo off
REM =============================================================================
REM start-client-ui.bat - Avvia la Client UI (build gia' compilata) su :4200
REM
REM Usa http-server (npm) per servire la build statica in builds\client-ui.
REM Le chiamate API vanno dirette a http://localhost:8083/sinergia-client
REM (configurato in builds\client-ui\assets\environment\environment.json).
REM
REM Prerequisito: Node.js nel PATH.
REM =============================================================================
setlocal
call "%~dp0env.local.bat"

set UI_DIR=%BUILDS%\client-ui
if exist "%UI_DIR%\sinergia-client-ui\index.html" set UI_DIR=%UI_DIR%\sinergia-client-ui
if exist "%UI_DIR%\browser" set UI_DIR=%UI_DIR%\browser
if exist "%UI_DIR%\sinergia-client-ui\browser" set UI_DIR=%UI_DIR%\sinergia-client-ui\browser

echo Avvio Client UI da: %UI_DIR%
start "sinergia client-ui :4200" cmd /k ^
  node "%~dp0..\scripts\serve-ui.js" client "%UI_DIR%"
