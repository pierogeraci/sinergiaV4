@echo off
REM =============================================================================
REM start-admin-ui.bat - Avvia l'Admin UI (build gia' compilata) su :5000
REM
REM Usa http-server (npm) per servire la build statica in builds\admin-ui.
REM Le chiamate API dell'Admin UI vanno dirette a http://localhost:8085 (engine).
REM
REM Prerequisito: Node.js nel PATH.
REM =============================================================================
setlocal
call "%~dp0env.local.bat"

REM Individua la cartella browser della build Angular (application builder)
set UI_DIR=%BUILDS%\admin-ui
if exist "%UI_DIR%\sinergia-admin-ui\index.html" set UI_DIR=%UI_DIR%\sinergia-admin-ui
if exist "%UI_DIR%\browser" set UI_DIR=%UI_DIR%\browser
if exist "%UI_DIR%\sinergia-admin-ui\browser" set UI_DIR=%UI_DIR%\sinergia-admin-ui\browser

echo Avvio Admin UI da: %UI_DIR%
start "sinergia admin-ui :5000" cmd /k ^
  node "%~dp0..\scripts\serve-ui.js" admin "%UI_DIR%"
