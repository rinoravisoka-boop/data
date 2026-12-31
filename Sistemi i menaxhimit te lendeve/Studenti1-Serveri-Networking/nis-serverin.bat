@echo off
chcp 65001 >nul
cd /d "%~dp0"
where java >nul 2>nul || (echo Mungon Java. Instalo JDK 17 ose me te ri: https://adoptium.net & pause & exit /b 1)
java -cp "lib\*" provimet.main.ServerMain server.properties
pause
