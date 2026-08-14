@echo off
REM =============================================================================
REM start-keycloak.bat - Avvia Keycloak su :8000 (OPZIONALE)
REM
REM Con AUTH_MODE=local (default) Keycloak NON e' necessario.
REM Serve solo se vuoi usare AUTH_MODE=keycloak.
REM
REM Prerequisito: Keycloak scompattato in C:\zoon\keycloak (vedi README sez. 6)
REM =============================================================================
setlocal
call "%~dp0env.local.bat"

set KC_HOME=C:\zoon\keycloak\keycloak-24.0.4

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
