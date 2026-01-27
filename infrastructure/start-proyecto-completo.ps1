# ============================================
# Start Complete Project Infrastructure
# ============================================
# Inicia toda la infraestructura Y microservicios
# del proyecto EspeArqSoftware en un solo comando

Write-Host "=====================================" -ForegroundColor Cyan
Write-Host " Proyecto EspeArqSoftware - Start All" -ForegroundColor Cyan
Write-Host "=====================================" -ForegroundColor Cyan
Write-Host ""

$scriptPath = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $scriptPath

Write-Host "► Iniciando infraestructura y microservicios..." -ForegroundColor Yellow
docker-compose up -d

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "✓ Todos los servicios iniciados correctamente" -ForegroundColor Green
    Write-Host ""
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host " Servicios de Infraestructura" -ForegroundColor Cyan
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host "PostgreSQL:        http://localhost:5432" -ForegroundColor White
    Write-Host "MongoDB:           http://localhost:27017" -ForegroundColor White
    Write-Host "Redis:             http://localhost:6379" -ForegroundColor White
    Write-Host "RabbitMQ:          http://localhost:15672 (admin/admin123)" -ForegroundColor White
    Write-Host "MinIO Console:     http://localhost:9001 (minioadmin/minioadmin123)" -ForegroundColor White
    Write-Host "Keycloak:          http://localhost:18080 (admin/admin123)" -ForegroundColor White
    Write-Host ""
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host " Microservicios" -ForegroundColor Cyan
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host "Core API:          http://localhost:8081" -ForegroundColor White
    Write-Host "Metadata Extractor: http://localhost:8082" -ForegroundColor White
    Write-Host "Hash Generator:    http://localhost:8083" -ForegroundColor White
    Write-Host "Encryptor:         http://localhost:8084" -ForegroundColor White
    Write-Host "MinIO Uploader:    http://localhost:8085" -ForegroundColor White
    Write-Host ""
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host " Aplicación Frontend" -ForegroundColor Cyan
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host "Frontend Web:      http://localhost:3000" -ForegroundColor White
    Write-Host ""
    Write-Host "► Esperando inicialización (60s)..." -ForegroundColor Yellow
    Start-Sleep -Seconds 60
    
    Write-Host ""
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host " Estado de los Servicios" -ForegroundColor Cyan
    Write-Host "=====================================" -ForegroundColor Cyan
    docker ps --format "table {{.Names}}\t{{.Status}}" | Select-String "service|db|cache|storage|message|identity|NAMES"
    
    Write-Host ""
    Write-Host "✓ Proyecto listo para usar" -ForegroundColor Green
    Write-Host ""
} else {
    Write-Host ""
    Write-Host "✗ Error al iniciar los servicios" -ForegroundColor Red
    Write-Host "  Verifica los logs con: docker-compose logs" -ForegroundColor Yellow
    exit 1
}
