@echo off
setlocal DisableDelayedExpansion
cd /d "%~dp0" || exit /b 1

if not exist "LanAgent.exe" (
    echo LanAgent.exe not found in this folder.
    pause
    exit /b 1
)

if /i "%~1"=="--admin" goto run

set "LAN_AGENT_LAUNCHER=%~f0"
powershell.exe -NoProfile -Command "Start-Process -FilePath $env:LAN_AGENT_LAUNCHER -Verb RunAs -ArgumentList '--admin' -ErrorAction Stop"
if errorlevel 1 pause
exit /b

:run
chcp 65001 >nul
set "HOST_IP="
set /p "HOST_IP=Server IP: "
if not defined HOST_IP exit /b 1

".\LanAgent.exe"
pause