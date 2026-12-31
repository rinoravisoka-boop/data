@echo off
rem Ekzekutohet nje here, me "Run as administrator", vetem ne laptopin e serverit.
net session >nul 2>nul || (echo Kliko me te djathten mbi kete skedar dhe zgjidh "Run as administrator". & pause & exit /b 1)
netsh advfirewall firewall delete rule name="Provimet TCP 5050" >nul 2>nul
netsh advfirewall firewall add rule name="Provimet TCP 5050" dir=in action=allow protocol=TCP localport=5050 remoteip=localsubnet
pause
