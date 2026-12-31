@echo off
chcp 65001 >nul
cd /d "%~dp0"
where java >nul 2>nul || (echo Mungon Java. Instalo JDK 17 ose me te ri: https://adoptium.net & pause & exit /b 1)
java --module-path "lib\javafx-win" --add-modules javafx.controls -cp "lib\*" provimet.gui.ClientMain
if errorlevel 1 echo Klienti nuk u nis. Kontrollo qe Java te jete 17 ose me e re, 64-bit x64: java -version
pause
