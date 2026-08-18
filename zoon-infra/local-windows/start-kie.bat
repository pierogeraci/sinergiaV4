@echo off
REM =============================================================================
REM start-kie.bat - Avvia WildFly con KIE Server su :8180
REM               e deploya automaticamente il container zoon-workflows_1.0.0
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

REM =============================================================================
REM 1) Installa il KJAR nel repository Maven locale (%USERPROFILE%\.m2)
REM    Necessario affinche' KIE Server possa risolvere le dipendenze del container.
REM =============================================================================
echo [KIE] Installazione KJAR nel repository Maven locale...

set M2_DIR=%USERPROFILE%\.m2\repository\it\hndigee\zoon\zoon-workflows\1.0.0
if not exist "%M2_DIR%" mkdir "%M2_DIR%"

set KJAR_SRC=%BUILDS%\zoon-workflows-1.0.0.jar
if not exist "%KJAR_SRC%" (
  echo [WARN] KJAR non trovato in %KJAR_SRC%
  echo        Assicurati che il file sia presente nella cartella builds\.
) else (
  copy /Y "%KJAR_SRC%" "%M2_DIR%\zoon-workflows-1.0.0.jar" >NUL

  REM Genera POM minimo se non esiste gia'
  if not exist "%M2_DIR%\zoon-workflows-1.0.0.pom" (
    (
      echo ^<?xml version="1.0" encoding="UTF-8"?^>
      echo ^<project^>
      echo   ^<modelVersion^>4.0.0^</modelVersion^>
      echo   ^<groupId^>it.hndigee.zoon^</groupId^>
      echo   ^<artifactId^>zoon-workflows^</artifactId^>
      echo   ^<version^>1.0.0^</version^>
      echo   ^<packaging^>jar^</packaging^>
      echo ^</project^>
    ) > "%M2_DIR%\zoon-workflows-1.0.0.pom"
  )

  echo [KIE] KJAR installato in: %M2_DIR%
)

REM =============================================================================
REM 2) Pre-popola kie-server.xml con il container zoon-workflows_1.0.0
REM    KIE Server legge questo file all'avvio e ricrea i container definiti.
REM    Il file viene scritto solo se non esiste, per non sovrascrivere
REM    configurazioni aggiuntive create dall'utente.
REM =============================================================================
set KIE_DATA_DIR=%WILDFLY_HOME%\standalone\data\kie
if not exist "%KIE_DATA_DIR%" mkdir "%KIE_DATA_DIR%"

set KIE_SERVER_XML=%KIE_DATA_DIR%\kie-server.xml

if not exist "%KIE_SERVER_XML%" (
  echo [KIE] Creazione kie-server.xml con container zoon-workflows_1.0.0...
  (
    echo ^<?xml version="1.0" encoding="UTF-8" standalone="yes"?^>
    echo ^<kie-server-state^>
    echo     ^<controllers/^>
    echo     ^<configuration^>
    echo         ^<configItems/^>
    echo     ^</configuration^>
    echo     ^<containers^>
    echo         ^<container^>
    echo             ^<containerId^>zoon-workflows_1.0.0^</containerId^>
    echo             ^<releaseId^>
    echo                 ^<groupId^>it.hndigee.zoon^</groupId^>
    echo                 ^<artifactId^>zoon-workflows^</artifactId^>
    echo                 ^<version^>1.0.0^</version^>
    echo             ^</releaseId^>
    echo             ^<status^>STARTED^</status^>
    echo             ^<configItems/^>
    echo             ^<messages/^>
    echo         ^</container^>
    echo     ^</containers^>
    echo ^</kie-server-state^>
  ) > "%KIE_SERVER_XML%"
  echo [KIE] kie-server.xml creato in: %KIE_DATA_DIR%
) else (
  echo [KIE] kie-server.xml gia' presente - mantenuto invariato.
  echo       Per forzare la ricreazione, elimina: %KIE_SERVER_XML%
)

REM =============================================================================
REM 3) Avvia WildFly con KIE Server
REM =============================================================================
echo.
echo [KIE] Avvio WildFly da: %WILDFLY_HOME%
start "KIE Server :8180 (WildFly)" cmd /k "%~dp0run-kie.bat"

echo.
echo KIE Server in avvio su http://localhost:8180 (attendere ~1-2 minuti)
echo Container 'zoon-workflows_1.0.0' verra' avviato automaticamente.
echo.
echo Verifica container:
echo   curl -u %KIE_SERVER_USER%:%KIE_SERVER_PASSWORD% http://localhost:%KIE_SERVER_PORT%/kie-server/services/rest/server/containers
