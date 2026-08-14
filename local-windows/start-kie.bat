@echo off
REM =============================================================================
REM start-kie.bat - Avvia WildFly con KIE Server su :8180
REM
REM Prerequisito: WildFly installato (vedi README sezione 5) in C:\zoon\wildfly
REM               con kie-server.war in standalone\deployments e utente KIE creato.
REM =============================================================================
setlocal
call "%~dp0env.local.bat"

set WILDFLY_HOME=C:\zoon\wildfly\wildfly-26.1.3.Final

if not exist "%WILDFLY_HOME%\bin\standalone.bat" (
  echo [ERR] WildFly non trovato in %WILDFLY_HOME%
  echo       Vedi README.md sezione 5 per l'installazione.
  exit /b 1
)

REM WildFly richiede JDK 11
set JAVA_HOME=%JAVA11_HOME%

start "KIE Server :8180 (WildFly)" cmd /k ^
  ""%WILDFLY_HOME%\bin\standalone.bat" -c standalone-full.xml -b 127.0.0.1 ^
   -Djboss.http.port=8180 ^
   -Dorg.kie.server.id=kie-server ^
   -Dorg.kie.server.user=%KIE_SERVER_USER% ^
   -Dorg.kie.server.pwd=%KIE_SERVER_PASSWORD% ^
   -Dorg.kie.server.location=http://localhost:8180/kie-server/services/rest/server ^
   -Dorg.kie.server.bypass.auth.user=true"

echo KIE Server in avvio su http://localhost:8180 (attendere ~1-2 minuti)
echo Verifica: curl -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% http://localhost:8180/kie-server/services/rest/server
