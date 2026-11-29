@echo off
title WebToApp Suite Launcher
echo ===================================================
echo             WebToApp Full Stack Suite
echo ===================================================
echo Launching:
echo   [1] FastAPI Backend  -> http://localhost:8000
echo   [2] Vue.js Admin     -> http://localhost:3000
echo ===================================================
start "WebToApp Backend Server" cmd /k "cd /d "%~dp0server" && python main.py"
start "WebToApp Admin Dashboard" cmd /k "cd /d "%~dp0admin" && npm.cmd run dev"
echo.
echo Both servers are launching in separate windows!
pause
