$cfg = @{ DB_USER = 'root'; DB_PASSWORD = '' }
Get-Content .env | Where-Object { $_ -match '^(DB_USER|DB_PASSWORD)=' } | ForEach-Object { $k,$v = $_ -split '=',2; $cfg[$k] = $v.Trim() }
$dump = 'C:\xampp\mysql\bin\mysqldump.exe'
$dir = Join-Path ([Environment]::GetFolderPath('MyDocuments')) 'RespaldosFacturaDIAN'
New-Item -ItemType Directory -Force $dir | Out-Null
$file = Join-Path $dir ("facturadian_{0:yyyyMMdd_HHmmss}.sql" -f (Get-Date))
$env:MYSQL_PWD = $cfg.DB_PASSWORD
& $dump -h 127.0.0.1 -u $cfg.DB_USER --single-transaction --databases facturadian "--result-file=$file"
if ($LASTEXITCODE -eq 0) {
  Write-Host "Copia de seguridad: $file"
  Get-ChildItem $dir -Filter facturadian_*.sql | Sort-Object Name -Descending | Select-Object -Skip 30 | Remove-Item
} else {
  Remove-Item $file -ErrorAction SilentlyContinue
  Write-Warning 'NO se pudo hacer la copia de seguridad.'
}
Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
