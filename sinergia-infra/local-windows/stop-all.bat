@echo off
REM =============================================================================
REM stop-all.bat - Ferma tutti i servizi Sinergia avviati con start-all.bat
REM
REM Usa PowerShell (CIM) per individuare i processi tramite la riga di comando:
REM funziona anche su Windows 11 dove WMIC non e' piu' disponibile.
REM NON ferma PostgreSQL/MongoDB (sono servizi Windows) ne' WildFly/KIE
REM (decommentare la riga in fondo per fermare anche quello).
REM =============================================================================

echo === SINERGIA Stop (Windows) ===

set ERR=0

for %%J in (log-manager-1.6 communicator-1.7 sinergia-configurator-1.9 sinergia-entity-1.8 sinergia-user-manager-1.10 sinergia-client-1.9 sinergia-core-1.9 sinergia-api-1.9 sinergia-engine-0.0) do (
  powershell -NoProfile -Command ^
    "$p = Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { $_.CommandLine -like '*%%J*.jar*' }; if ($p) { $p | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }; Write-Host '  [STOP] %%J' } else { Write-Host '  [ -- ] %%J (non in esecuzione)' }"
  if errorlevel 1 set ERR=1
)

REM Admin UI (http-server via node)
powershell -NoProfile -Command ^
  "$p = Get-CimInstance Win32_Process -Filter \"Name='node.exe'\" | Where-Object { $_.CommandLine -like '*http-server*' }; if ($p) { $p | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }; Write-Host '  [STOP] admin-ui' } else { Write-Host '  [ -- ] admin-ui (non in esecuzione)' }"
if errorlevel 1 set ERR=1

REM WildFly / KIE Server (decommentare per fermare anche il KIE)
REM powershell -NoProfile -Command "$p = Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" | Where-Object { $_.CommandLine -like '*jboss*standalone*' }; if ($p) { $p | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }; Write-Host '  [STOP] KIE Server' }"

echo.
if %ERR%==1 (
  echo *** ATTENZIONE: alcuni processi potrebbero non essere stati fermati.
  echo     Controlla con il Task Manager ^(java.exe / node.exe^).
) else (
  echo === Stop completato ===
)
pause
