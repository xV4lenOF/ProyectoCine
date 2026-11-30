# Script automatizado de Backup de MySQL para Cinee Unified
param(
    [string]$Database = "cinee_db",
    [string]$DbUser = "cinee_app",
    [string]$DbPassword = $env:CINEE_DB_PASSWORD,
    [string]$BackupDir = "$PSScriptRoot\..\backups",
    [int]$RetainDays = 7
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null

$Timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
$SqlFile = Join-Path $BackupDir "${Database}_${Timestamp}.sql"
$ZipFile = Join-Path $BackupDir "${Database}_${Timestamp}.zip"

Write-Host "[BACKUP] Iniciando respaldo de '$Database' en $SqlFile..."

$mysqldump = Get-Command mysqldump -ErrorAction SilentlyContinue
if (-not $mysqldump) {
    $candidates = Get-ChildItem "C:\Users\Val\AppData\Local\Programs\mysql-*\bin\mysqldump.exe","C:\Program Files\MySQL\MySQL Server*\bin\mysqldump.exe" -ErrorAction SilentlyContinue
    if ($candidates) { $mysqldump = $candidates[0].FullName }
} else {
    $mysqldump = $mysqldump.Source
}

if (-not $mysqldump) {
    throw "No se encontró mysqldump.exe. Agrega MySQL bin al PATH."
}

$args = @("-u", $DbUser, "--single-transaction", "--routines", "--triggers", $Database, "--result-file=$SqlFile")
if ($DbPassword) {
    $env:MYSQL_PWD = $DbPassword
}

& $mysqldump @args
$env:MYSQL_PWD = $null

Compress-Archive -Path $SqlFile -DestinationPath $ZipFile -Force
Remove-Item $SqlFile -Force

# Política de retención: eliminar backups antiguos
$cutoff = (Get-Date).AddDays(-$RetainDays)
Get-ChildItem -Path $BackupDir -Filter "*.zip" | Where-Object { $_.LastWriteTime -lt $cutoff } | Remove-Item -Force

Write-Host "[BACKUP] Respaldo completado: $ZipFile"
