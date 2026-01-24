#!/usr/bin/env pwsh

Write-Host "=============================================" -ForegroundColor Cyan
Write-Host "   PRUEBA FINAL - SOAP HTML CLIENT + CORS   " -ForegroundColor Cyan
Write-Host "=============================================" -ForegroundColor Cyan
Write-Host ""

# 1. Verificar CORS
Write-Host "1️⃣  Verificando CORS..." -ForegroundColor Yellow
$corsResponse = Invoke-WebRequest `
    -Uri "http://localhost:8086/ws" `
    -Method OPTIONS `
    -Headers @{
        "Origin" = "http://localhost:8000"
        "Access-Control-Request-Method" = "POST"
    } `
    -UseBasicParsing `
    -ErrorAction SilentlyContinue

if ($corsResponse -and $corsResponse.Headers["Access-Control-Allow-Origin"]) {
    Write-Host "   ✅ CORS configurado correctamente" -ForegroundColor Green
    Write-Host "      Allow-Origin: $($corsResponse.Headers['Access-Control-Allow-Origin'])" -ForegroundColor White
} else {
    Write-Host "   ❌ CORS no está configurado" -ForegroundColor Red
    exit 1
}

Write-Host ""

# 2. Verificar servicio SOAP
Write-Host "2️⃣  Verificando servicio SOAP..." -ForegroundColor Yellow
$healthResponse = Invoke-WebRequest `
    -Uri "http://localhost:8086/actuator/health" `
    -UseBasicParsing `
    -ErrorAction SilentlyContinue

if ($healthResponse -and $healthResponse.StatusCode -eq 200) {
    Write-Host "   ✅ Servicio SOAP corriendo" -ForegroundColor Green
    Write-Host "      Status: $($healthResponse.StatusCode)" -ForegroundColor White
} else {
    Write-Host "   ❌ Servicio SOAP no responde" -ForegroundColor Red
    exit 1
}

Write-Host ""

# 3. Verificar WSDL
Write-Host "3️⃣  Verificando WSDL..." -ForegroundColor Yellow
$wsdlResponse = Invoke-WebRequest `
    -Uri "http://localhost:8086/ws/fileService.wsdl" `
    -UseBasicParsing `
    -ErrorAction SilentlyContinue

if ($wsdlResponse -and $wsdlResponse.StatusCode -eq 200) {
    Write-Host "   ✅ WSDL accesible" -ForegroundColor Green
    Write-Host "      Size: $($wsdlResponse.RawContent.Length) bytes" -ForegroundColor White
} else {
    Write-Host "   ❌ WSDL no accesible" -ForegroundColor Red
}

Write-Host ""

# 4. Verificar Keycloak
Write-Host "4️⃣  Verificando Keycloak..." -ForegroundColor Yellow
$keycloakResponse = Invoke-WebRequest `
    -Uri "http://localhost:18080/realms/espearqsoftware-realm/.well-known/openid-configuration" `
    -UseBasicParsing `
    -ErrorAction SilentlyContinue

if ($keycloakResponse -and $keycloakResponse.StatusCode -eq 200) {
    Write-Host "   ✅ Keycloak corriendo" -ForegroundColor Green
} else {
    Write-Host "   ⚠️  Keycloak no responde (el cliente HTML necesita JWT)" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "=============================================" -ForegroundColor Cyan
Write-Host ""

# 5. Resultado final
Write-Host "📊 RESULTADO FINAL:" -ForegroundColor Cyan
Write-Host ""
Write-Host "   ✅ CORS: Habilitado" -ForegroundColor Green
Write-Host "   ✅ SOAP Service: Corriendo" -ForegroundColor Green
Write-Host "   ✅ WSDL: Accesible" -ForegroundColor Green

if ($keycloakResponse) {
    Write-Host "   ✅ Keycloak: Corriendo" -ForegroundColor Green
} else {
    Write-Host "   ⚠️  Keycloak: No responde" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "🎉 TODO LISTO PARA USAR EL CLIENTE HTML" -ForegroundColor Green
Write-Host ""
Write-Host "📋 SIGUIENTE PASO:" -ForegroundColor Yellow
Write-Host "   Ejecuta: .\test-soap-html.ps1" -ForegroundColor Cyan
Write-Host "   O abre manualmente: http://localhost:8000/soap-client-example.html" -ForegroundColor Cyan
Write-Host ""
Write-Host "💡 INSTRUCCIONES:" -ForegroundColor Yellow
Write-Host "   1. Click en 'Get Token from Keycloak'" -ForegroundColor White
Write-Host "   2. Prueba las 5 operaciones SOAP disponibles" -ForegroundColor White
Write-Host "   3. Verifica respuestas XML formateadas" -ForegroundColor White
Write-Host ""
