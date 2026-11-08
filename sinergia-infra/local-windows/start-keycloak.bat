@echo off
REM =============================================================================
REM start-keycloak.bat - Avvia Keycloak su :8000 (OPZIONALE)
REM
REM Con AUTH_MODE=local (default) Keycloak NON e' necessario.
REM Serve solo se vuoi usare AUTH_MODE=keycloak.
REM
REM Prerequisito: Keycloak scompattato in C:\sinergia\keycloak (vedi README sez. 6)
REM =============================================================================
setlocal
call "%~dp0env.local.bat"
call "%~dp0require-new-runtime.bat"
if errorlevel 1 exit /b 1
if not defined SINERGIA_KEYCLOAK_HOME (
  echo An explicit fresh Keycloak installation directory is required.
  exit /b 1
)
set "KC_HOME=%SINERGIA_KEYCLOAK_HOME%"

set KC_HOME=C:\sinergia\keycloak\keycloak-24.0.4

if not exist "%KC_HOME%\bin\kc.bat" (
  echo [ERR] Keycloak non trovato in %KC_HOME%
  echo       Vedi README.md sezione 6 per l'installazione.
  exit /b 1
)

set JAVA_HOME=%JAVA11_HOME%
set KC_BOOTSTRAP_ADMIN_USERNAME=admin
set KC_BOOTSTRAP_ADMIN_PASSWORD=admin

start "Keycloak :8000" cmd /k ""%KC_HOME%\bin\kc.bat" start-dev --http-port=8000"

echo Keycloak in avvio su http://localhost:8000 (admin/admin)
