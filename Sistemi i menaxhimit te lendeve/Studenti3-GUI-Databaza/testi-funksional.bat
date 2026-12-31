@echo off
chcp 65001 >nul
cd /d "%~dp0"
where java >nul 2>nul || (echo Mungon Java. Instalo JDK 17 ose me te ri: https://adoptium.net & pause & exit /b 1)
set IP=localhost
set /p IP=Shkruaj IP e serverit (Enter = localhost): 
java -cp "lib\*" provimet.app.FunctionalTest "%IP%"
pause
