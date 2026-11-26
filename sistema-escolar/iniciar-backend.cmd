@echo off
chcp 65001 >nul
title Sistema Escolar - Backend (porta 8080)
cd /d "%~dp0backend"

where java >nul 2>nul
if errorlevel 1 (
  echo [ERRO] Java nao encontrado. Instale o JDK 17 ou superior e tente novamente.
  pause
  exit /b 1
)

echo Iniciando o backend (Spring Boot) em http://localhost:8080 ...
echo Na primeira execucao o Maven baixa as dependencias (pode levar alguns minutos).
echo O banco "sistema_escolar" e as tabelas sao criados automaticamente no MySQL.
echo.
call "%~dp0backend\mvnw.cmd" spring-boot:run
echo.
echo O backend foi encerrado.
pause
