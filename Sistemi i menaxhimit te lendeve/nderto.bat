@echo off
cd /d "%~dp0"
where javac >nul 2>nul || (echo Mungon JDK 17 ose me i ri: https://adoptium.net & pause & exit /b 1)
set S1=Studenti1-Serveri-Networking
set S2=Studenti2-Multithreading-Logjika
set S3=Studenti3-GUI-Databaza
if exist build rmdir /s /q build
mkdir build\classes\provimet\db
javac --release 17 -encoding UTF-8 -d build\classes --module-path "%S3%\lib\javafx-win" --add-modules javafx.controls -cp "%S1%\lib\h2-2.6.260.jar" %S1%\src\provimet\net\*.java %S1%\src\provimet\main\*.java %S2%\src\provimet\logic\*.java %S3%\src\provimet\db\*.java %S3%\src\provimet\app\*.java %S3%\src\provimet\gui\*.java
if errorlevel 1 (echo Kompilimi deshtoi. & pause & exit /b 1)
copy /y %S3%\src\provimet\db\schema.sql build\classes\provimet\db\ >nul
copy /y %S3%\src\provimet\gui\theme.css build\classes\provimet\gui\ >nul
xcopy /y /q /i %S3%\src\provimet\gui\fonts build\classes\provimet\gui\fonts >nul
jar --create --file build\provimet.jar -C build\classes .
if errorlevel 1 (echo Krijimi i JAR-it deshtoi. & pause & exit /b 1)
copy /y build\provimet.jar %S1%\lib\ >nul || (echo Mbyll serverin dhe klientet, pastaj provo perseri. & pause & exit /b 1)
copy /y build\provimet.jar %S2%\lib\ >nul || (echo Mbyll serverin dhe klientet, pastaj provo perseri. & pause & exit /b 1)
copy /y build\provimet.jar %S3%\lib\ >nul || (echo Mbyll serverin dhe klientet, pastaj provo perseri. & pause & exit /b 1)
rmdir /s /q build
echo U ndertua: provimet.jar u kopjua ne lib te secilit student.
pause
