# ============================================
# Build and Start Complete Project
# ============================================
# Compila todos los servicios y luego levanta
# toda la infraestructura con Docker

Write-Host "=====================================" -ForegroundColor Cyan
Write-Host " Build & Start - Proyecto Completo" -ForegroundColor Cyan
Write-Host "=====================================" -ForegroundColor Cyan
Write-Host ""

$ErrorActionPreference = "Continue"
$scriptPath = Split-Path -Parent $MyInvocation.MyCommand.Path
$projectRoot = Split-Path -Parent $scriptPath

Write-Host "► Paso 1: Compilando microservicios..." -ForegroundColor Yellow
Write-Host ""

# Ejecutar build-all-services.ps1
& "$projectRoot\build-all-services.ps1"

if ($LASTEXITCODE -ne 0) {
    Write-Host ""
    Write-Host "✗ Error en la compilación. No se puede continuar." -ForegroundColor Red
    Write-Host ""
    exit 1
}

Write-Host ""
Write-Host "► Paso 2: Iniciando infraestructura y servicios..." -ForegroundColor Yellow
Write-Host ""

Set-Location $scriptPath

# Ejecutar start-proyecto-completo.ps1
& ".\start-proyecto-completo.ps1"

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host " ¡Proyecto iniciado exitosamente!" -ForegroundColor Green
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host ""
    Write-Host "Recuerda iniciar el frontend:" -ForegroundColor Yellow
    Write-Host "  cd frontend" -ForegroundColor White
    Write-Host "  npm run dev" -ForegroundColor White
    Write-Host ""
    exit 0
} else {
    Write-Host ""
    Write-Host "✗ Error al iniciar los servicios" -ForegroundColor Red
    Write-Host ""
    exit 1
}
