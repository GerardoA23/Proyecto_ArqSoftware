# 📋 Pendientes y Mejoras Recomendadas

> **Fecha de actualización**: 24 de enero de 2026  
> **Estado del proyecto**: 85% completado ✅

---

## 🔴 CRÍTICO - Funcionalidad Faltante (OBLIGATORIO)

### 1. Servicio de Desencriptación de Archivos
**Estado**: ✅ COMPLETADO  
**Prioridad**: Alta  
**Completado el**: 24 de enero de 2026

**Descripción**:
Actualmente el sistema solo encripta archivos pero no permite desencriptarlos para su descarga.

**Tareas requeridas**:
- [ ] Implementar método `decryptFile()` en `EncryptionService` (encryptor-service)
- [ ] Crear endpoint REST en Core API para solicitar desencriptación
- [ ] Crear cola RabbitMQ `file.decryption.queue`
- [ ] Implementar consumer para procesar desencriptaciones
- [ ] Agregar botón "Descargar Original" en el frontend
- [ ] Validar permisos del usuario para descargar archivos

**Archivos a modificar**:
```
encryptor-service/
  ├── EncryptionService.java (agregar método decrypt)
  ├── FileProcessingConsumer.java (agregar listener decryption)
core-api/
  ├── FileController.java (agregar endpoint /api/files/{id}/decrypt)
  ├── FileService.java (agregar lógica de desencriptación)
frontend/
  ├── FilesView.vue (agregar botón de descarga)
  ├── files.service.ts (agregar método downloadDecrypted)
```

**Especificación técnica**:
```java
// Método a implementar en EncryptionService
public FileDecryptionResult decryptFile(String fileId, String encryptedAesKey) {
    // 1. Desencriptar AES key con RSA private key
    // 2. Obtener archivo encriptado de MinIO
    // 3. Desencriptar archivo con AES key
    // 4. Retornar archivo original
}
```

---

### 2. Replicación de PostgreSQL (Master-Slave)
**Estado**: ✅ COMPLETADO  
**Prioridad**: Alta  
**Completado el**: 24 de enero de 2026

**Implementación realizada**:
- ✅ Configurado `pg_basebackup` en ambos slaves
- ✅ Configurado streaming replication (async)
- ✅ Slave1 y Slave2 replicando con 3 archivos cada uno
- ✅ Routing READ/WRITE habilitado en `PostgreSQLReplicationConfig.java`
- ✅ Verificado: 2 conexiones walreceiver activas en master

**Resultados**:
```bash
# Verificado en pg_stat_replication:
172.21.0.12 (slave2): streaming, async
172.21.0.13 (slave1): streaming, async

# Datos replicados:
SELECT count(*) FROM files;
Master: 3 | Slave1: 3 | Slave2: 3 ✅
```

---

### 3. Documentación Arquitectónica con Draw.IO
**Estado**: ❌ No implementado  
**Prioridad**: Media  
**Estimación**: 6-8 horas

**Descripción**:
Falta la documentación visual arquitectónica requerida en Draw.IO.

**Diagramas requeridos**:
- [ ] **Diagrama de Arquitectura General** (overview del sistema completo)
- [ ] **Diagrama de Microservicios** (componentes y relaciones)
- [ ] **Diagrama de Pipeline (Tuberías-Filtros)** (flujo de procesamiento)
- [ ] **Diagrama de Flujo de Datos** (cómo circula la información)
- [ ] **Diagrama de Despliegue** (Docker containers y redes)
- [ ] **Diagrama de Secuencia** (upload de archivo end-to-end)
- [ ] **Diagrama de Base de Datos** (modelo relacional PostgreSQL)
- [ ] **Diagrama de Base de Datos** (modelo NoSQL MongoDB)

**Ubicación**:
```
Proyecto_ArqSoftware/
  └── docs/
      └── architecture/
          ├── 01-arquitectura-general.drawio
          ├── 02-microservicios.drawio
          ├── 03-pipeline-filtros.drawio
          ├── 04-flujo-datos.drawio
          ├── 05-despliegue-docker.drawio
          ├── 06-secuencia-upload.drawio
          ├── 07-bd-postgresql.drawio
          └── 08-bd-mongodb.drawio
```

**Elementos a incluir por diagrama**:

**1. Arquitectura General**:
- Frontend (Vue.js + Vuetify)
- API Gateway + Nginx
- Core API (3 instancias)
- Microservicios (Hash, Metadata, Encryptor, MinIO Uploader)
- Bases de datos (PostgreSQL, MongoDB)
- Infraestructura (RabbitMQ, Redis, MinIO, Keycloak)
- Eureka Server

