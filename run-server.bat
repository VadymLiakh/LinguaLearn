@echo off
rem Запуск сервера LinguaLearn (http://localhost:8080). Не закривайте це вікно, поки працює застосунок.
chcp 65001 >nul
set "JAVA_HOME=C:\Users\vadim\.jdks\jbr-21.0.11"
cd /d "%~dp0"
call gradlew.bat :server:run --console=plain
pause
