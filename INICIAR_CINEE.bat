@echo off
cd /d "%~dp0"

set "MYSQL_ROOT=C:\Users\Val\AppData\Local\Programs\mysql-8.0.40-winx64"
if exist "%MYSQL_ROOT%\bin\mysqld.exe" (
    netstat -an | findstr ":3306 " | findstr "LISTENING" >nul
    if errorlevel 1 (
        echo Iniciando servidor MySQL 8.0 en segundo plano...
        start "" /B "%MYSQL_ROOT%\bin\mysqld.exe" --basedir="%MYSQL_ROOT%" --datadir="%MYSQL_ROOT%\data" --port=3306
        timeout /t 3 /nobreak >nul
    )
)

set "JAVA_EXE=java"
if exist "C:\Users\Val\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.21.1+2\bin\java.exe" (
    set "JAVA_EXE=C:\Users\Val\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.21.1+2\bin\java.exe"
)

if not exist "target\cinee-unified-1.0.0.jar" (
    echo No se encontro target\cinee-unified-1.0.0.jar. Ejecutando build_and_run.bat...
    call scripts\build_and_run.bat
    exit /b %ERRORLEVEL%
)

echo Iniciando Cinee Unified Platform (Desktop + Web http://localhost:8080)...
"%JAVA_EXE%" -Xms64m -Xmx256m -jar target\cinee-unified-1.0.0.jar --mode=all
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] No se pudo iniciar la aplicacion (codigo %ERRORLEVEL%).
    pause
)
