@echo off
REM =============================================================================
REM stop-all.bat - Ferma tutti i servizi Zoon avviati con start-all.bat
REM
REM Chiude i processi java dei microservizi e il server dell'Admin UI.
REM NON ferma PostgreSQL/MongoDB (sono servizi Windows) ne' WildFly
REM (chiudere la sua finestra o usare stop-kie qui sotto).
REM =============================================================================

echo === ZOON Stop (Windows) ===

REM Chiude i processi java lanciati dai JAR zoon (filtra per commandline)
for %%J in (log-manager communicator zoon-configurator zoon-entity zoon-user-manager zoon-client zoon-core zoon-api zoon-engine) do (
  wmic process where "name='java.exe' and commandline like '%%%%J%%'" delete >nul 2>&1
  echo   [STOP] %%J
)

REM Admin UI (http-server via node)
wmic process where "name='node.exe' and commandline like '%%http-server%%'" delete >nul 2>&1
echo   [STOP] admin-ui

REM WildFly / KIE Server (decommentare per fermare anche il KIE)
REM wmic process where "name='java.exe' and commandline like '%%standalone%%'" delete >nul 2>&1
REM echo   [STOP] KIE Server

echo.
echo === Stop completato ===
pause
