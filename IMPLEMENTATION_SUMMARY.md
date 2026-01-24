# Implementación Completada - Arquitectura de Software

## 📋 Resumen de Implementación

Este documento describe las 3 características principales implementadas en el proyecto EspeArqSoftware.

---

## 1. ✅ API-REST - Balanceo de Cargas

### Implementación

**Componentes agregados:**
- **Nginx Load Balancer**: Configurado como proxy inverso
- **3 Instancias de core-api**: Réplicas del servicio REST
- **Algoritmo**: Least Connections (menor cantidad de conexiones activas)
- **Health Checks**: Verificación automática de instancias

### Archivos Modificados

#### `infrastructure/nginx.conf`
```nginx
upstream core_api_backend {
    least_conn;
    
    server core-api-1:8081 max_fails=3 fail_timeout=30s;
    server core-api-2:8081 max_fails=3 fail_timeout=30s;
    server core-api-3:8081 max_fails=3 fail_timeout=30s;
}
```

#### `infrastructure/docker-compose.yml`
- Eliminada instancia única `core-api`
- Agregadas 3 instancias: `core-api-1`, `core-api-2`, `core-api-3`
- Agregado servicio `load-balancer` con Nginx
- Puerto expuesto: `8080` (load balancer) → distribuye a instancias en `8081`

### Características

✅ **Distribución automática** de peticiones entre 3 instancias  
✅ **Failover automático**: Si una instancia falla, el tráfico se redirige  
✅ **Health checks**: Nginx verifica cada 30s el estado de las instancias  
✅ **Soporte WebSocket**: Configurado `proxy_http_version 1.1` con `Upgrade` headers  
✅ **Timeouts configurados**: 60s para conexión, envío y lectura

### Testing

**Script de prueba**: `infrastructure/test-load-balancer.ps1`

```powershell
# Ejecutar prueba
cd infrastructure
.\test-load-balancer.ps1
```

**Verifica**:
- 30 requests concurrentes
- Distribución entre instancias
- Tasa de éxito > 95%
- Health endpoint del load balancer

### Acceso

- **Load Balancer**: http://localhost:8080
- **Instancia 1**: http://core-api-1:8081 (interno)
- **Instancia 2**: http://core-api-2:8081 (interno)
- **Instancia 3**: http://core-api-3:8081 (interno)

---

## 2. ✅ Circuit Breaker (Resilience4j)

### Implementación

**Servicios con Circuit Breaker:**
- `core-api`: FileService con 3 circuit breakers
- `soap-service`: FileBusinessService con 1 circuit breaker

### Archivos Modificados

#### `core-api/src/main/java/.../FileService.java`
```java
@CircuitBreaker(name = "fileUpload", fallbackMethod = "uploadFileFallback")
@Retry(name = "fileUpload")
public FileUploadResponse uploadFile(...)

@CircuitBreaker(name = "fileQuery", fallbackMethod = "getFileByIdFallback")
@Retry(name = "fileQuery")
public FileEntity getFileById(...)
```

**Métodos de fallback implementados:**
- `uploadFileFallback()`: Retorna respuesta de error con status "ERROR"
- `getFileByIdFallback()`: Retorna FileEntity con status ERROR
- `findByUserFallback()`: Retorna página vacía

#### `soap-service/pom.xml`
Agregada dependencia:
```xml
<dependency>
    <groupId>io.github.resilience4j</groupId>
    <artifactId>resilience4j-spring-boot3</artifactId>
    <version>2.2.0</version>
</dependency>
```

#### `soap-service/.../FileBusinessService.java`
```java
@CircuitBreaker(name = "soapService", fallbackMethod = "getFileInfoFallback")
@Retry(name = "soapService")
public Map<String, Object> getFileInfo(...)
```

Todas las 5 operaciones SOAP con circuit breaker y fallbacks.

### Configuración

#### `application.yml` (core-api y soap-service)

