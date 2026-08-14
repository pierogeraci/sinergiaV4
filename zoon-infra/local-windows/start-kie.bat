@echo off
REM =============================================================================
REM start-kie.bat - Avvia WildFly con KIE Server su :8180
REM
REM Prerequisito: WildFly installato con kie-server.war in standalone\deployments
REM               e utente KIE creato. Configura WILDFLY_HOME in env.local.bat.
REM =============================================================================
setlocal
call "%~dp0env.local.bat"

if not exist "%WILDFLY_HOME%\bin\standalone.bat" (
  echo [ERR] WildFly non trovato in %WILDFLY_HOME%
  echo       Modifica WILDFLY_HOME in env.local.bat con il percorso corretto.
  echo       Esempio: set WILDFLY_HOME=C:\sinergia\wildfly\wildfly-26.1.3.Final
  pause
  exit /b 1
)

echo [KIE] Avvio WildFly da: %WILDFLY_HOME%

REM Usa un file helper per evitare problemi di virgolette multi-riga
start "KIE Server :8180 (WildFly)" cmd /k "%~dp0run-kie.bat"

echo KIE Server in avvio su http://localhost:8180 (attendere ~1-2 minuti)
echo Verifica: curl -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% http://localhost:8180/kie-server/services/rest/server
