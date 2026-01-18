# ========================================
# Script: Reiniciar Keycloak con Realm Automático
# Sistema: EspeArqSoftware
# Propósito: Reimportar configuración de Keycloak
# ========================================

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  REINICIO DE KEYCLOAK" -ForegroundColor Cyan
Write-Host "  Con Importación Automática de Realm" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

$currentDir = Get-Location
$projectRoot = Split-Path -Parent $currentDir

Write-Host "📍 Directorio actual: $currentDir" -ForegroundColor White
Write-Host ""

# ========================================
# Paso 1: Verificar que estamos en infrastructure
# ========================================
if (-not (Test-Path "docker-compose.yml")) {
    Write-Host "❌ Error: No se encontró docker-compose.yml" -ForegroundColor Red
    Write-Host "   Asegúrate de estar en la carpeta 'infrastructure'" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "   Ejecuta: cd infrastructure" -ForegroundColor Cyan
    exit 1
}

# ========================================
# Paso 2: Verificar que existe el archivo de configuración
# ========================================
$realmFile = "resources/keycloak-realm-export.json"
if (-not (Test-Path $realmFile)) {
    Write-Host "❌ Error: No se encontró $realmFile" -ForegroundColor Red
    Write-Host "   Este archivo contiene la configuración del realm" -ForegroundColor Yellow
    exit 1
}

Write-Host "✅ Archivo de configuración encontrado: $realmFile" -ForegroundColor Green
Write-Host ""

# ========================================
# Paso 3: Mostrar información
# ========================================
Write-Host "ℹ️  Información:" -ForegroundColor Cyan
Write-Host "   - Keycloak actual será detenido" -ForegroundColor White
Write-Host "   - Se eliminará el volumen de datos (reseteo completo)" -ForegroundColor White
Write-Host "   - Se iniciará Keycloak con importación automática" -ForegroundColor White
Write-Host "   - Realm: espearqsoftware-realm" -ForegroundColor White
Write-Host "   - Client: espearqsoftware-client" -ForegroundColor White
Write-Host "   - Roles: USER, ADMIN, MANAGER" -ForegroundColor White
Write-Host ""

Write-Host "⚠️  ADVERTENCIA:" -ForegroundColor Yellow
Write-Host "   - Se perderán todos los usuarios creados manualmente en Keycloak" -ForegroundColor Yellow
Write-Host "   - Los usuarios en PostgreSQL NO se verán afectados" -ForegroundColor Yellow
Write-Host ""

# ========================================
# Paso 4: Confirmar acción
# ========================================
Write-Host "¿Deseas continuar? (S/N): " -NoNewline -ForegroundColor Yellow
$respuesta = Read-Host

if ($respuesta -ne "S" -and $respuesta -ne "s") {
    Write-Host ""
    Write-Host "✅ Operación cancelada" -ForegroundColor Green
    exit 0
}

Write-Host ""
Write-Host "🚀 Iniciando proceso..." -ForegroundColor Cyan
Write-Host ""

# ========================================
# Paso 5: Detener Keycloak
# ========================================
Write-Host "🛑 Deteniendo contenedor de Keycloak..." -ForegroundColor Yellow

try {
    docker compose stop identity-keycloak 2>$null
    Write-Host "   ✅ Contenedor detenido" -ForegroundColor Green
}
catch {
    Write-Host "   ⚠️  No hay contenedor corriendo o ya estaba detenido" -ForegroundColor Yellow
}

Write-Host ""

# ========================================
# Paso 6: Eliminar contenedor
# ========================================
Write-Host "🗑️  Eliminando contenedor de Keycloak..." -ForegroundColor Yellow

try {
    docker compose rm -f identity-keycloak 2>$null
    Write-Host "   ✅ Contenedor eliminado" -ForegroundColor Green
}
catch {
    Write-Host "   ⚠️  No había contenedor para eliminar" -ForegroundColor Yellow
}

Write-Host ""

# ========================================
# Paso 7: Eliminar volumen
# ========================================
Write-Host "💾 Eliminando volumen de datos de Keycloak..." -ForegroundColor Yellow

$volumeName = "proyecto-espearqsoftware_keycloak-data"

try {
    $volumeExists = docker volume ls -q | Select-String -Pattern "^$volumeName$"
    
    if ($volumeExists) {
        docker volume rm $volumeName 2>$null
        Write-Host "   ✅ Volumen eliminado: $volumeName" -ForegroundColor Green
    }
    else {
        Write-Host "   ℹ️  No existía el volumen" -ForegroundColor Cyan
    }
}
catch {
    Write-Host "   ⚠️  Error al eliminar volumen (puede no existir)" -ForegroundColor Yellow
}

Write-Host ""

# ========================================
# Paso 8: Verificar que los demás servicios sigan corriendo
# ========================================
Write-Host "🔍 Verificando otros servicios..." -ForegroundColor Yellow

