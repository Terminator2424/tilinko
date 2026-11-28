# Lo llama Iniciar_Tilinko.bat. Prepara el modo celular (HTTPS) y arranca la app.
Set-Location $PSScriptRoot
$java = Join-Path $PSScriptRoot 'runtime\bin\java.exe'
$keytool = Join-Path $PSScriptRoot 'runtime\bin\keytool.exe'
if (-not (Test-Path $java)) { $java = 'java'; $keytool = 'keytool' }

$ip = (Get-NetIPAddress -AddressFamily IPv4 |
  Where-Object { $_.IPAddress -match '^(192\.168|10\.|172\.(1[6-9]|2[0-9]|3[01]))\.' -and $_.InterfaceAlias -notmatch 'vEthernet|VirtualBox|VMware|Loopback|Bluetooth|WSL' } |
  Sort-Object { if ($_.InterfaceAlias -match 'Wi-?Fi|WLAN|Inal') { 0 } else { 1 } } |
  Select-Object -First 1).IPAddress

$url = 'http://localhost:8080'
$puerto = 8080
if ($ip) {
  New-Item -ItemType Directory -Force certs | Out-Null; if (-not (Test-Path certs\pass.txt)) { Remove-Item certs\lan.p12 -ErrorAction SilentlyContinue; [guid]::NewGuid().ToString("N") | Set-Content certs\pass.txt }; $clave = "$(Get-Content certs\pass.txt)".Trim()
  $p12 = Join-Path $PSScriptRoot 'certs\lan.p12'
  $ipFile = 'certs\ip.txt'
  if (-not (Test-Path $p12) -or -not (Test-Path $ipFile) -or "$(Get-Content $ipFile)".Trim() -ne $ip) {
    Remove-Item $p12 -ErrorAction SilentlyContinue
    try {
      & $keytool -genkeypair -alias facturadian -keyalg RSA -keysize 2048 -validity 365 -storetype PKCS12 -keystore $p12 -storepass $clave -keypass $clave -dname 'CN=Tilinko' -ext "SAN=dns:localhost,ip:127.0.0.1,ip:$ip"
    } catch { Write-Warning 'No se encontro keytool.' }
    if (Test-Path $p12) { Set-Content $ipFile $ip }
  }
  if (Test-Path $p12) {
    $env:QUARKUS_HTTP_HOST = '0.0.0.0'
    $env:QUARKUS_HTTP_SSL_PORT = '8443'
    $env:QUARKUS_HTTP_INSECURE_REQUESTS = 'redirect'
    $env:QUARKUS_HTTP_SSL_CERTIFICATE_KEY_STORE_FILE = $p12
    $env:QUARKUS_HTTP_SSL_CERTIFICATE_KEY_STORE_PASSWORD = $clave
    $env:APP_LAN_IP = $ip
    $url = 'https://localhost:8443'
    $puerto = 8443

    # Permiso del firewall para el celular (Windows pide confirmacion una sola vez)
    if (-not (Get-NetFirewallRule -DisplayName 'FacturaDIAN 8443' -ErrorAction SilentlyContinue)) {
      Write-Host 'Para usar el celular, acepte la ventana de permiso de Windows.'
      try {
        Start-Process powershell -Verb RunAs -Wait -ArgumentList '-NoProfile -Command "New-NetFirewallRule -DisplayName ''FacturaDIAN 8443'' -Direction Inbound -Protocol TCP -LocalPort 8443 -Action Allow -Profile Private"'
      } catch { Write-Warning 'Sin permiso: el celular no podra conectarse.' }
    }
  }
}
if ($puerto -eq 8443) {
  Write-Host ''
  Write-Host "PARA CONECTAR OTRA CAJA, escriba en su navegador:  https://${ip}:8443" -ForegroundColor Green
  Write-Host ''
  if (Get-NetConnectionProfile | Where-Object NetworkCategory -eq 'Public') {
    Write-Warning 'Hay una red marcada como PUBLICA: las otras cajas y el celular podrian no conectar.'
    Write-Warning 'Si es la red propia de la tienda: Configuracion > Red e Internet > su red > Red privada.'
  }
}
if ($puerto -eq 8080) { Write-Warning 'Modo solo computador: el celular no esta disponible.' }

# Abre el navegador cuando la app responda
Start-Job -ArgumentList $url, $puerto {
  param($url, $puerto)
  for ($i = 0; $i -lt 90; $i++) {
    try { (New-Object Net.Sockets.TcpClient('127.0.0.1', $puerto)).Close(); Start-Process $url; break } catch { Start-Sleep 1 }
  }
} | Out-Null

& .\Respaldo.ps1
& $java -jar app\quarkus-run.jar

