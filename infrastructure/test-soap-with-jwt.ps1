# Script para probar SOAP Service con autenticación JWT

$keycloakUrl = "http://localhost:18080/realms/espearqsoftware-realm/protocol/openid-connect/token"
$soapUrl = "http://localhost:8086/ws"

Write-Host "========== Obteniendo Token JWT de Keycloak ==========" -ForegroundColor Cyan
Write-Host ""

# Obtener token JWT de Keycloak usando client_credentials
$body = @{
    client_id = "espearqsoftware-client"
    client_secret = "espearqsoftware-secret-2026"
    grant_type = "client_credentials"
}

try {
    $tokenResponse = Invoke-RestMethod -Uri $keycloakUrl -Method POST -Body $body -ContentType "application/x-www-form-urlencoded"
    $accessToken = $tokenResponse.access_token
    Write-Host "✓ Token JWT obtenido exitosamente" -ForegroundColor Green
    Write-Host "Token (primeros 50 caracteres): $($accessToken.Substring(0, [Math]::Min(50, $accessToken.Length)))..." -ForegroundColor Gray
    Write-Host ""
} catch {
    Write-Host "✗ Error obteniendo token: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host "Asegúrate que Keycloak esté ejecutándose en http://localhost:18080" -ForegroundColor Yellow
    exit 1
}

Write-Host "========== Probando SOAP Service con JWT ==========" -ForegroundColor Cyan
Write-Host ""

# Configurar headers para SOAP (solo Content-Type, el JWT va en el SOAP envelope)
$headers = @{
    "Content-Type" = "text/xml; charset=utf-8"
    "SOAPAction" = ""
}

# 1. getProcessingStats
Write-Host "1. Testing getProcessingStats con JWT..." -ForegroundColor Yellow
$request1 = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:file="http://espearqsoftware.com/schemas">
   <soapenv:Header>
      <file:Authentication>Bearer $accessToken</file:Authentication>
   </soapenv:Header>
   <soapenv:Body>
      <file:getProcessingStatsRequest/>
   </soapenv:Body>
</soapenv:Envelope>
"@

try {
    $response1 = Invoke-WebRequest -Uri $soapUrl -Method POST -Body $request1 -Headers $headers -UseBasicParsing
    Write-Host "✓ Status: $($response1.StatusCode)" -ForegroundColor Green
    Write-Host "Response:" -ForegroundColor Gray
    Write-Host $response1.Content
    Write-Host ""
} catch {
    Write-Host "✗ Error: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
}

# 2. getFilesByStatus
Write-Host "2. Testing getFilesByStatus con JWT..." -ForegroundColor Yellow
$request2 = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:file="http://espearqsoftware.com/schemas">
   <soapenv:Header>
      <file:Authentication>Bearer $accessToken</file:Authentication>
   </soapenv:Header>
   <soapenv:Body>
      <file:getFilesByStatusRequest>
         <file:status>COMPLETED</file:status>
      </file:getFilesByStatusRequest>
   </soapenv:Body>
</soapenv:Envelope>
"@

try {
    $response2 = Invoke-WebRequest -Uri $soapUrl -Method POST -Body $request2 -Headers $headers -UseBasicParsing
    Write-Host "✓ Status: $($response2.StatusCode)" -ForegroundColor Green
    Write-Host "Response (primeros 500 caracteres):" -ForegroundColor Gray
    Write-Host $response2.Content.Substring(0, [Math]::Min(500, $response2.Content.Length))...
    Write-Host ""
} catch {
    Write-Host "✗ Error: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
}

# 3. getFileInfo
Write-Host "3. Testing getFileInfo con JWT..." -ForegroundColor Yellow
$request3 = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:file="http://espearqsoftware.com/schemas">
   <soapenv:Header>
      <file:Authentication>Bearer $accessToken</file:Authentication>
   </soapenv:Header>
   <soapenv:Body>
      <file:getFileInfoRequest>
         <file:fileId>cafb87fd-0ab4-4dfc-94c9-d1180065f5c0</file:fileId>
      </file:getFileInfoRequest>
   </soapenv:Body>
</soapenv:Envelope>
"@

try {
    $response3 = Invoke-WebRequest -Uri $soapUrl -Method POST -Body $request3 -Headers $headers -UseBasicParsing
    Write-Host "✓ Status: $($response3.StatusCode)" -ForegroundColor Green
    Write-Host "Response:" -ForegroundColor Gray
    Write-Host $response3.Content
    Write-Host ""
} catch {
    Write-Host "✗ Error: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
}

Write-Host "========== Tests Completados ==========" -ForegroundColor Cyan
