# Script para probar los 5 endpoints SOAP del servicio

$soapUrl = "http://localhost:8086/ws"
$headers = @{
    "Content-Type" = "text/xml; charset=utf-8"
    "SOAPAction" = ""
}

Write-Host "========== Probando SOAP Service ==========" -ForegroundColor Cyan
Write-Host ""

# 1. getProcessingStats (no requiere parámetros)
Write-Host "1. Testing getProcessingStats..." -ForegroundColor Yellow
$request1 = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:file="http://espearqsoftware.com/schemas">
   <soapenv:Header/>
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

# 2. listFiles
Write-Host "2. Testing listFiles..." -ForegroundColor Yellow
$request2 = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:file="http://espearqsoftware.com/schemas">
   <soapenv:Header/>
   <soapenv:Body>
      <file:listFilesRequest>
         <file:userId>test-user-123</file:userId>
         <file:page>0</file:page>
         <file:size>10</file:size>
      </file:listFilesRequest>
   </soapenv:Body>
</soapenv:Envelope>
"@

try {
    $response2 = Invoke-WebRequest -Uri $soapUrl -Method POST -Body $request2 -Headers $headers -UseBasicParsing
    Write-Host "✓ Status: $($response2.StatusCode)" -ForegroundColor Green
    Write-Host "Response:" -ForegroundColor Gray
    Write-Host $response2.Content
    Write-Host ""
} catch {
    Write-Host "✗ Error: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
}

# 3. getFilesByStatus
Write-Host "3. Testing getFilesByStatus..." -ForegroundColor Yellow
$request3 = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:file="http://espearqsoftware.com/schemas">
   <soapenv:Header/>
   <soapenv:Body>
      <file:getFilesByStatusRequest>
         <file:status>COMPLETED</file:status>
      </file:getFilesByStatusRequest>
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

# 4. getFileInfo (usando un fileId real)
Write-Host "4. Testing getFileInfo..." -ForegroundColor Yellow
$request4 = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:file="http://espearqsoftware.com/schemas">
   <soapenv:Header/>
   <soapenv:Body>
      <file:getFileInfoRequest>
         <file:fileId>cafb87fd-0ab4-4dfc-94c9-d1180065f5c0</file:fileId>
      </file:getFileInfoRequest>
   </soapenv:Body>
</soapenv:Envelope>
"@

try {
    $response4 = Invoke-WebRequest -Uri $soapUrl -Method POST -Body $request4 -Headers $headers -UseBasicParsing
    Write-Host "✓ Status: $($response4.StatusCode)" -ForegroundColor Green
    Write-Host "Response:" -ForegroundColor Gray
    Write-Host $response4.Content
    Write-Host ""
} catch {
    Write-Host "✗ Error: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
}

# 5. getFileProcessingHistory (usando un fileId real)
Write-Host "5. Testing getFileProcessingHistory..." -ForegroundColor Yellow
$request5 = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:file="http://espearqsoftware.com/schemas">
   <soapenv:Header/>
   <soapenv:Body>
      <file:getFileProcessingHistoryRequest>
         <file:fileId>cafb87fd-0ab4-4dfc-94c9-d1180065f5c0</file:fileId>
      </file:getFileProcessingHistoryRequest>
   </soapenv:Body>
</soapenv:Envelope>
"@

try {
    $response5 = Invoke-WebRequest -Uri $soapUrl -Method POST -Body $request5 -Headers $headers -UseBasicParsing
    Write-Host "✓ Status: $($response5.StatusCode)" -ForegroundColor Green
    Write-Host "Response:" -ForegroundColor Gray
    Write-Host $response5.Content
    Write-Host ""
} catch {
    Write-Host "✗ Error: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
}

Write-Host "========== Tests Completados ==========" -ForegroundColor Cyan
