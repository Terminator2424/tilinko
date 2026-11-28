@echo off
rem Para el desarrollador: ejecutar en la raiz del proyecto
cd /d "%~dp0"
call mvnw.cmd clean package
if errorlevel 1 goto error
set "P=target\paquete\FacturaDIAN"
mkdir "%P%\app"
xcopy "target\quarkus-app" "%P%\app" /e /i /q /y >nul
if errorlevel 1 goto error
for %%f in (Iniciar_FacturaDIAN.bat Iniciar.ps1 Respaldo.ps1 Restaurar.ps1 Restaurar.bat LEEME_PRIMERO.txt .env.example) do (
  copy "%%f" "%P%\" >nul
  if errorlevel 1 goto error
)
for /f "tokens=2 delims==" %%j in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr "java.home"') do set "JH=%%j"
"%JH:~1%\bin\jlink.exe" --add-modules ALL-MODULE-PATH --strip-debug --no-header-files --no-man-pages --output "%P%\runtime"
if errorlevel 1 goto error
powershell -NoProfile -Command "Compress-Archive -Path '%P%' -DestinationPath 'target\FacturaDIAN.zip' -Force"
if errorlevel 1 goto error
echo Listo: target\FacturaDIAN.zip
pause
exit /b 0
:error
echo Fallo la creacion del paquete. Revise el mensaje de arriba.
pause
exit /b 1

