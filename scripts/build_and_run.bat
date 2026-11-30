@echo off
cd /d "%~dp0.."

if exist "C:\Users\Val\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.21.1+2\bin\java.exe" (
    set "JAVA_HOME=C:\Users\Val\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.21.1+2"
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)
if exist "C:\Users\Val\AppData\Local\Programs\apache-maven-3.9.9\bin\mvn.cmd" (
    set "PATH=C:\Users\Val\AppData\Local\Programs\apache-maven-3.9.9\bin;%PATH%"
)

echo [1/2] Compilando y ejecutando pruebas con Maven...
call mvn clean package
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Fallo la compilacion o las pruebas.
    pause
    exit /b %ERRORLEVEL%
)
echo [2/2] Iniciando Cinee Unified Platform (modo unificado)...
"%JAVA_HOME%\bin\java.exe" -Xms64m -Xmx256m -jar target\cinee-unified-1.0.0.jar --mode=all
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] La aplicacion termino con codigo %ERRORLEVEL%.
    pause
)
