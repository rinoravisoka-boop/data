@echo off
chcp 65001 >nul
cd /d "%~dp0"
where java >nul 2>nul || (echo Mungon Java. Instalo JDK 17 ose me te ri: https://adoptium.net & pause & exit /b 1)
java -cp "lib\h2-2.6.260.jar" org.h2.tools.Console -url "jdbc:h2:file:./data/provimet;IFEXISTS=TRUE" -user provimet -password fshmn2026
pause
