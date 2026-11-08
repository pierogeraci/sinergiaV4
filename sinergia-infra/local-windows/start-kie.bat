@echo off
REM =============================================================================
REM start-kie.bat - Avvia WildFly con KIE Server su :8180
REM               e deploya automaticamente il container sinergia-workflows_1.0.0
REM
REM Prerequisito: WildFly installato con kie-server.war in standalone\deployments
REM               e utente KIE creato. Configura WILDFLY_HOME in env.local.bat.
REM =============================================================================
setlocal
call "%~dp0env.local.bat"
call "%~dp0require-new-runtime.bat"
if errorlevel 1 exit /b 1
if not defined SINERGIA_KIE_BASE exit /b 1

if not exist "%WILDFLY_HOME%\bin\standalone.bat" (
  echo [ERR] WildFly non trovato in %WILDFLY_HOME%
  echo       Modifica WILDFLY_HOME in env.local.bat con il percorso corretto.
  echo       Esempio: set WILDFLY_HOME=C:\sinergia\wildfly\wildfly-26.1.3.Final
  pause
  exit /b 1
)

REM =============================================================================
REM 1) Organizza il KJAR dentro builds\kjar-repo\ con struttura Maven
REM    KIE Server resolvera' le dipendenze da li' (vedi maven-settings.xml).
REM    Il jar originale in builds\ non viene spostato ne' rinominato.
REM =============================================================================
set KJAR_SRC=%BUILDS%\sinergia-workflows-1.0.0.jar
set KJAR_REPO=%BUILDS%\kjar-repo\it\csa\sinergia\sinergia-workflows\1.0.0

if not exist "%KJAR_SRC%" (
  echo [WARN] KJAR non trovato: %KJAR_SRC%
  echo        Assicurati che builds\sinergia-workflows-1.0.0.jar sia presente.
) else (
  if not exist "%KJAR_REPO%" mkdir "%KJAR_REPO%"
  copy /Y "%KJAR_SRC%" "%KJAR_REPO%\sinergia-workflows-1.0.0.jar" >NUL

  if not exist "%KJAR_REPO%\sinergia-workflows-1.0.0.pom" (
    (
      echo ^<?xml version="1.0" encoding="UTF-8"?^>
      echo ^<project^>
      echo   ^<modelVersion^>4.0.0^</modelVersion^>
      echo   ^<groupId^>it.csa.sinergia^</groupId^>
      echo   ^<artifactId^>sinergia-workflows^</artifactId^>
      echo   ^<version^>1.0.0^</version^>
      echo   ^<packaging^>jar^</packaging^>
      echo ^</project^>
    ) > "%KJAR_REPO%\sinergia-workflows-1.0.0.pom"
  )

  echo [KIE] KJAR pronto in: %KJAR_REPO%
)

REM =============================================================================
REM 2) Crea maven-settings.xml dentro builds\ (una sola volta)
REM    Dice a KIE Server di usare builds\kjar-repo\ come repository Maven locale,
REM    senza toccare %USERPROFILE%\.m2.
REM =============================================================================
set MVN_SETTINGS=%BUILDS%\maven-settings.xml
set KJAR_REPO_ROOT=%BUILDS%\kjar-repo

if not exist "%MVN_SETTINGS%" (
  echo [KIE] Creazione maven-settings.xml in builds\...
  (
    echo ^<?xml version="1.0" encoding="UTF-8"?^>
    echo ^<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"^>
    echo   ^<localRepository^>%KJAR_REPO_ROOT%^</localRepository^>
    echo   ^<offline^>true^</offline^>
    echo ^</settings^>
  ) > "%MVN_SETTINGS%"
  echo [KIE] maven-settings.xml creato: %MVN_SETTINGS%
) else (
  echo [KIE] maven-settings.xml gia' presente - mantenuto invariato.
)

REM =============================================================================
REM 3) Avvia WildFly con KIE Server
REM =============================================================================
echo.
echo [KIE] Avvio WildFly da: %WILDFLY_HOME%
start "KIE Server :8180 (WildFly)" cmd /k "%~dp0run-kie.bat"

REM =============================================================================
REM 4) Avvia in background il deploy del container
REM    deploy-kie-container.bat attende che il server sia pronto (polling)
REM    e poi crea il container via REST API se non gia' presente.
REM    Funziona anche se kie-server.xml esisteva gia' senza il container.
REM =============================================================================
start "KIE Deploy container" cmd /c "%~dp0deploy-kie-container.bat"

echo.
echo KIE Server in avvio su http://localhost:8180 (attendere ~1-2 minuti)
echo Il container 'sinergia-workflows_1.0.0' verra' deployato automaticamente.
echo.
echo Verifica container (da PowerShell usa curl.exe, non curl):
echo   curl.exe -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% http://localhost:%KIE_SERVER_PORT%/kie-server/services/rest/server/containers
