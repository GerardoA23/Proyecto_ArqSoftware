#!/usr/bin/env pwsh

Write-Host "=====================================" -ForegroundColor Cyan
Write-Host "   SERVIDOR HTTP PARA SOAP CLIENT   " -ForegroundColor Cyan
Write-Host "=====================================" -ForegroundColor Cyan
Write-Host ""

$htmlFile = "soap-client-example.html"

# Verificar que existe el archivo
if (-Not (Test-Path $htmlFile)) {
    Write-Host "❌ Error: No se encontró $htmlFile" -ForegroundColor Red
    exit 1
}

Write-Host "✓ Archivo encontrado: $htmlFile" -ForegroundColor Green
Write-Host ""
Write-Host "Iniciando servidor HTTP en http://localhost:8000" -ForegroundColor Yellow
Write-Host ""
Write-Host "📋 INSTRUCCIONES:" -ForegroundColor Cyan
Write-Host "   1. El navegador se abrirá automáticamente" -ForegroundColor White
Write-Host "   2. Click en 'Get Token' para obtener JWT de Keycloak" -ForegroundColor White
Write-Host "   3. Prueba las operaciones SOAP" -ForegroundColor White
Write-Host "   4. Presiona Ctrl+C para detener el servidor" -ForegroundColor White
Write-Host ""

# Iniciar servidor HTTP
try {
    # Esperar 2 segundos y abrir navegador
    Start-Sleep -Seconds 2
    Start-Process "http://localhost:8000/$htmlFile"
    
    # Iniciar servidor HTTP simple con Python
    Write-Host "Servidor corriendo en http://localhost:8000" -ForegroundColor Green
    Write-Host "Presiona Ctrl+C para detener..." -ForegroundColor Yellow
    Write-Host ""
    
    python -m http.server 8000
}
catch {
    Write-Host "❌ Error al iniciar servidor: $_" -ForegroundColor Red
    Write-Host ""
    Write-Host "💡 Soluciones alternativas:" -ForegroundColor Yellow
    Write-Host "   - Instalar Python: https://www.python.org/downloads/" -ForegroundColor White
    Write-Host "   - O usar Node.js: npx http-server -p 8000" -ForegroundColor White
    Write-Host "   - O abrir directamente desde el navegador (puede tener problemas CORS)" -ForegroundColor White
}
