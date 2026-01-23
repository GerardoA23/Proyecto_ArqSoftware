# Script para iniciar todos los microservicios
Write-Host ""
Write-Host "======================================================" -ForegroundColor Cyan
Write-Host "  Iniciando Microservicios - Proyecto EspeArqSoftware" -ForegroundColor Cyan
Write-Host "======================================================" -ForegroundColor Cyan
Write-Host ""

$projectPath = "D:\Universidad\Especialización\Arquitectura de Software\Proyecto\Proyecto.EspeArqSoftware"

# Verificar que Docker esté corriendo
Write-Host "1. Verificando Docker..." -ForegroundColor Yellow
docker ps 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host "   ❌ Docker no está corriendo. Iniciando contenedores..." -ForegroundColor Red
    Set-Location "$projectPath\infrastructure"
    docker-compose up -d
    Write-Host "   ✓ Contenedores iniciados" -ForegroundColor Green
    Write-Host "   Esperando 10 segundos..." -ForegroundColor Yellow
    Start-Sleep -Seconds 10
} else {
    Write-Host "   ✓ Docker está corriendo" -ForegroundColor Green
}

Write-Host ""
Write-Host "2. Iniciando Eureka Server (Service Discovery)..." -ForegroundColor Yellow
Write-Host "   Puerto: 8761" -ForegroundColor Gray
Start-Process pwsh -ArgumentList "-NoExit", "-Command", "cd '$projectPath\eureka-server'; Write-Host 'Eureka Server - Puerto 8761' -ForegroundColor Cyan; mvn spring-boot:run"
Write-Host "   ✓ Eureka Server iniciándose..." -ForegroundColor Green
Write-Host "   Esperando 30 segundos para que Eureka esté listo..." -ForegroundColor Yellow
Start-Sleep -Seconds 30

Write-Host ""
Write-Host "3. Iniciando API Gateway..." -ForegroundColor Yellow
Write-Host "   Puerto: 8080" -ForegroundColor Gray
Start-Process pwsh -ArgumentList "-NoExit", "-Command", "cd '$projectPath\api-gateway'; Write-Host 'API Gateway - Puerto 8080' -ForegroundColor Cyan; mvn spring-boot:run"
Write-Host "   ✓ API Gateway iniciándose..." -ForegroundColor Green
Write-Host "   Esperando 20 segundos..." -ForegroundColor Yellow
Start-Sleep -Seconds 20

Write-Host ""
Write-Host "4. Iniciando Core API..." -ForegroundColor Yellow
Write-Host "   Puerto: 8081" -ForegroundColor Gray
Start-Process pwsh -ArgumentList "-NoExit", "-Command", "cd '$projectPath\core-api'; Write-Host 'Core API - Puerto 8081' -ForegroundColor Cyan; mvn spring-boot:run"
Write-Host "   ✓ Core API iniciándose..." -ForegroundColor Green

Write-Host ""
Write-Host "======================================================" -ForegroundColor Cyan
Write-Host "  ✓ Todos los servicios están iniciándose" -ForegroundColor Green
Write-Host "======================================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "URLs de los servicios:" -ForegroundColor Yellow
Write-Host "  - Eureka Dashboard: http://localhost:8761" -ForegroundColor White
Write-Host "  - API Gateway:      http://localhost:8080" -ForegroundColor White
Write-Host "  - Core API:         http://localhost:8081" -ForegroundColor White
Write-Host "  - MinIO Console:    http://localhost:9001 (minioadmin/minioadmin123)" -ForegroundColor White
Write-Host ""
Write-Host "Esperando 20 segundos más para verificación final..." -ForegroundColor Yellow
Start-Sleep -Seconds 20

Write-Host ""
Write-Host "Verificando servicios..." -ForegroundColor Yellow
try {
    $health = Invoke-RestMethod -Uri "http://localhost:8081/actuator/health" -TimeoutSec 5
    Write-Host "  ✓ Core API: $($health.status)" -ForegroundColor Green
} catch {
    Write-Host "  ⚠ Core API: Aún iniciando..." -ForegroundColor Yellow
}

try {
    Invoke-WebRequest -Uri "http://localhost:8080/actuator/health" -UseBasicParsing -TimeoutSec 5 | Out-Null
    Write-Host "  ✓ API Gateway: UP" -ForegroundColor Green
} catch {
    Write-Host "  ⚠ API Gateway: Aún iniciando..." -ForegroundColor Yellow
}

try {
    Invoke-WebRequest -Uri "http://localhost:8761" -UseBasicParsing -TimeoutSec 5 | Out-Null
    Write-Host "  ✓ Eureka Server: UP" -ForegroundColor Green
} catch {
    Write-Host "  ⚠ Eureka Server: Aún iniciando..." -ForegroundColor Yellow
}

Write-Host ""
Write-Host "======================================================" -ForegroundColor Cyan
Write-Host "Para detener todos los servicios, cierra las ventanas" -ForegroundColor Yellow
Write-Host "o presiona Ctrl+C en cada terminal" -ForegroundColor Yellow
Write-Host "======================================================" -ForegroundColor Cyan
Write-Host ""
