@echo off
setlocal
title FacturaDIAN - NO CIERRE ESTA VENTANA
cd /d "%~dp0"
powershell -NoProfile -Command "try{(New-Object Net.Sockets.TcpClient('127.0.0.1',8080)).Close();exit 0}catch{exit 1}"
if not errorlevel 1 (
  start "" "http://localhost:8080"
  exit /b 0
)
if not exist "app\quarkus-run.jar" goto sinapp
if not exist ".env" if exist "%USERPROFILE%\FacturaDIAN\.env" copy "%USERPROFILE%\FacturaDIAN\.env" ".env" >nul
if not exist ".env" copy ".env.example" ".env" >nul
findstr /r /c:"^ADMIN_PASSWORD=." ".env" >nul
if errorlevel 1 (
  echo Primera vez: escriba su clave en ADMIN_PASSWORD, guarde y cierre el Bloc de notas.
  start /wait notepad ".env"
)
findstr /r /c:"^ADMIN_PASSWORD=." ".env" >nul
if errorlevel 1 goto sinclave
if not exist "%USERPROFILE%\FacturaDIAN" mkdir "%USERPROFILE%\FacturaDIAN"
copy /y ".env" "%USERPROFILE%\FacturaDIAN\.env" >nul
echo Abriendo FacturaDIAN. El navegador se abrira solo...
echo Para apagar el programa, cierre esta ventana.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0Iniciar.ps1"
echo.
echo FacturaDIAN se detuvo. Tome una foto de esta ventana y envie la a soporte.
pause
exit /b 1

:sinapp
echo Falta la carpeta "app". Descomprima TODO el ZIP antes de abrir este archivo.
pause
exit /b 1

:sinclave
echo Falta la clave. Lea LEEME_PRIMERO.txt.
pause
exit /b 1