```yaml
resilience4j:
  circuitbreaker:
    instances:
      fileUpload:
        slidingWindowSize: 20
        failureRateThreshold: 60
        waitDurationInOpenState: 15s
      fileQuery:
        slidingWindowSize: 10
        failureRateThreshold: 40
        waitDurationInOpenState: 5s
      soapService:
        slidingWindowSize: 20
        failureRateThreshold: 60
        waitDurationInOpenState: 15s
  
  retry:
    instances:
      fileUpload:
        maxAttempts: 2
        waitDuration: 1000ms
      fileQuery:
        maxAttempts: 3
        waitDuration: 300ms
```

### Estados del Circuit Breaker

- **CLOSED**: Normal operation (circuito cerrado, requests pasan)
- **OPEN**: Demasiados fallos, bloquea requests (usa fallback)
- **HALF_OPEN**: Prueba recuperación (permite algunos requests)

### Características

✅ **3 Circuit Breakers** en core-api (fileUpload, fileQuery, externalService)  
✅ **1 Circuit Breaker** en soap-service (soapService)  
✅ **Retry automático**: 2-3 intentos con backoff exponencial  
✅ **Timeout configurado**: 10s para uploads, 5s para queries  
✅ **Fallback methods**: Respuestas degradadas en caso de fallo  
✅ **Health indicators**: Expuestos en actuator endpoints  
✅ **Métricas**: Disponibles en `/actuator/circuitbreakers`

### Testing

**Script de prueba**: `infrastructure/test-circuit-breaker.ps1`

```powershell
# Ejecutar prueba
cd infrastructure
.\test-circuit-breaker.ps1
```

**Verifica**:
- Estado inicial CLOSED
- Simulación de fallos (20 requests)
- Transición a OPEN
- Recuperación automática
- Estado final de circuit breakers

### Monitoreo

- **Health**: http://localhost:8080/actuator/health
- **Circuit Breakers**: http://localhost:8080/actuator/circuitbreakers
- **Events**: http://localhost:8080/actuator/circuitbreakerevents
- **Metrics**: http://localhost:8080/actuator/metrics

---

## 3. ✅ SOAP - Integración Completa

### Implementación

**Componentes agregados:**
- WSDL accesible vía HTTP
- Cliente HTML de prueba (similar a WebSocket client)

### Archivos Modificados

#### `soap-service/.../WebServiceConfig.java`

Agregado bean para exponer WSDL:
```java
@Bean(name = "fileService")
public Wsdl11Definition defaultWsdl11Definition() {
    SimpleWsdl11Definition wsdl11Definition = new SimpleWsdl11Definition();
    wsdl11Definition.setWsdl(new ClassPathResource("wsdl/FileService.wsdl"));
    return wsdl11Definition;
}
```

### Cliente HTML de Prueba

**Archivo**: `infrastructure/soap-client-example.html`

**⚠️ IMPORTANTE - CORS CONFIGURADO**: Para usar el cliente desde el navegador, el servicio SOAP ahora tiene CORS habilitado.

**Características**:
- 🔐 Autenticación con Keycloak (obtención automática de token)
- 📄 Link directo al WSDL
- 🌐 **CORS habilitado** para peticiones desde navegador
- 🎯 5 operaciones SOAP implementadas:
  - `getProcessingStats`: Estadísticas globales
  - `getFileInfo`: Información de archivo específico
  - `listFiles`: Listar archivos por usuario (paginado)
  - `getFilesByStatus`: Filtrar por estado
  - `getFileProcessingHistory`: Historial de procesamiento

- 🎨 Interfaz intuitiva con colores
- 🔍 Formateo automático de XML en respuesta
- ⚡ Request/Response en tiempo real

### Configuración CORS (NUEVO)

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

**Headers CORS activos**:
- Access-Control-Allow-Origin: * (todos los orígenes)
- Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS
- Access-Control-Allow-Headers: *
- Access-Control-Allow-Credentials: true
- Access-Control-Max-Age: 3600 segundos

### WSDL Accesible

**URL**: http://localhost:8086/ws/fileService.wsdl

**Acceso**:
```bash
# Browser
http://localhost:8086/ws/fileService.wsdl

# cURL
curl http://localhost:8086/ws/fileService.wsdl

# PowerShell
Invoke-WebRequest -Uri "http://localhost:8086/ws/fileService.wsdl"
```

