# Test Load Balancer - Multiple Concurrent Requests

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  LOAD BALANCER TEST" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

# Configuration
$loadBalancerUrl = "http://localhost:8080/actuator/health"
$numRequests = 30
$concurrentRequests = 10

Write-Host "Configuración:" -ForegroundColor Yellow
Write-Host "  URL: $loadBalancerUrl"
Write-Host "  Total Requests: $numRequests"
Write-Host "  Concurrent: $concurrentRequests`n"

# Function to make request
function Invoke-HealthCheck {
    param($requestNumber)
    
    try {
        $response = Invoke-WebRequest -Uri $loadBalancerUrl -Method GET -TimeoutSec 5
        return @{
            Number = $requestNumber
            Status = $response.StatusCode
            Success = $true
            Instance = $response.Headers['Server']
        }
    } catch {
        return @{
            Number = $requestNumber
            Status = 0
            Success = $false
            Error = $_.Exception.Message
        }
    }
}

# Test Load Balancer
Write-Host "Iniciando pruebas de balanceo de cargas...`n" -ForegroundColor Green

$results = @()
$jobs = @()

for ($i = 1; $i -le $numRequests; $i++) {
    # Start job
    $job = Start-Job -ScriptBlock {
        param($url, $num)
        
        try {
            $response = Invoke-WebRequest -Uri $url -Method GET -TimeoutSec 5
            return @{
                Number = $num
                Status = $response.StatusCode
                Success = $true
                Time = Get-Date -Format "HH:mm:ss.fff"
            }
        } catch {
            return @{
                Number = $num
                Status = 0
                Success = $false
                Error = $_.Exception.Message
                Time = Get-Date -Format "HH:mm:ss.fff"
            }
        }
    } -ArgumentList $loadBalancerUrl, $i
    
    $jobs += $job
    
    Write-Progress -Activity "Enviando requests" -Status "Request $i de $numRequests" -PercentComplete (($i / $numRequests) * 100)
    
    # Control concurrency
    if ($jobs.Count -ge $concurrentRequests) {
        $completed = Wait-Job -Job $jobs -Any
        $result = Receive-Job -Job $completed
        $results += $result
        Remove-Job -Job $completed
        $jobs = $jobs | Where-Object { $_.Id -ne $completed.Id }
    }
    
    Start-Sleep -Milliseconds 100
}

# Wait for remaining jobs
Write-Host "`nEsperando requests restantes..." -ForegroundColor Yellow
Wait-Job -Job $jobs | Out-Null
foreach ($job in $jobs) {
    $result = Receive-Job -Job $job
    $results += $result
    Remove-Job -Job $job
}

# Display results
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  RESULTADOS" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

$successCount = ($results | Where-Object { $_.Success -eq $true }).Count
$failCount = ($results | Where-Object { $_.Success -eq $false }).Count
$successRate = [math]::Round(($successCount / $numRequests) * 100, 2)

Write-Host "Total Requests:  $numRequests" -ForegroundColor White
Write-Host "Exitosos:        $successCount" -ForegroundColor Green
Write-Host "Fallidos:        $failCount" -ForegroundColor Red
Write-Host "Tasa de éxito:   $successRate%`n" -ForegroundColor Yellow

if ($failCount -gt 0) {
    Write-Host "Errores detectados:" -ForegroundColor Red
    $results | Where-Object { $_.Success -eq $false } | ForEach-Object {
        Write-Host "  Request #$($_.Number): $($_.Error)" -ForegroundColor Red
    }
    Write-Host ""
}

# Test distribution
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  VERIFICACIÓN DE DISTRIBUCIÓN" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

Write-Host "Probando distribución entre instancias...`n" -ForegroundColor Yellow

$instanceRequests = @{}
$testUrl = "http://localhost:8080/actuator/info"

for ($i = 1; $i -le 15; $i++) {
    try {
        $response = Invoke-WebRequest -Uri $testUrl -Method GET -Headers @{
            "X-Request-ID" = "test-$i"
        }
        
        # Try to identify instance from response
        $instanceId = "instance-unknown"
        if ($response.Headers.ContainsKey('X-Instance-ID')) {
            $instanceId = $response.Headers['X-Instance-ID']
        }
        
        if ($instanceRequests.ContainsKey($instanceId)) {
            $instanceRequests[$instanceId]++
        } else {
            $instanceRequests[$instanceId] = 1
        }
        
        Write-Host "Request $i - Status: $($response.StatusCode)" -ForegroundColor Gray
    } catch {
        Write-Host "Request $i - Error: $($_.Exception.Message)" -ForegroundColor Red
    }
    
    Start-Sleep -Milliseconds 200
}

Write-Host "`nDistribución de requests por instancia:" -ForegroundColor Yellow
$instanceRequests.GetEnumerator() | ForEach-Object {
    $percentage = [math]::Round(($_.Value / 15) * 100, 2)
    Write-Host "  $($_.Key): $($_.Value) requests ($percentage%)" -ForegroundColor Cyan
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  PRUEBA COMPLETADA" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

# Summary
if ($successRate -ge 95) {
    Write-Host "✓ Load Balancer funcionando correctamente" -ForegroundColor Green
} elseif ($successRate -ge 80) {
    Write-Host "⚠ Load Balancer con algunos problemas" -ForegroundColor Yellow
} else {
    Write-Host "✗ Load Balancer con problemas serios" -ForegroundColor Red
}

Write-Host ""