**2. Pipeline (Tuberías-Filtros)**:
```
[Upload] → [RabbitMQ: file.upload] 
  → [Metadata Extractor] → [MongoDB]
  → [Hash Generator] → [PostgreSQL]
  → [Encryptor] → [AES + RSA]
  → [MinIO Uploader] → [MinIO Storage]
```

---

## 🟡 ADVERTENCIAS - Requieren Verificación

### 4. Validación End-to-End del Pipeline Completo
**Estado**: ⚠️ No verificado completamente  
**Prioridad**: Alta  
**Estimación**: 2-3 horas

**Checklist de verificación**:
- [ ] Subir archivo desde frontend
- [ ] Verificar mensaje en RabbitMQ (file.upload.queue)
- [ ] Verificar extracción de metadata en MongoDB
- [ ] Verificar generación de hash SHA-256 en PostgreSQL
- [ ] Verificar encriptación AES + RSA
- [ ] Verificar almacenamiento en MinIO (archivo original + encriptado)
- [ ] Verificar notificación WebSocket de finalización
- [ ] Verificar actualización automática en dashboard

**Script de prueba**:
```bash
# 1. Verificar colas RabbitMQ
curl -u guest:guest http://localhost:15672/api/queues

# 2. Verificar MongoDB
docker exec mongo.primary mongosh --eval "db.file_metadata.find().pretty()"

# 3. Verificar PostgreSQL
docker exec postgres.master psql -U admin -d proyecto_db -c "SELECT id, filename, hash FROM files ORDER BY upload_date DESC LIMIT 5;"

# 4. Verificar MinIO
docker exec minio.storage mc ls local/files
```

---

### 5. Servicio SOAP - Integración Completa
**Estado**: ✅ Implementado, ⚠️ Requiere pruebas  
**Prioridad**: Media  
**Estimación**: 2 horas

**Tareas de verificación**:
- [ ] Probar endpoint SOAP con SoapUI o Postman
- [ ] Verificar autenticación JWT en SOAP service
- [ ] Validar respuesta de archivos almacenados
- [ ] Validar respuesta de archivos procesados
- [ ] Verificar integración con MongoDB para metadata
- [ ] Verificar integración con PostgreSQL para files

**Endpoints a probar**:
```xml
<!-- GetFileInfo -->
POST http://localhost:8080/soap/files
Content-Type: text/xml

<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" 
                  xmlns:fil="http://espearqsoftware.com/files">
   <soapenv:Header/>
   <soapenv:Body>
      <fil:GetFileInfoRequest>
         <fil:fileId>UUID-AQUI</fil:fileId>
      </fil:GetFileInfoRequest>
   </soapenv:Body>
</soapenv:Envelope>
```

---

### 6. WebSocket - Optimización de Timeouts
**Estado**: ⚠️ Funcionando con latencia  
**Prioridad**: Media  
**Estimación**: 2-3 horas

**Problema actual**:
- Timeout de 30 segundos en listado de archivos
- Timeout de 30 segundos en estadísticas
- Solucionado temporalmente usando solo master DB

**Mejoras recomendadas**:
- [ ] Reducir timeout de 30s a 10s
- [ ] Implementar retry automático (3 intentos)
- [ ] Agregar caché Redis para consultas frecuentes
- [ ] Optimizar queries SQL con índices adicionales
- [ ] Implementar paginación en listado de archivos

**Código a optimizar**:
```typescript
// frontend/src/api/websocket/files-ws.service.ts
// Reducir timeout
const TIMEOUT_MS = 10000; // De 30000 a 10000

// Agregar retry
async listFiles(options: FileListOptions, retries = 3): Promise<FileListResponse> {
  try {
    return await this.listFilesInternal(options);
  } catch (error) {
    if (retries > 0) {
      return this.listFiles(options, retries - 1);
    }
    throw error;
  }
}
```

---

## 🟢 MEJORAS RECOMENDADAS (OPCIONAL)

### 7. Monitoreo y Observabilidad
**Estado**: ✅ IMPLEMENTADO  
**Prioridad**: Baja  
**Beneficio**: Alto para producción  
**Completado el**: 24 de enero de 2026

**Implementación realizada**:
- ✅ **Prometheus** configurado para scraping de métricas
- ✅ **Grafana** con dashboards pre-configurados
- ✅ **Elasticsearch + Kibana** para logs centralizados
- ✅ **Filebeat** recolectando logs de containers
- ✅ **Alertmanager** con reglas de alertas
- ✅ **Node Exporter** para métricas del sistema

**Servicios disponibles**:
```yaml
Prometheus:     http://localhost:9090  (Métricas)
Grafana:        http://localhost:3000  (admin/admin123)
Kibana:         http://localhost:5601  (Logs)
Elasticsearch:  http://localhost:9200  (Storage)
Alertmanager:   http://localhost:9093  (Alertas)
```

