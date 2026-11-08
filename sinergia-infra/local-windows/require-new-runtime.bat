@echo off
if not defined SINERGIA_RUNTIME_CONFIG_BAT (
  echo Explicit fresh-installation runtime configuration required.
  exit /b 1
)
if not exist "%SINERGIA_RUNTIME_CONFIG_BAT%" exit /b 1
call "%SINERGIA_RUNTIME_CONFIG_BAT%"
if errorlevel 1 exit /b 1
if not "%SINERGIA_FRESH_INSTALLATION%"=="1" exit /b 1
if not defined PGHOST exit /b 1
if not defined PGPORT exit /b 1
if not defined PGDATABASE exit /b 1
if not defined PGUSER exit /b 1
if not defined POSTGRES_URI exit /b 1
if not defined SPRING_DATA_MONGODB_URI exit /b 1
set "MONGODB_URI=%SPRING_DATA_MONGODB_URI%"
exit /b 0