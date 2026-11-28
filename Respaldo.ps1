# Copia la base de datos antes de arrancar (con el programa cerrado)
$db = "$env:USERPROFILE\FacturaDIAN\datos\facturadian.mv.db"
$dir = Join-Path ([Environment]::GetFolderPath('MyDocuments')) 'RespaldosFacturaDIAN'
if (-not (Test-Path $db)) { return }
New-Item -ItemType Directory -Force $dir | Out-Null
$file = Join-Path $dir ("facturadian_{0:yyyyMMdd_HHmmss}.mv.db" -f (Get-Date))
try {
  Copy-Item $db $file -ErrorAction Stop
  Write-Host "Copia de seguridad: $file"
  Get-ChildItem $dir -Filter facturadian_*.mv.db | Sort-Object Name -Descending | Select-Object -Skip 30 | Remove-Item
} catch { Write-Warning 'NO se pudo hacer la copia de seguridad.' }
