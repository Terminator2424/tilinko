@echo off
setlocal
title FacturaDIAN - NO CIERRE ESTA VENTANA
cd /d "%~dp0"

rem Si ya esta abierto, solo mostrar el navegador
call :puerto 8080
if not errorlevel 1 goto yaabierto

if not exist "app\quarkus-run.jar" goto sinapp
if not exist ".env" copy ".env.example" ".env" >nul
if not exist ".env" goto sinenv
findstr /r /c:"^ADMIN_PASSWORD=." ".env" >nul
if errorlevel 1 (
  echo Primera vez: escriba su clave en ADMIN_PASSWORD, guarde y cierre el Bloc de notas.
  start /wait notepad ".env"
)
findstr /r /c:"^ADMIN_PASSWORD=." ".env" >nul
if errorlevel 1 goto sinenv

rem Java incluido en la carpeta runtime, o el instalado en el PC
set "JAVA=%~dp0runtime\bin\java.exe"
if not exist "%JAVA%" set "JAVA=java"
"%JAVA%" -version >nul 2>&1
if errorlevel 1 goto sinjava

echo [1/2] Revisando la base de datos...
call :puerto 3306
if not errorlevel 1 goto arrancar
if not exist "C:\xampp\mysql_start.bat" goto sinmysql
echo       Encendiendo MySQL de XAMPP...
start "MySQL de FacturaDIAN - no cerrar" /min cmd /c "cd /d C:\xampp && mysql_start.bat"
set /a intentos=0

:esperar
timeout /t 2 /nobreak >nul
call :puerto 3306
if not errorlevel 1 goto arrancar
set /a intentos+=1
if %intentos% LSS 20 goto esperar
goto sinmysql

:arrancar
echo [2/2] Abriendo FacturaDIAN. El navegador se abrira solo...
echo       Para apagar el programa, cierre esta ventana.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0Iniciar.ps1"
echo.
echo FacturaDIAN se detuvo. Tome una foto de esta ventana y envie la a soporte.
pause
exit /b 1

:yaabierto
start "" "http://localhost:8080"
rem Si usa HTTPS, el puerto 8080 redirige solo al 8443
exit /b 0

:sinapp
echo Falta la carpeta "app". Descomprima TODO el ZIP antes de abrir este archivo.
pause
exit /b 1

:sinenv
echo Falta la configuracion. Lea el archivo LEEME_PRIMERO.txt, paso 2.
pause
exit /b 1

:sinjava
echo No se encontro Java. Lea el archivo LEEME_PRIMERO.txt, paso 1.
pause
exit /b 1

:sinmysql
echo No se pudo encender la base de datos.
echo 1. Abra "XAMPP Control Panel".
echo 2. Pulse "Start" en la fila MySQL y espere a que quede en verde.
echo 3. Vuelva a abrir este archivo.
pause
exit /b 1

:puerto
powershell -NoProfile -Command "try{(New-Object Net.Sockets.TcpClient('127.0.0.1',%1)).Close();exit 0}catch{exit 1}"
exit /b %errorlevel%
