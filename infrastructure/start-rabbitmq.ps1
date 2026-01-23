# Script para iniciar RabbitMQ con Docker
# Proyecto EspeArqSoftware - WebSocket File Upload System

Write-Host "======================================" -ForegroundColor Cyan
Write-Host "  RabbitMQ Setup - EspeArqSoftware   " -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan
Write-Host ""

# Verificar si Docker está corriendo
Write-Host "Verificando Docker..." -ForegroundColor Yellow
$dockerRunning = docker info 2>&1
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Docker no está corriendo. Por favor inicia Docker Desktop." -ForegroundColor Red
    exit 1
}
Write-Host "✓ Docker está corriendo" -ForegroundColor Green

# Verificar si el contenedor RabbitMQ ya existe
Write-Host ""
Write-Host "Verificando contenedor RabbitMQ..." -ForegroundColor Yellow
$containerExists = docker ps -a --filter "name=espearq-rabbitmq" --format "{{.Names}}"

if ($containerExists -eq "espearq-rabbitmq") {
    Write-Host "Contenedor RabbitMQ encontrado" -ForegroundColor Green
    
    # Verificar si está corriendo
    $containerRunning = docker ps --filter "name=espearq-rabbitmq" --format "{{.Names}}"
    
    if ($containerRunning -eq "espearq-rabbitmq") {
        Write-Host "✓ RabbitMQ ya está corriendo" -ForegroundColor Green
        Write-Host ""
        Write-Host "Para detenerlo: docker stop espearq-rabbitmq" -ForegroundColor Cyan
        Write-Host "Para reiniciarlo: docker restart espearq-rabbitmq" -ForegroundColor Cyan
    } else {
        Write-Host "Iniciando contenedor existente..." -ForegroundColor Yellow
        docker start espearq-rabbitmq
        if ($LASTEXITCODE -eq 0) {
            Write-Host "✓ RabbitMQ iniciado correctamente" -ForegroundColor Green
        } else {
            Write-Host "ERROR: No se pudo iniciar RabbitMQ" -ForegroundColor Red
            exit 1
        }
    }
} else {
    Write-Host "Creando nuevo contenedor RabbitMQ..." -ForegroundColor Yellow
    
    docker run -d `
        --name espearq-rabbitmq `
        -p 5672:5672 `
        -p 15672:15672 `
        -e RABBITMQ_DEFAULT_USER=guest `
        -e RABBITMQ_DEFAULT_PASS=guest `
        --restart unless-stopped `
        rabbitmq:3-management
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "✓ RabbitMQ creado e iniciado correctamente" -ForegroundColor Green
        Write-Host ""
        Write-Host "Esperando que RabbitMQ esté listo..." -ForegroundColor Yellow
        Start-Sleep -Seconds 10
    } else {
        Write-Host "ERROR: No se pudo crear el contenedor RabbitMQ" -ForegroundColor Red
        exit 1
    }
}

Write-Host ""
Write-Host "======================================" -ForegroundColor Cyan
Write-Host "  RabbitMQ está listo para usar      " -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Información de conexión:" -ForegroundColor Yellow
Write-Host "  • AMQP Port: 5672" -ForegroundColor White
Write-Host "  • Management UI: http://localhost:15672" -ForegroundColor White
Write-Host "  • Usuario: guest" -ForegroundColor White
Write-Host "  • Contraseña: guest" -ForegroundColor White
Write-Host ""
Write-Host "Abriendo Management Console..." -ForegroundColor Yellow
Start-Process "http://localhost:15672"

Write-Host ""
Write-Host "Verificando estado del contenedor..." -ForegroundColor Yellow
docker ps --filter "name=espearq-rabbitmq" --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"

Write-Host ""
Write-Host "Comandos útiles:" -ForegroundColor Cyan
Write-Host "  docker logs espearq-rabbitmq          - Ver logs" -ForegroundColor White
Write-Host "  docker stop espearq-rabbitmq          - Detener" -ForegroundColor White
Write-Host "  docker start espearq-rabbitmq         - Iniciar" -ForegroundColor White
Write-Host "  docker restart espearq-rabbitmq       - Reiniciar" -ForegroundColor White
Write-Host "  docker rm -f espearq-rabbitmq         - Eliminar" -ForegroundColor White
Write-Host ""
