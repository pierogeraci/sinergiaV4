@echo off
REM Use the same JSON-validated provisioner as Linux; no HTTP-200-only shortcut.
REM Build/install it.csa.sinergia:sinergia-workflows:1.0.0 first.
node "%~dp0..\scripts\provision-sinergia-kie.js" %*
exit /b %ERRORLEVEL%