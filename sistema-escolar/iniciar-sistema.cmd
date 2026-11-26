@echo off
chcp 65001 >nul
title Sistema Escolar
echo ==============================================================
echo   SISTEMA DE GESTAO E COMUNICACAO ESCOLAR
echo ==============================================================
echo  Requisitos: MySQL em execucao (usuario/senha em
echo  backend\src\main\resources\application.yml), Java 17+ e Node.js 18+.
echo.
echo  Abrindo o backend e o frontend em duas janelas...
echo  Nao feche essas janelas enquanto estiver usando o sistema.
echo.

start "Sistema Escolar - Backend" cmd /k ""%~dp0iniciar-backend.cmd""
start "Sistema Escolar - Frontend" cmd /k ""%~dp0iniciar-frontend.cmd""

echo  Aguardando os servidores iniciarem...
timeout /t 30 /nobreak >nul
start "" http://localhost:5173

echo.
echo  Sistema aberto no navegador: http://localhost:5173
echo  Primeiro acesso: usuario "admin" / senha "Admin@123" (altere em "Meu perfil").
echo.
pause
