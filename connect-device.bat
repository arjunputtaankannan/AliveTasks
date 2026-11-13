@echo off
title AliveTasks — Wireless ADB Connector
cls
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0connect-device.ps1"
echo.
pause
