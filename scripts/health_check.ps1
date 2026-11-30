# Script de verificación de salud y métricas de Cinee Unified
param(
    [string]$BaseUrl = "http://localhost:8080"
)

try {
    $health = Invoke-RestMethod -Uri "$BaseUrl/health" -TimeoutSec 5
    $metrics = Invoke-RestMethod -Uri "$BaseUrl/metrics" -TimeoutSec 5
    Write-Host "=== ESTADO DE SALUD CINEE ===" -ForegroundColor Cyan
    Write-Host "Estado General : $($health.status)"
    Write-Host "Base de Datos  : $($health.database)"
    Write-Host "Uptime (seg)   : $($health.uptimeSeconds)"
    Write-Host "Memoria Heap   : $($health.heapUsedMb) MB / $($health.heapMaxMb) MB ($($health.heapUsagePercent)%)"
    Write-Host "Peticiones HTTP: $($metrics.httpRequests) (Errores: $($metrics.httpErrors))"
    Write-Host "Latencia Prom. : $($metrics.avgLatencyMs) ms"
} catch {
    Write-Host "[ALERTA] No se pudo conectar con $BaseUrl/health: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