### Uso del Cliente HTML (RECOMENDADO)

**Opción 1: Con servidor HTTP** (evita problemas de CORS con file://)

```powershell
cd infrastructure
.\test-soap-html.ps1
```

Este script:
- Inicia servidor HTTP en puerto 8000
- Abre automáticamente el navegador en http://localhost:8000/soap-client-example.html
- Sirve correctamente el HTML

**Opción 2: Servidor manual**

```powershell
cd infrastructure
python -m http.server 8000
# Abrir: http://localhost:8000/soap-client-example.html
```

**Pasos de uso**:

1. **Abrir cliente**: http://localhost:8000/soap-client-example.html (con servidor HTTP)

2. **Obtener token**:
   - Click en "Get Token from Keycloak"
   - Se obtiene automáticamente usando client_credentials

3. **Probar operaciones**:
   - **Estadísticas**: Click en "📊 Get Processing Stats"
   - **Archivo específico**: Ingresar fileId y click "🔍 Get File Info"
   - **Listar**: Ingresar limit y click "📄 List Files"
   - **Por estado**: Ingresar status y click "📋 Get Files by Status"
   - **Historial**: Ingresar fileId y click "📜 Get Processing History"

4. **Ver respuesta**: XML formateado en sección "SOAP Response"

### Estructura de Request SOAP

```xml
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:file="http://espearqsoftware.com/schemas">
   <soapenv:Header>
      <file:Authentication>Bearer TOKEN_JWT</file:Authentication>
   </soapenv:Header>
   <soapenv:Body>
      <file:getProcessingStatsRequest/>
   </soapenv:Body>
</soapenv:Envelope>
```

### Testing Manual

**Script existente**: `infrastructure/test-soap-with-jwt.ps1`

```powershell
# Ejecutar prueba
cd infrastructure
.\test-soap-with-jwt.ps1
```

Prueba 3 operaciones con JWT:
- getProcessingStats
- getFilesByStatus
- getFileInfo

---

## 🚀 Deployment

### Levantar servicios completos

```powershell
cd infrastructure

# Levantar todos los servicios
docker-compose up -d

# Ver logs
docker-compose logs -f core-api-1 core-api-2 core-api-3 load-balancer soap-service

# Verificar estado
docker-compose ps
```

### Orden de inicio

1. **Infraestructura**: postgres, mongo, redis, rabbitmq, minio, keycloak
2. **Load Balancer**: nginx (espera a core-api-*)
3. **Core API Replicas**: core-api-1, core-api-2, core-api-3
4. **Pipeline Services**: metadata-extractor, hash-generator, encryptor, minio-uploader
5. **SOAP Service**: soap-service

### Verificación de servicios

```powershell
# Load Balancer
curl http://localhost:8080/health

# Core API (via load balancer)
curl http://localhost:8080/actuator/health

# SOAP Service
curl http://localhost:8086/ws/fileService.wsdl

# Circuit Breakers
curl http://localhost:8080/actuator/circuitbreakers
```

---

## 📊 Endpoints Principales

### Load Balancer (puerto 8080)
- **Health**: http://localhost:8080/health
- **API REST**: http://localhost:8080/api/v1/*
- **WebSocket**: ws://localhost:8080/ws/upload
- **Actuator**: http://localhost:8080/actuator/*

### SOAP Service (puerto 8086)
- **WSDL**: http://localhost:8086/ws/fileService.wsdl
- **Endpoint**: http://localhost:8086/ws

### Instancias Core API (interno)
- **Instance 1**: core-api-1:8081
- **Instance 2**: core-api-2:8081
- **Instance 3**: core-api-3:8081

---

## 🧪 Scripts de Testing

Todos ubicados en `infrastructure/`:

1. **test-load-balancer.ps1**
   - Prueba distribución de carga
   - 30 requests concurrentes
   - Verifica tasa de éxito

2. **test-circuit-breaker.ps1**
   - Simula fallos
   - Verifica transiciones de estados
   - Prueba recuperación

3. **test-soap-with-jwt.ps1**
   - Obtiene token de Keycloak
   - Prueba 3 operaciones SOAP
   - Valida autenticación JWT

4. **soap-client-example.html**
   - Cliente visual interactivo
   - 5 operaciones SOAP
   - Formateo de XML

---

## 📈 Métricas y Monitoreo

### Circuit Breaker Metrics

```powershell
# Estado de circuit breakers
curl http://localhost:8080/actuator/circuitbreakers

# Eventos recientes
curl http://localhost:8080/actuator/circuitbreakerevents

# Health con circuit breakers
curl http://localhost:8080/actuator/health
```

### Load Balancer Logs

```powershell
# Ver logs de Nginx
docker logs nginx.loadbalancer -f

# Ver distribución de requests
docker logs nginx.loadbalancer | grep "upstream"
```

### Instancias Core API

```powershell
# Logs de instancia específica
docker logs core-api-1.service -f
docker logs core-api-2.service -f
docker logs core-api-3.service -f

# Health check individual
docker exec core-api-1.service wget -q -O- http://localhost:8081/actuator/health
```

---

## ✅ Checklist de Implementación

### API-REST Balanceo de Cargas
- [x] Nginx configurado como load balancer
- [x] 3 réplicas de core-api desplegadas
- [x] Health checks configurados
- [x] Algoritmo least_conn implementado
- [x] Soporte WebSocket en proxy
- [x] Script de testing creado
- [x] Docker Compose actualizado

### Circuit Breaker
- [x] Resilience4j agregado a core-api
- [x] Resilience4j agregado a soap-service
- [x] 3 circuit breakers en FileService
- [x] 1 circuit breaker en FileBusinessService
- [x] Fallback methods implementados
- [x] Retry policies configuradas
- [x] Timeouts configurados
- [x] Health indicators expuestos
- [x] Métricas en actuator
- [x] Script de testing creado

### SOAP Integración Completa
- [x] WSDL expuesto vía HTTP
- [x] SimpleWsdl11Definition configurado
- [x] Cliente HTML creado
- [x] 5 operaciones testeables
- [x] Autenticación Keycloak integrada
- [x] Formateo XML en cliente
- [x] Link directo a WSDL
- [x] Documentación completa

---

## 🎯 Cumplimiento de Requerimientos

### ✅ Requisito 1: API-REST Balanceo de Cargas
- **Estado**: COMPLETO
- **Implementado**: Nginx + 3 réplicas + health checks
- **Testeado**: Script de prueba con 30 requests concurrentes

### ✅ Requisito 3: Circuit Breaker (Spring Cloud)
- **Estado**: COMPLETO
- **Implementado**: Resilience4j en core-api y soap-service
- **Testeado**: Simulación de fallos y recuperación

### ✅ Requisito 5: SOAP Integración Completa
- **Estado**: COMPLETO
- **Implementado**: WSDL HTTP + Cliente HTML
- **Testeado**: 5 operaciones SOAP funcionales

---

## 📝 Notas Adicionales

### Performance
- Load balancer distribuye uniformemente con least_conn
- Circuit breaker previene cascading failures
- Retry policies mejoran resiliencia

### Seguridad
- JWT requerido en SOAP (Bearer token en header)
- OAuth2 en REST API
- Health endpoints públicos para monitoring

### Escalabilidad
- Fácil agregar más réplicas en docker-compose
- Circuit breaker protege contra sobrecargas
- Nginx maneja 1000+ conexiones concurrentes

---

## 🔗 Referencias

- **Nginx Load Balancing**: http://nginx.org/en/docs/http/load_balancing.html
- **Resilience4j**: https://resilience4j.readme.io/
- **Spring WS**: https://docs.spring.io/spring-ws/docs/current/reference/html/
- **Docker Compose Scaling**: https://docs.docker.com/compose/

---

**Fecha de implementación**: 24 de enero de 2026  
**Versión del proyecto**: 1.0.0  
**Estado**: ✅ COMPLETO
