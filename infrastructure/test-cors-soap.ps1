#!/usr/bin/env pwsh

Write-Host "=====================================" -ForegroundColor Cyan
Write-Host "   PRUEBA DE CORS EN SOAP SERVICE   " -ForegroundColor Cyan
Write-Host "=====================================" -ForegroundColor Cyan
Write-Host ""

$soapEndpoint = "http://localhost:8086/ws"

Write-Host "📡 Probando OPTIONS (CORS Preflight)" -ForegroundColor Yellow
Write-Host ""

# Prueba OPTIONS para verificar CORS
try {
    $response = Invoke-WebRequest `
        -Uri $soapEndpoint `
        -Method OPTIONS `
        -Headers @{
            "Origin" = "http://localhost:8000"
            "Access-Control-Request-Method" = "POST"
            "Access-Control-Request-Headers" = "content-type"
        } `
        -UseBasicParsing `
        -ErrorAction Stop
    
    Write-Host "✓ Respuesta OPTIONS recibida" -ForegroundColor Green
    Write-Host "  Status: $($response.StatusCode)" -ForegroundColor White
    Write-Host ""
    
    # Mostrar headers CORS
    Write-Host "Headers CORS:" -ForegroundColor Cyan
    $corsHeaders = @(
        "Access-Control-Allow-Origin",
        "Access-Control-Allow-Methods",
        "Access-Control-Allow-Headers",
        "Access-Control-Allow-Credentials",
        "Access-Control-Max-Age"
    )
    
    foreach ($header in $corsHeaders) {
        $value = $response.Headers[$header]
        if ($value) {
            Write-Host "  $header : $value" -ForegroundColor Green
        } else {
            Write-Host "  $header : ❌ NO PRESENTE" -ForegroundColor Red
        }
    }
    
    Write-Host ""
    
    # Validar configuración CORS
    $allowOrigin = $response.Headers["Access-Control-Allow-Origin"]
    $allowMethods = $response.Headers["Access-Control-Allow-Methods"]
    
    if ($allowOrigin) {
        Write-Host "✅ CORS está configurado correctamente" -ForegroundColor Green
        Write-Host "   El navegador debería poder hacer peticiones SOAP" -ForegroundColor White
    } else {
        Write-Host "❌ CORS NO está configurado" -ForegroundColor Red
        Write-Host "   El navegador bloqueará las peticiones SOAP" -ForegroundColor White
    }
    
} catch {
    Write-Host "❌ Error en petición OPTIONS: $($_.Exception.Message)" -ForegroundColor Red
    
    if ($_.Exception.Response) {
        Write-Host "  Status: $($_.Exception.Response.StatusCode.value__)" -ForegroundColor Yellow
    }
}

Write-Host ""
Write-Host "=====================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "💡 SIGUIENTE PASO:" -ForegroundColor Yellow
Write-Host "   Si CORS está OK, ejecuta:" -ForegroundColor White
Write-Host "   .\test-soap-html.ps1" -ForegroundColor Cyan
Write-Host ""
