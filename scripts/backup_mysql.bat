@echo off
powershell -ExecutionPolicy Bypass -File "%~dp0backup_mysql.ps1"
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Fallo el backup de MySQL.
    exit /b %ERRORLEVEL%
)
echo [OK] Backup completado correctamente.
