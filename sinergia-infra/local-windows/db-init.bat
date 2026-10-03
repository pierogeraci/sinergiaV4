@echo off
call "%~dp0require-new-runtime.bat"
if errorlevel 1 exit /b 1
if not defined SINERGIA_TENANT exit /b 1
psql -X -v ON_ERROR_STOP=1 -v "CONFIRM_NEW_DATABASE=%PGDATABASE%" -f "%~dp0..\db\postgres\install.sql"
if errorlevel 1 exit /b 1
node "%~dp0..\db\mongodb\init-sinergia-engine.js" "%SINERGIA_TENANT%"
exit /b %ERRORLEVEL%