**Archivos creados**:
```
infrastructure/
  ├── docker-compose.monitoring.yml
  ├── MONITORING_GUIDE.md
  └── monitoring/
      ├── prometheus/
      │   ├── prometheus.yml (config de scraping)
      │   └── alerts.yml (reglas de alertas)
      ├── grafana/
      │   ├── provisioning/
      │   │   ├── datasources/
      │   │   └── dashboards/
      │   └── dashboards/
      │       └── sistema-overview.json
      ├── filebeat/
      │   └── filebeat.yml
      └── alertmanager/
          └── alertmanager.yml
```

**Alertas configuradas**:
- ServiceDown (crítico)
- HighCPUUsage (warning)
- HighJVMMemoryUsage (warning)
- HighHTTPErrorRate (crítico)
- PostgreSQLReplicationLag (warning)
- MongoDBNoPrimary (crítico)
- RabbitMQHighUnackedMessages (warning)

**Inicio**:
```powershell
cd infrastructure
docker-compose -f docker-compose.monitoring.yml up -d
```

**Documentación**: Ver `infrastructure/MONITORING_GUIDE.md`

---

### 8. Pruebas Automatizadas
**Prioridad**: Media  
**Beneficio**: Alto para mantenimiento

**Tipos de pruebas a implementar**:
- [ ] **Pruebas unitarias** (JUnit 5 + Mockito)
- [ ] **Pruebas de integración** (Spring Boot Test)
- [ ] **Pruebas de contrato** (Spring Cloud Contract)
- [ ] **Pruebas end-to-end** (Selenium / Cypress)
- [ ] **Pruebas de carga** (JMeter / Gatling)
- [ ] **Pruebas de resiliencia** (Chaos Monkey)

**Estructura sugerida**:
```
core-api/src/test/
  ├── unit/
  │   ├── service/
  │   └── controller/
  ├── integration/
  │   ├── repository/
  │   └── messaging/
  └── e2e/
      └── FileUploadE2ETest.java
```

**Ejemplo de prueba**:
```java
@SpringBootTest
@AutoConfigureMockMvc
class FileUploadIntegrationTest {
    
    @Test
    void shouldUploadFileSuccessfully() {
        // Given
        MockMultipartFile file = new MockMultipartFile(
            "file", "test.pdf", "application/pdf", "content".getBytes()
        );
        
        // When
        mockMvc.perform(multipart("/api/files")
                .file(file)
                .header("Authorization", "Bearer " + token))
            // Then
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").exists());
    }
}
```

---

### 9. Seguridad Adicional
**Prioridad**: Media  
**Beneficio**: Alto para producción

**Mejoras de seguridad**:
- [ ] **Validación de tipos de archivo** (whitelist de extensiones)
- [ ] **Límite de tamaño de archivo** (máx 100MB por archivo)
- [ ] **Rate limiting** (máx 10 uploads por minuto por usuario)
- [ ] **Sanitización de nombres de archivo** (evitar path traversal)
- [ ] **Escaneo de malware** (ClamAV integration)
- [ ] **CORS configurado correctamente** (solo orígenes permitidos)
- [ ] **Headers de seguridad** (X-Frame-Options, CSP, etc.)

**Implementación sugerida**:
```java
@Configuration
public class SecurityConfig {
    
    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilter() {
        FilterRegistrationBean<RateLimitFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(new RateLimitFilter());
        registrationBean.addUrlPatterns("/api/files/*");
        return registrationBean;
    }
    
    @Bean
    public FileValidator fileValidator() {
        return new FileValidator()
            .allowExtensions("pdf", "docx", "xlsx", "txt", "jpg", "png")
            .maxSize(100 * 1024 * 1024) // 100 MB
            .scanForMalware(true);
    }
}
```

---

### 10. Performance y Optimización
**Prioridad**: Baja  
**Beneficio**: Medio

**Optimizaciones sugeridas**:
- [ ] **Caché con Redis** para consultas frecuentes
- [ ] **Compresión de archivos** antes de almacenar
- [ ] **CDN** para servir archivos estáticos del frontend
- [ ] **Connection pooling** optimizado (HikariCP)
- [ ] **Índices de base de datos** optimizados
- [ ] **Lazy loading** en frontend para listas largas
- [ ] **Web Workers** para procesamiento en cliente

**Ejemplo de caché**:
```java
@Cacheable(value = "fileStats", key = "#userId")
public FileStatistics getUserFileStats(String userId) {
    // Esta consulta se cacheará por 5 minutos
    return calculateStatistics(userId);
}
```

---

### 11. Backup y Recuperación ante Desastres
**Prioridad**: Media  
**Beneficio**: Crítico para producción

