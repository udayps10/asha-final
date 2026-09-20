@echo off
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-asha.ps1" -Component backend
exit /b %ERRORLEVEL%