$runningContainers = docker compose ps --services --filter "status=running"

if ($runningContainers) {
    Write-Host "   ✅ Servicios activos:" -ForegroundColor Green
    foreach ($container in $runningContainers) {
        Write-Host "      - $container" -ForegroundColor White
    }
}
else {
    Write-Host "   ℹ️  No hay otros servicios corriendo" -ForegroundColor Cyan
}

Write-Host ""

# ========================================
# Paso 9: Iniciar Keycloak con importación
# ========================================
Write-Host "🚀 Iniciando Keycloak con importación automática..." -ForegroundColor Yellow
Write-Host "   (Esto puede tardar 30-60 segundos)" -ForegroundColor Gray
Write-Host ""

try {
    docker compose up -d identity-keycloak
    Write-Host "   ✅ Keycloak iniciado" -ForegroundColor Green
}
catch {
    Write-Host "   ❌ Error al iniciar Keycloak: $_" -ForegroundColor Red
    exit 1
}

Write-Host ""

# ========================================
# Paso 10: Esperar a que Keycloak esté listo
# ========================================
Write-Host "⏳ Esperando a que Keycloak esté listo..." -ForegroundColor Yellow

$maxAttempts = 60
$attempt = 0
$isReady = $false

while (-not $isReady -and $attempt -lt $maxAttempts) {
    $attempt++
    Write-Host "   Intento $attempt/$maxAttempts..." -ForegroundColor Gray
    
    try {
        $response = Invoke-WebRequest -Uri "http://localhost:18080/health/ready" -Method Get -TimeoutSec 2 -UseBasicParsing 2>$null
        if ($response.StatusCode -eq 200) {
            $isReady = $true
        }
    }
    catch {
        Start-Sleep -Seconds 2
    }
}

Write-Host ""

if ($isReady) {
    Write-Host "✅ Keycloak está listo y respondiendo" -ForegroundColor Green
}
else {
    Write-Host "⚠️  Keycloak puede estar iniciando aún" -ForegroundColor Yellow
    Write-Host "   Espera 1-2 minutos más y verifica manualmente" -ForegroundColor Gray
}

Write-Host ""

# ========================================
# Paso 11: Verificar logs de importación
# ========================================
Write-Host "📋 Verificando logs de importación..." -ForegroundColor Yellow
Write-Host ""

Start-Sleep -Seconds 3

try {
    $logs = docker logs keycloak.identity --tail 50 2>$null | Select-String -Pattern "realm|import|espearqsoftware" -CaseSensitive:$false
    
    if ($logs) {
        Write-Host "   Logs relevantes encontrados:" -ForegroundColor Green
        foreach ($log in $logs | Select-Object -Last 10) {
            Write-Host "   $log" -ForegroundColor Gray
        }
    }
}
catch {
    Write-Host "   ⚠️  No se pudieron obtener logs" -ForegroundColor Yellow
}

Write-Host ""

# ========================================
# Resultado Final
# ========================================
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "✅ PROCESO COMPLETADO" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "📝 Próximos pasos:" -ForegroundColor Cyan
Write-Host ""
Write-Host "1. Accede a Keycloak Admin Console:" -ForegroundColor White
Write-Host "   http://localhost:18080" -ForegroundColor Cyan
Write-Host "   Usuario: admin" -ForegroundColor White
Write-Host "   Password: admin" -ForegroundColor White
Write-Host ""
Write-Host "2. Selecciona el realm: espearqsoftware-realm" -ForegroundColor White
Write-Host "   (Dropdown en la esquina superior izquierda)" -ForegroundColor Gray
Write-Host ""
Write-Host "3. Verifica la configuración:" -ForegroundColor White
Write-Host "   - Clients → espearqsoftware-client" -ForegroundColor Gray
Write-Host "   - Realm roles → USER, ADMIN, MANAGER" -ForegroundColor Gray
Write-Host ""
Write-Host "4. Reinicia core-api si estaba corriendo:" -ForegroundColor White
Write-Host "   cd core-api" -ForegroundColor Cyan
Write-Host "   mvn spring-boot:run" -ForegroundColor Cyan
Write-Host ""
Write-Host "5. Crea usuarios mediante la API (se sincronizan automáticamente):" -ForegroundColor White
Write-Host "   POST http://localhost:8080/api/users" -ForegroundColor Cyan
Write-Host ""
Write-Host "📚 Ver documentación completa:" -ForegroundColor Cyan
Write-Host "   - KEYCLOAK_INTEGRATION.md" -ForegroundColor White
Write-Host "   - infrastructure/KEYCLOAK_SETUP.md" -ForegroundColor White
Write-Host ""
Write-Host "🎉 ¡Todo listo para usar Keycloak con configuración automática!" -ForegroundColor Green
Write-Host ""