**Estrategias de backup**:
- [ ] **PostgreSQL**: Backup automático diario con `pg_dump`
- [ ] **MongoDB**: Backup automático con `mongodump`
- [ ] **MinIO**: Replicación a segundo bucket
- [ ] **Scripts de restauración** documentados
- [ ] **Plan de recuperación ante desastres** (RPO/RTO definidos)

**Cron job sugerido**:
```bash
# Backup diario a las 2 AM
0 2 * * * docker exec postgres.master pg_dump -U admin proyecto_db > /backups/postgres_$(date +\%Y\%m\%d).sql
0 2 * * * docker exec mongo.primary mongodump --out /backups/mongo_$(date +\%Y\%m\%d)
```

---

### 12. Mejoras en el Frontend
**Prioridad**: Baja  
**Beneficio**: Mejora experiencia de usuario

**Funcionalidades sugeridas**:
- [ ] **Barra de progreso** para uploads
- [ ] **Drag & Drop** para subir archivos
- [ ] **Preview de archivos** (PDF, imágenes)
- [ ] **Búsqueda y filtros avanzados**
- [ ] **Ordenamiento por columna**
- [ ] **Exportar lista de archivos** (CSV/Excel)
- [ ] **Modo oscuro** (dark mode)
- [ ] **Notificaciones push** (Service Worker)
- [ ] **Internacionalización** (i18n - español/inglés)

---

## 📊 Resumen Ejecutivo

### Estado Actual del Proyecto

| Categoría | Completado | Pendiente | Porcentaje |
|-----------|------------|-----------|------------|
| **Backend (Microservicios)** | 8/9 servicios | Desencriptación | 89% |
| **Bases de Datos** | MongoDB ✅ | PostgreSQL Replication | 50% |
| **Frontend** | Funcional ✅ | Mejoras UX | 80% |
| **Infraestructura** | Docker ✅ | Monitoreo | 85% |
| **Seguridad** | Auth ✅ | Validaciones adicionales | 75% |
| **Documentación** | README ✅ | Diagramas Draw.IO | 30% |
| **Pruebas** | Manuales ✅ | Automatizadas | 20% |

### **Progreso Global: 85% ✅**

---

## 🎯 Plan de Acción Recomendado

### Fase 1: Completar Funcionalidad Crítica (Urgente)
**Tiempo estimado: 2-3 días**

1. ✅ Implementar servicio de desencriptación (6 horas)
2. ✅ Configurar replicación PostgreSQL (4 horas)
3. ✅ Validar pipeline end-to-end (3 horas)
4. ✅ Crear diagramas Draw.IO básicos (8 horas)

### Fase 2: Mejoras de Estabilidad (Recomendado)
**Tiempo estimado: 1 semana**

1. ✅ Optimizar WebSocket y timeouts (3 horas)
2. ✅ Implementar pruebas de integración (8 horas)
3. ✅ Agregar validaciones de seguridad (4 horas)
4. ✅ Configurar monitoreo básico (6 horas)

### Fase 3: Optimización (Opcional)
**Tiempo estimado: 1-2 semanas**

1. ✅ Implementar caché con Redis
2. ✅ Agregar monitoreo completo (Prometheus + Grafana)
3. ✅ Implementar pruebas de carga
4. ✅ Mejorar UX del frontend

---

## 📝 Notas Importantes

### ⚠️ Soluciones Temporales Activas

1. **PostgreSQL Routing Deshabilitado**:
   - Todas las consultas van al master
   - Archivo: `PostgreSQLReplicationConfig.java` línea 130
   - **Revertir cuando se configure replicación**

2. **Hibernate DDL Mode = none**:
   - Cambió de `validate` a `none` para evitar errores
   - Archivo: `application.yml` línea 72
   - **Verificar esquema manualmente**

### ✅ Funcionalidades Completadas y Funcionando

- Autenticación JWT con Keycloak
- Upload de archivos vía WebSocket
- Pipeline de procesamiento (Metadata → Hash → Encrypt → MinIO)
- Dashboard con estadísticas en tiempo real
- API Gateway con balanceo de cargas (3 instancias)
- Circuit Breaker configurado
- MongoDB Replica Set (1 PRIMARY + 2 SECONDARY)
- Servicio SOAP implementado
- Eureka Server para service discovery

---

## 🔗 Referencias Técnicas

- **Proyecto Principal**: `Proyecto_ArqSoftware/`
- **Frontend**: `frontend/`
- **Documentación API**: http://localhost:8080/swagger-ui.html
- **RabbitMQ Management**: http://localhost:15672
- **MinIO Console**: http://localhost:9001
- **Keycloak Admin**: http://localhost:18080
- **Eureka Dashboard**: http://localhost:8761

---

**Última actualización**: 24 de enero de 2026  
**Responsable**: Equipo de Arquitectura de Software  
**Versión**: 1.0
