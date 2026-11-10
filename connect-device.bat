@echo off
title AliveTasks ADB Connector
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0connect-device.ps1"
echo.
pause
