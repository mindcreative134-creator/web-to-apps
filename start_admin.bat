@echo off
title WebToApp Admin Dashboard
echo ===================================================
echo       WebToApp Admin Panel (Vue.js + Vite)
echo ===================================================
echo [1] Launching Admin Dashboard at http://localhost:3000
echo ===================================================
cd /d "%~dp0admin"
npm.cmd run dev
pause
