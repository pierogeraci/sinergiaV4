@echo off
REM =============================================================================
REM ensure-local-jwt-keys.bat - Genera le chiavi RSA del JWT locale se mancano
REM Richiamato da env.local.bat. Le chiavi non sono versionate: ogni macchina
REM genera le proprie in %SINERGIA_HOME%keys al primo avvio.
REM Serve openssl nel PATH (incluso in Git for Windows: C:\Program Files\Git\usr\bin).
REM Rigenerare: cancellare i file .pem in keys\ e rilanciare.
REM =============================================================================
if exist "%LOCAL_JWT_PRIVATE_KEY_PATH%" if exist "%LOCAL_JWT_PUBLIC_KEY_PATH%" goto :eof

where openssl >nul 2>nul
if errorlevel 1 (
  echo [local-jwt] openssl non trovato nel PATH: impossibile generare le chiavi 1>&2
  exit /b 1
)

if not exist "%SINERGIA_HOME%keys" mkdir "%SINERGIA_HOME%keys"
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "%LOCAL_JWT_PRIVATE_KEY_PATH%" 2>nul || exit /b 1
openssl pkey -in "%LOCAL_JWT_PRIVATE_KEY_PATH%" -pubout -out "%LOCAL_JWT_PUBLIC_KEY_PATH%" 2>nul || exit /b 1
echo [local-jwt] Generate nuove chiavi RSA in %SINERGIA_HOME%keys
