# ============================================
# Stop Complete Project Infrastructure
# ============================================
# Detiene toda la infraestructura Y microservicios
# del proyecto EspeArqSoftware

Write-Host "=====================================" -ForegroundColor Cyan
Write-Host " Proyecto EspeArqSoftware - Stop All" -ForegroundColor Cyan
Write-Host "=====================================" -ForegroundColor Cyan
Write-Host ""

$scriptPath = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $scriptPath

Write-Host "► Deteniendo todos los servicios..." -ForegroundColor Yellow
docker-compose down

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "✓ Todos los servicios detenidos correctamente" -ForegroundColor Green
    Write-Host ""
} else {
    Write-Host ""
    Write-Host "✗ Error al detener los servicios" -ForegroundColor Red
    exit 1
}
