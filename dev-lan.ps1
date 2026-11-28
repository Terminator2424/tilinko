# Arranca FacturaDIAN accesible desde el celular por HTTPS (misma red Wi-Fi).
# Uso: powershell -ExecutionPolicy Bypass -File .\dev-lan.ps1            (detecta la IP sola)
#      powershell -ExecutionPolicy Bypass -File .\dev-lan.ps1 -Ip 192.168.1.20
param([string]$Ip)
Set-Location $PSScriptRoot

if ($Ip) { $ip = $Ip } else {
  $cands = Get-NetIPAddress -AddressFamily IPv4 |
    Where-Object { $_.IPAddress -match '^(192\.168|10\.|172\.(1[6-9]|2[0-9]|3[01]))\.' -and $_.InterfaceAlias -notmatch 'vEthernet|VirtualBox|VMware|Loopback|Bluetooth|WSL' }
  $ip = ($cands | Sort-Object { if ($_.InterfaceAlias -match 'Wi-?Fi|WLAN|Inal') { 0 } else { 1 } } | Select-Object -First 1).IPAddress
}
if (-not $ip) { throw 'No encontre tu IP de red local. Conectate al Wi-Fi o usa -Ip.' }

New-Item -ItemType Directory -Force certs | Out-Null
$p12 = 'certs\lan.p12'
$ipFile = 'certs\ip.txt'
$needCert = (-not (Test-Path $p12)) -or (-not (Test-Path $ipFile)) -or ((Get-Content $ipFile -Raw).Trim() -ne $ip)
if ($needCert) {
  Remove-Item $p12 -ErrorAction SilentlyContinue
  keytool -genkeypair -alias facturadian -keyalg RSA -keysize 2048 -validity 365 -storetype PKCS12 `
    -keystore $p12 -storepass changeit -keypass changeit -dname 'CN=FacturaDIAN' `
    -ext "SAN=dns:localhost,ip:127.0.0.1,ip:$ip"
  if ($LASTEXITCODE -ne 0) { throw 'keytool fallo. Verifica que Java 17 este en el PATH.' }
  Set-Content $ipFile $ip
}

$env:QUARKUS_HTTP_HOST = '0.0.0.0'
$env:QUARKUS_HTTP_SSL_PORT = '8443'
$env:QUARKUS_HTTP_INSECURE_REQUESTS = 'redirect'
$env:QUARKUS_HTTP_SSL_CERTIFICATE_KEY_STORE_FILE = (Resolve-Path $p12).Path
$env:QUARKUS_HTTP_SSL_CERTIFICATE_KEY_STORE_PASSWORD = 'changeit'
$env:APP_LAN_IP = $ip
Remove-Item Env:APP_PUBLIC_BASE_URL -ErrorAction SilentlyContinue

if (-not (Get-NetFirewallRule -DisplayName 'FacturaDIAN 8443' -ErrorAction SilentlyContinue)) {
  Write-Warning 'Falta la regla de firewall. En PowerShell como administrador: New-NetFirewallRule -DisplayName "FacturaDIAN 8443" -Direction Inbound -Protocol TCP -LocalPort 8443 -Action Allow -Profile Private'
}

Write-Host ''
Write-Host 'En el PC:      https://localhost:8443'
Write-Host "Celular:       entra a Productos > Registrar producto (o Nueva factura) y pulsa 'Conectar celular'; escanea el QR."
Write-Host "IP detectada:  $ip   (el certificado incluye esta IP)"
Write-Host 'Usalo solo en una red de confianza y cambia ADMIN_PASSWORD en .env.'
Write-Host ''

.\mvnw.cmd quarkus:dev