@echo off
cd /d "%~dp0ai-service"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-asha.ps1" -Component ai
exit /b %ERRORLEVEL%
