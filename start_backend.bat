@echo off
title WebToApp Backend Server
echo ===================================================
echo       WebToApp FastAPI Server & Database
echo ===================================================
echo [1] Checking database: webtoapp.db
echo [2] Starting server at http://localhost:8000
echo [3] API Documentation at http://localhost:8000/docs
echo ===================================================
cd /d "%~dp0server"
python main.py
pause
