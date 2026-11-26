@echo off
chcp 65001 >nul
title Sistema Escolar - Frontend (porta 5173)
cd /d "%~dp0frontend"

where npm >nul 2>nul
if errorlevel 1 (
  echo [ERRO] Node.js/npm nao encontrado. Instale o Node.js 18 ou superior e tente novamente.
  pause
  exit /b 1
)

if not exist node_modules (
  echo Instalando dependencias do frontend...
  call npm install
)

echo Iniciando o frontend em http://localhost:5173 ...
call npm run dev
pause
