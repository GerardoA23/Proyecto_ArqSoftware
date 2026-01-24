# 🌐 Guía del Cliente HTML para SOAP

## ✅ Estado Actual

**CORS CONFIGURADO Y FUNCIONANDO** ✓

El servicio SOAP ahora tiene CORS habilitado para permitir peticiones desde navegadores web.

---

## 📋 Configuración CORS Implementada

**Ubicación**: `soap-service/src/main/java/com/espearqsoftware/soapservice/config/CorsConfig.java`

```java
@Configuration
public class CorsConfig {
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(Arrays.asList("*"));
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(Arrays.asList("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
```

### Headers CORS Activos

- **Access-Control-Allow-Origin**: http://localhost:8000 (u otros orígenes)
- **Access-Control-Allow-Methods**: GET, POST, PUT, DELETE, OPTIONS
- **Access-Control-Allow-Headers**: content-type (y otros)
- **Access-Control-Allow-Credentials**: true
- **Access-Control-Max-Age**: 3600 segundos

---

## 🚀 Cómo Usar el Cliente HTML

### Opción 1: Servidor HTTP (RECOMENDADO)

**Razón**: Evita problemas del protocolo `file://` que bloquean CORS.

```powershell
cd infrastructure
.\test-soap-html.ps1
```

Este script:
1. Inicia un servidor HTTP en `http://localhost:8000`
2. Abre automáticamente el navegador
3. Sirve `soap-client-example.html` correctamente

### Opción 2: Python HTTP Server Manual

```powershell
cd infrastructure
python -m http.server 8000
```

Luego abre: http://localhost:8000/soap-client-example.html

### Opción 3: Node.js HTTP Server

```powershell
cd infrastructure
npx http-server -p 8000
```

---

## 📝 Instrucciones de Uso del Cliente

### 1. Obtener Token JWT

1. Click en botón **"Get Token from Keycloak"**
2. Verifica que aparezca: ✓ Token obtenido correctamente
3. El token se incluirá automáticamente en todas las peticiones SOAP

### 2. Probar Operaciones SOAP

**Operaciones Disponibles**:

#### a) **getProcessingStats**
- Obtiene estadísticas de procesamiento de archivos
- No requiere parámetros adicionales
- Retorna: total files, pending, processing, completed, failed

#### b) **getFilesByStatus**
- Lista archivos por estado
- Parámetro: `status` (PENDING, PROCESSING, COMPLETED, FAILED)
- Retorna: Lista de archivos con ese estado

#### c) **getFileInfo**
- Obtiene información de un archivo específico
- Parámetro: `fileId` (ID del archivo)
- Retorna: Detalles completos del archivo

#### d) **listFiles**
- Lista todos los archivos del usuario
- Parámetro: `limit` (número máximo de resultados)
- Retorna: Lista de archivos con metadatos

#### e) **getFileProcessingHistory**
- Obtiene historial de procesamiento
- Parámetro: `fileId` (ID del archivo)
- Retorna: Historial completo de eventos

### 3. Ver Resultados

- Las respuestas XML se muestran formateadas en el área de resultados
- Los errores se muestran en rojo con detalles
- El status de conexión se actualiza en tiempo real

---

## 🧪 Verificar que CORS Funciona

```powershell
cd infrastructure
.\test-cors-soap.ps1
```

**Salida Esperada**:
```
✓ Respuesta OPTIONS recibida
  Status: 200

Headers CORS:
  Access-Control-Allow-Origin : http://localhost:8000
  Access-Control-Allow-Methods : GET,POST,PUT,DELETE,OPTIONS
  Access-Control-Allow-Headers : content-type
  Access-Control-Allow-Credentials : true
  Access-Control-Max-Age : 3600

✅ CORS está configurado correctamente
   El navegador debería poder hacer peticiones SOAP
```

---

## 🔧 Troubleshooting

### Error: "Connection error" / "Network error"

**Causa**: Servicio SOAP no está corriendo o CORS no configurado.

