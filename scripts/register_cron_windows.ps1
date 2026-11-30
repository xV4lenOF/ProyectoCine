# Registra un Cron Job diario (Windows Task Scheduler) para respaldo automático de cinee_db a las 02:00 AM
$TaskName = "Cinee_MySQL_Daily_Backup"
$ScriptPath = (Resolve-Path "$PSScriptRoot\backup_mysql.ps1").Path

$Action = New-ScheduledTaskAction -Execute "powershell.exe" -Argument "-NoProfile -ExecutionPolicy Bypass -File `"$ScriptPath`""
$Trigger = New-ScheduledTaskTrigger -Daily -At 2:00am
$Settings = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -StartWhenAvailable

Register-ScheduledTask -TaskName $TaskName -Action $Action -Trigger $Trigger -Settings $Settings -Description "Respaldo diario automatizado de la base de datos cinee_db" -Force
Write-Host "[CRON] Tarea programada '$TaskName' registrada exitosamente para las 02:00 AM."
