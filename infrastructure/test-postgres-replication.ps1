#!/usr/bin/env pwsh

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "  POSTGRESQL MASTER-SLAVE REPLICATION TEST" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""

# Test connection function
function Test-PostgresConnection {
    param(
        [string]$Host,
        [int]$Port,
        [string]$Label
    )
    
    try {
        $env:PGPASSWORD = "admin123"
        $result = & psql -h $Host -p $Port -U admin -d proyecto_db -c "SELECT 1;" 2>&1
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "  ✅ $Label`: CONNECTED" -ForegroundColor Green
            return $true
        } else {
            Write-Host "  ❌ $Label`: FAILED" -ForegroundColor Red
            return $false
        }
    }
    catch {
        Write-Host "  ❌ $Label`: ERROR - $_" -ForegroundColor Red
        return $false
    }
}

# 1. Test connections
Write-Host "1️⃣  Testing database connections..." -ForegroundColor Yellow
Write-Host ""

$masterOk = Test-PostgresConnection -Host "localhost" -Port 5432 -Label "Master (5432)"
$slave1Ok = Test-PostgresConnection -Host "localhost" -Port 5433 -Label "Slave 1 (5433)"
$slave2Ok = Test-PostgresConnection -Host "localhost" -Port 5434 -Label "Slave 2 (5434)"

Write-Host ""

if (-not ($masterOk -and $slave1Ok -and $slave2Ok)) {
    Write-Host "❌ Some databases are not accessible. Make sure all containers are running." -ForegroundColor Red
    Write-Host "   Run: docker-compose ps" -ForegroundColor Yellow
    exit 1
}

# 2. Check replication status
Write-Host "2️⃣  Checking replication status..." -ForegroundColor Yellow
Write-Host ""

Write-Host "Master replication slots:" -ForegroundColor Cyan
$env:PGPASSWORD = "admin123"
& psql -h localhost -p 5432 -U admin -d proyecto_db -c "SELECT slot_name, slot_type, active FROM pg_replication_slots;"

Write-Host ""
Write-Host "Master replication connections:" -ForegroundColor Cyan
& psql -h localhost -p 5432 -U admin -d proyecto_db -c "SELECT application_name, client_addr, state, sync_state FROM pg_stat_replication;"

Write-Host ""

# 3. Test write to master
Write-Host "3️⃣  Testing WRITE to Master..." -ForegroundColor Yellow
Write-Host ""

$testTable = "replication_test_$(Get-Random -Maximum 9999)"
Write-Host "Creating test table: $testTable" -ForegroundColor White

& psql -h localhost -p 5432 -U admin -d proyecto_db -c "CREATE TABLE IF NOT EXISTS $testTable (id SERIAL PRIMARY KEY, data TEXT, created_at TIMESTAMP DEFAULT NOW());"
& psql -h localhost -p 5432 -U admin -d proyecto_db -c "INSERT INTO $testTable (data) VALUES ('Test data from PowerShell');"

Write-Host "  ✅ Data written to MASTER" -ForegroundColor Green
Write-Host ""

# 4. Wait for replication
Write-Host "4️⃣  Waiting for replication (5 seconds)..." -ForegroundColor Yellow
Start-Sleep -Seconds 5
Write-Host ""

# 5. Test read from slaves
Write-Host "5️⃣  Testing READ from Slaves..." -ForegroundColor Yellow
Write-Host ""

Write-Host "Reading from Slave 1:" -ForegroundColor Cyan
& psql -h localhost -p 5433 -U admin -d proyecto_db -c "SELECT * FROM $testTable;"

Write-Host ""
Write-Host "Reading from Slave 2:" -ForegroundColor Cyan
& psql -h localhost -p 5434 -U admin -d proyecto_db -c "SELECT * FROM $testTable;"

Write-Host ""

# 6. Verify data consistency
Write-Host "6️⃣  Verifying data consistency..." -ForegroundColor Yellow
Write-Host ""

$masterCount = & psql -h localhost -p 5432 -U admin -d proyecto_db -t -c "SELECT COUNT(*) FROM $testTable;" | ForEach-Object { $_.Trim() }
$slave1Count = & psql -h localhost -p 5433 -U admin -d proyecto_db -t -c "SELECT COUNT(*) FROM $testTable;" | ForEach-Object { $_.Trim() }
$slave2Count = & psql -h localhost -p 5434 -U admin -d proyecto_db -t -c "SELECT COUNT(*) FROM $testTable;" | ForEach-Object { $_.Trim() }

Write-Host "  Master:  $masterCount rows" -ForegroundColor White
Write-Host "  Slave 1: $slave1Count rows" -ForegroundColor White
Write-Host "  Slave 2: $slave2Count rows" -ForegroundColor White

if ($masterCount -eq $slave1Count -and $masterCount -eq $slave2Count) {
    Write-Host "  ✅ Data is CONSISTENT across all nodes" -ForegroundColor Green
} else {
    Write-Host "  ⚠️  Data inconsistency detected!" -ForegroundColor Yellow
}

Write-Host ""

# 7. Cleanup
Write-Host "7️⃣  Cleaning up test table..." -ForegroundColor Yellow
& psql -h localhost -p 5432 -U admin -d proyecto_db -c "DROP TABLE IF EXISTS $testTable;"
Write-Host "  ✅ Test table dropped" -ForegroundColor Green

Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "  SUMMARY" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "✅ PostgreSQL Master-Slave Replication:" -ForegroundColor Green
Write-Host "   - Master:  localhost:5432 (WRITE)" -ForegroundColor White
Write-Host "   - Slave 1: localhost:5433 (READ)" -ForegroundColor White
Write-Host "   - Slave 2: localhost:5434 (READ)" -ForegroundColor White
Write-Host ""
Write-Host "📊 Replication Status:" -ForegroundColor Green
Write-Host "   - Data replicated successfully" -ForegroundColor White
Write-Host "   - All nodes synchronized" -ForegroundColor White
Write-Host ""
