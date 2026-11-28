$db = "$env:USERPROFILE\FacturaDIAN\datos\facturadian.mv.db"
$dir = Join-Path ([Environment]::GetFolderPath('MyDocuments')) 'RespaldosFacturaDIAN'
try { (New-Object Net.Sockets.TcpClient('127.0.0.1', 8080)).Close(); Write-Host 'Primero cierre FacturaDIAN.'; return } catch {}
$copias = @(Get-ChildItem $dir -Filter facturadian_*.mv.db -ErrorAction SilentlyContinue | Sort-Object Name -Descending)
if ($copias.Count -eq 0) { Write-Host 'No hay copias.'; return }
for ($i = 0; $i -lt $copias.Count; $i++) { Write-Host "$($i+1). $($copias[$i].LastWriteTime)  $($copias[$i].Name)" }
$n = (Read-Host 'Numero de la copia a restaurar (Enter para salir)') -as [int]
if (-not $n -or $n -lt 1 -or $n -gt $copias.Count) { return }
if (Test-Path $db) { Copy-Item $db (Join-Path $dir ("antes_de_restaurar_{0:yyyyMMdd_HHmmss}.mv.db" -f (Get-Date))) -ErrorAction Stop }
New-Item -ItemType Directory -Force (Split-Path $db) | Out-Null
Copy-Item $copias[$n-1].FullName $db -Force -ErrorAction Stop
Write-Host 'Listo. Abra FacturaDIAN.'
