@echo off
REM =============================================================================
REM run-kie.bat - Eseguito DENTRO la finestra "KIE Server :8180"
REM Non lanciare direttamente: viene chiamato da start-kie.bat
REM =============================================================================
call "%~dp0env.local.bat"
call "%~dp0require-new-runtime.bat"
if errorlevel 1 exit /b 1
if not defined SINERGIA_KIE_BASE (
  echo An explicit fresh WildFly server base is required.
  exit /b 1
)

set JAVA_HOME=%JAVA11_HOME%

"%WILDFLY_HOME%\bin\standalone.bat" ^
  -c standalone-full.xml ^
  "-Djboss.server.base.dir=%SINERGIA_KIE_BASE%" ^
  -b 127.0.0.1 ^
  -Djboss.http.port=8180 ^
  -Dorg.kie.server.id=kie-server ^
  -Dorg.kie.server.user=%KIE_SERVER_USER% ^
  -Dorg.kie.server.pwd=%KIE_SERVER_PASSWORD% ^
  -Dorg.kie.server.location=http://localhost:8180/kie-server/services/rest/server ^
  -Dorg.kie.server.bypass.auth.user=true ^
  -Dkie.maven.settings.custom=%BUILDS%\maven-settings.xml