**Solución**:
```powershell
# 1. Verificar que el contenedor esté corriendo
docker ps | Select-String soap-service

# 2. Si no está, iniciarlo
cd infrastructure
docker-compose up -d soap-service

# 3. Esperar 15 segundos
Start-Sleep -Seconds 15

# 4. Probar CORS
.\test-cors-soap.ps1
```

### Error: "CORS policy blocked"

**Causa**: CORS no está habilitado o servidor no está respondiendo.

**Solución**:
```powershell
# 1. Recompilar servicio con CORS
cd ..\soap-service
mvn package -DskipTests

# 2. Reconstruir imagen
cd ..\infrastructure
docker-compose build soap-service

# 3. Reiniciar contenedor
docker-compose up -d soap-service
```

### Error: "401 Unauthorized"

**Causa**: Token JWT expirado o inválido.

**Solución**:
1. Click nuevamente en "Get Token from Keycloak"
2. Verificar que Keycloak esté corriendo: http://localhost:18080

### Archivo se abre pero no carga

**Causa**: Abriste el archivo directamente con `file://` protocol.

**Solución**:
```powershell
# Usar servidor HTTP
cd infrastructure
.\test-soap-html.ps1
```

---

## 📊 Arquitectura de la Solución

```
┌─────────────────────────────────────────────────────────┐
│                     NAVEGADOR                           │
│  ┌────────────────────────────────────────────┐         │
│  │   soap-client-example.html                 │         │
│  │   (http://localhost:8000)                  │         │
│  └────────────┬───────────────────────────────┘         │
└───────────────┼─────────────────────────────────────────┘
                │
                │ HTTP POST + JWT
                │ Content-Type: text/xml
                │ Origin: http://localhost:8000
                ↓
┌───────────────────────────────────────────────────────┐
│              SOAP SERVICE (Port 8086)                 │
│  ┌──────────────────────────────────────────┐         │
│  │         CorsFilter                       │         │
│  │  (Allow Origin: *)                       │         │
│  │  (Allow Methods: GET, POST, PUT, DELETE) │         │
│  └──────────────┬───────────────────────────┘         │
│                 │                                      │
│  ┌──────────────▼───────────────────────────┐         │
│  │      JWT Security Filter                 │         │
│  │  (Validates Bearer Token)                │         │
│  └──────────────┬───────────────────────────┘         │
│                 │                                      │
│  ┌──────────────▼───────────────────────────┐         │
│  │   Spring WS MessageDispatcher            │         │
│  │   (Routes to FileEndpoint)               │         │
│  └──────────────┬───────────────────────────┘         │
│                 │                                      │
│  ┌──────────────▼───────────────────────────┐         │
│  │       FileBusinessService                │         │
│  │   (Circuit Breaker + Retry)              │         │
│  └──────────────┬───────────────────────────┘         │
└─────────────────┼───────────────────────────────────────┘
                  │
                  ↓
         PostgreSQL + MongoDB
```

---

## 🎯 Resumen

✅ **CORS Configurado**: Permite peticiones desde navegadores  
✅ **JWT Integrado**: Seguridad OAuth2 con Keycloak  
✅ **5 Operaciones SOAP**: Todas funcionales  
✅ **Cliente HTML**: Interfaz amigable para testing  
✅ **Scripts de Testing**: Automatización completa  

---

## 🔗 Enlaces Útiles

- **Cliente HTML**: http://localhost:8000/soap-client-example.html (con servidor HTTP)
- **WSDL**: http://localhost:8086/ws/fileService.wsdl
- **Endpoint SOAP**: http://localhost:8086/ws
- **Keycloak**: http://localhost:18080
- **Health Check**: http://localhost:8086/actuator/health

---

## 📞 Comandos Rápidos

```powershell
# Iniciar cliente HTML (RECOMENDADO)
cd infrastructure
.\test-soap-html.ps1

# Verificar CORS
.\test-cors-soap.ps1

# Probar SOAP con PowerShell
.\test-soap-with-jwt.ps1

# Ver logs del servicio
docker logs soap-service.service --tail 50

# Reiniciar servicio
docker-compose restart soap-service
```

---

**Última actualización**: 24 enero 2026  
**Estado**: ✅ CORS FUNCIONANDO - Cliente HTML listo para uso
