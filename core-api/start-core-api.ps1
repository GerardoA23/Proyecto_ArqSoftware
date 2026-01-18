# Script para iniciar Core API
Write-Host "==================================" -ForegroundColor Cyan
Write-Host "   Iniciando Core API Service" -ForegroundColor Cyan
Write-Host "==================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Puerto: 8081" -ForegroundColor Green
Write-Host "Eureka: http://localhost:8761" -ForegroundColor Green
Write-Host ""
Write-Host "Presiona Ctrl+C para detener el servicio" -ForegroundColor Yellow
Write-Host ""

Set-Location "D:\Universidad\Especialización\Arquitectura de Software\Proyecto\Proyecto.EspeArqSoftware\core-api"

mvn spring-boot:run
