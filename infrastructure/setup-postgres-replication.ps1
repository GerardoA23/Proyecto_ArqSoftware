# Script para configurar replicación de PostgreSQL
# Este script configura slave1 y slave2 como réplicas del master

Write-Host "Configurando replicación de PostgreSQL..." -ForegroundColor Cyan

# Paso 1: Preparar slave1
Write-Host "`nPaso 1: Preparando slave1..." -ForegroundColor Yellow

# Detener contenedor slave1
Write-Host "  - Deteniendo contenedor slave1..."
docker stop postgres.slave1 2>$null

# Eliminar contenedor (pero no el volumen)
Write-Host "  - Eliminando contenedor slave1..."
docker rm postgres.slave1 2>$null

# Obtener volumen de slave1
$volume1 = docker volume ls --format "{{.Name}}" | Where-Object { $_ -like "*slave1*" -or $_ -like "*postgres-slave1*" }

if ($volume1) {
    Write-Host "  - Limpiando volumen: $volume1..."
    docker run --rm -v ${volume1}:/data alpine sh -c "rm -rf /data/*"
}

# Recrear slave1 con pg_basebackup
Write-Host "  - Recreando slave1 y ejecutando pg_basebackup..."
docker-compose up -d postgres-slave1
Start-Sleep -Seconds 5

# Detener PostgreSQL temporalmente
docker exec postgres.slave1 su - postgres -c "pg_ctl stop -D /var/lib/postgresql/data -m fast" 2>$null
Start-Sleep -Seconds 2

# Limpiar y hacer backup
docker exec postgres.slave1 bash -c "rm -rf /var/lib/postgresql/data/*"
docker exec postgres.slave1 su - postgres -c "PGPASSWORD=admin123 pg_basebackup -h postgres.master -p 5432 -U admin -D /var/lib/postgresql/data -Fp -Xs -P -R"

if ($LASTEXITCODE -eq 0) {
    Write-Host "  pg_basebackup completado en slave1" -ForegroundColor Green
    # Reiniciar contenedor
    docker restart postgres.slave1
    Start-Sleep -Seconds 5
} else {
    Write-Host "  Error en pg_basebackup de slave1" -ForegroundColor Red
    exit 1
}

# Paso 2: Preparar slave2
Write-Host "`nPaso 2: Preparando slave2..." -ForegroundColor Yellow

# Detener PostgreSQL temporalmente
docker exec postgres.slave2 su - postgres -c "pg_ctl stop -D /var/lib/postgresql/data -m fast" 2>$null
Start-Sleep -Seconds 2

# Limpiar y hacer backup
Write-Host "  - Limpiando datos antiguos..."
docker exec postgres.slave2 bash -c "rm -rf /var/lib/postgresql/data/*"

Write-Host "  - Ejecutando pg_basebackup desde master..."
docker exec postgres.slave2 su - postgres -c "PGPASSWORD=admin123 pg_basebackup -h postgres.master -p 5432 -U admin -D /var/lib/postgresql/data -Fp -Xs -P -R"

if ($LASTEXITCODE -eq 0) {
    Write-Host "  pg_basebackup completado en slave2" -ForegroundColor Green
    # Reiniciar contenedor
    docker restart postgres.slave2
    Start-Sleep -Seconds 5
} else {
    Write-Host "  Error en pg_basebackup de slave2" -ForegroundColor Red
    exit 1
}

# Paso 3: Verificar replicación
Write-Host "`nPaso 3: Verificando replicación..." -ForegroundColor Yellow

Write-Host "  - Verificando estado en master..."
docker exec postgres.master psql -U admin -d postgres -c "SELECT client_addr, state, sync_state FROM pg_stat_replication;"

Write-Host "`n  - Verificando tablas en slave1..."
docker exec postgres.slave1 psql -U admin -d proyecto_db -c "\dt" 2>$null

Write-Host "`n  - Verificando tablas en slave2..."
docker exec postgres.slave2 psql -U admin -d proyecto_db -c "\dt" 2>$null

Write-Host "`nReplicación de PostgreSQL configurada correctamente!" -ForegroundColor Green
Write-Host "Ahora puedes habilitar el routing de lectura/escritura en PostgreSQLReplicationConfig.java" -ForegroundColor Cyan
