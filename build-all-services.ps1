Que signi# ============================================
# Build All Microservices
# ============================================
# Compila todos los microservicios del proyecto
# para generar los JARs necesarios para Docker

Write-Host "=====================================" -ForegroundColor Cyan
Write-Host " Compilando Microservicios" -ForegroundColor Cyan
Write-Host "=====================================" -ForegroundColor Cyan
Write-Host ""

$ErrorActionPreference = "Stop"
$scriptPath = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $scriptPath

# Lista de servicios a compilar
$services = @(
    "core-api",
    "metadata-extractor-service",
    "hash-generator-service",
    "encryptor-service",
    "minio-uploader-service",
    "soap-service"
)

$successful = @()
$failed = @()

foreach ($service in $services) {
    Write-Host "► Compilando $service..." -ForegroundColor Yellow
    
    $servicePath = Join-Path $scriptPath $service
    
    if (Test-Path $servicePath) {
        Set-Location $servicePath
        
        # Limpiar y compilar con Maven
        $output = mvn clean package -DskipTests 2>&1
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "  ✓ $service compilado exitosamente" -ForegroundColor Green
            $successful += $service
        } else {
            Write-Host "  ✗ Error compilando $service" -ForegroundColor Red
            $failed += $service
            # Mostrar últimas líneas del error
            $output | Select-Object -Last 10 | Write-Host -ForegroundColor Red
        }
        
        Write-Host ""
    } else {
        Write-Host "  ⚠ Directorio no encontrado: $servicePath" -ForegroundColor Yellow
        $failed += $service
        Write-Host ""
    }
    
    Set-Location $scriptPath
}

Write-Host "=====================================" -ForegroundColor Cyan
Write-Host " Resumen de Compilación" -ForegroundColor Cyan
Write-Host "=====================================" -ForegroundColor Cyan
Write-Host ""

if ($successful.Count -gt 0) {
    Write-Host "✓ Compilados exitosamente ($($successful.Count)):" -ForegroundColor Green
    foreach ($s in $successful) {
        Write-Host "  - $s" -ForegroundColor Green
    }
    Write-Host ""
}

if ($failed.Count -gt 0) {
    Write-Host "✗ Fallaron ($($failed.Count)):" -ForegroundColor Red
    foreach ($f in $failed) {
        Write-Host "  - $f" -ForegroundColor Red
    }
    Write-Host ""
}

if ($failed.Count -eq 0) {
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host " ¡Todos los servicios compilados!" -ForegroundColor Green
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host ""
    Write-Host "Ahora puedes ejecutar:" -ForegroundColor Yellow
    Write-Host "  cd infrastructure" -ForegroundColor White
    Write-Host "  .\start-proyecto-completo.ps1" -ForegroundColor White
    Write-Host ""
    exit 0
} else {
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host " Compilación incompleta" -ForegroundColor Red
    Write-Host "=====================================" -ForegroundColor Cyan
    Write-Host ""
    Write-Host "Por favor revisa los errores arriba" -ForegroundColor Yellow
    Write-Host ""
    exit 1
}
