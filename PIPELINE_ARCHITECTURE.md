# 📊 MÓDULO 2: Pipeline-Filtros - Arquitectura e Implementación

## 🎯 Objetivo
Implementar un sistema de procesamiento de archivos mediante Pipeline-Filtros con 4 microservicios independientes que procesan archivos de manera secuencial utilizando RabbitMQ como cola de mensajes.

---

## 🏗️ Arquitectura General

```
┌─────────────┐      ┌──────────────────────────────────────────────────────────┐
│  CORE-API   │      │                    RABBITMQ                                │
│  (8081)     │─────▶│  file.processing.queue → file.hash.queue →                │
└─────────────┘      │  file.encryption.queue → file.storage.queue               │
                     └──────────────────────────────────────────────────────────┘
                               │              │              │              │
                               ▼              ▼              ▼              ▼
                     ┌─────────────┐┌─────────────┐┌─────────────┐┌─────────────┐
                     │  METADATA   ││    HASH     ││  ENCRYPTOR  ││   MINIO     │
                     │  EXTRACTOR  ││  GENERATOR  ││  SERVICE    ││  UPLOADER   │
                     │   (8082)    ││   (8083)    ││   (8084)    ││   (8085)    │
                     └─────────────┘└─────────────┘└─────────────┘└─────────────┘
                            │              │              │              │
                            ▼              ▼              ▼              ▼
                     ┌─────────────┐┌─────────────┐┌─────────────┐┌─────────────┐
                     │  MongoDB    ││ PostgreSQL  ││ PostgreSQL  ││   MinIO     │
                     │  metadata   ││  file_hash  ││  aes_key    ││  buckets    │
                     └─────────────┘└─────────────┘└─────────────┘└─────────────┘
```

---

## 📋 Flujo Completo del Pipeline

### 1. Usuario → WebSocket → CORE-API
```java
// FileService.uploadFile()
- Archivo guardado en PostgreSQL (files.file_data)
- Estado: PENDING
- Mensaje publicado a RabbitMQ:
  {
    fileId: "uuid",
    userId: "123",
    filename: "doc.pdf",
    contentType: "application/pdf",
    size: 1024000
  }
```

### 2. METADATA-EXTRACTOR-SERVICE (Puerto 8082)
**Consumer:** `file.processing.queue`

**Proceso:**
1. Lee archivo desde PostgreSQL por fileId
2. Extrae metadata usando Apache Tika y Metadata Extractor
3. Guarda en MongoDB:
```json
{
  "fileId": "uuid",
  "filename": "documento.pdf",
  "contentType": "application/pdf",
  "size": 2048576,
  "extractedMetadata": {
    "documentMetadata": {
      "pages": 10,
      "author": "John Doe",
      "creationDate": "2026-01-23T10:30:00"
    }
  },
  "extractedAt": "2026-01-23T11:00:00"
}
```
4. Registra en file_processing_logs: METADATA_EXTRACTION - SUCCESS
5. Publica a: `file.hash.queue`

**Retry:** 3 intentos con backoff exponencial (3s, 6s, 12s)
**DLQ:** `file.processing.dlq` si falla después de 3 intentos

---

### 3. HASH-GENERATOR-SERVICE (Puerto 8083)
**Consumer:** `file.hash.queue`

**Proceso:**
1. Lee archivo desde PostgreSQL por fileId
2. Genera hash SHA-256 del archivo
3. Actualiza PostgreSQL:
```sql
UPDATE files 
SET hash = 'sha256_hash_here',
    current_pipeline_stage = 'HASH_GENERATION'
WHERE id = 'file_id';
```
4. Registra en file_processing_logs: HASH_GENERATION - SUCCESS
5. Publica a: `file.encryption.queue`

**Retry:** 3 intentos
**DLQ:** `file.hash.dlq`

---

### 4. ENCRYPTOR-SERVICE (Puerto 8084)
**Consumer:** `file.encryption.queue`

**Proceso:**
1. Lee archivo desde PostgreSQL por fileId
2. Genera clave AES-256 aleatoria
3. Encripta archivo con AES-GCM
4. Encripta clave AES con RSA-2048 pública
5. Guarda clave encriptada en PostgreSQL:
```sql
UPDATE files 
SET encrypted_aes_key = 'base64_encrypted_key',
    current_pipeline_stage = 'ENCRYPTION'
WHERE id = 'file_id';
```
6. Registra en file_processing_logs: ENCRYPTION - SUCCESS
7. Publica a: `file.storage.queue` con:
```json
{
  "fileId": "uuid",
  "originalFileData": byte[],
  "encryptedFileData": byte[],
  "encryptedAesKey": "encrypted_key"
}
```

**Retry:** 3 intentos
**DLQ:** `file.encryption.dlq`

---

### 5. MINIO-UPLOADER-SERVICE (Puerto 8085)
**Consumer:** `file.storage.queue`

**Proceso:**
1. Recibe archivo original + encriptado del mensaje
2. Sube a MinIO:
   - Archivo original → `original-files/{fileId}`
   - Archivo encriptado → `encrypted-files/{fileId}`
3. Actualiza PostgreSQL:
```sql
UPDATE files 
SET original_url = 'http://minio:9000/original-files/uuid',
    encrypted_url = 'http://minio:9000/encrypted-files/uuid',
    status = 'COMPLETED',
    current_pipeline_stage = 'COMPLETED',
    processing_completed_at = NOW(),
    file_data = NULL  -- Opcional: limpiar para ahorrar espacio
WHERE id = 'file_id';
```
4. Registra en file_processing_logs: STORAGE - SUCCESS
5. Publica a: `file.notifications.queue`

**Retry:** 3 intentos
**DLQ:** `file.storage.dlq`

---

### 6. CORE-API → WebSocket Notification
**Consumer:** `file.notifications.queue`

**Proceso:**
1. Recibe mensaje de completado
2. Notifica vía WebSocket a clientes conectados:
```javascript
// Topic: /topic/file/notifications
{
  "fileId": "uuid",
  "filename": "documento.pdf",
  "status": "COMPLETED",
  "originalUrl": "http://minio:9000/...",
  "encryptedUrl": "http://minio:9000/...",
  "timestamp": "2026-01-23T11:05:00"
}
```

---

## 🛠️ Configuración RabbitMQ

### Colas Principales
```java
// Core-API → Metadata Extractor
file.processing.queue → file.processing.dlq

// Metadata → Hash Generator
file.hash.queue → file.hash.dlq

// Hash → Encryptor
file.encryption.queue → file.encryption.dlq

// Encryptor → MinIO Uploader
file.storage.queue → file.storage.dlq

// MinIO → Core-API (Notifications)
file.notifications.queue (sin DLQ)
```

### Configuración de Reintentos
```yaml
spring:
  rabbitmq:
    listener:
      simple:
        retry:
          enabled: true
          initial-interval: 3000  # 3 segundos
          max-attempts: 3
          multiplier: 2.0         # Backoff exponencial
          max-interval: 10000     # Máximo 10 segundos
```

---

## 📦 Microservicios

### 1. metadata-extractor-service (Puerto 8082)

**Dependencias clave:**
```xml
<dependency>
    <groupId>org.apache.tika</groupId>
    <artifactId>tika-core</artifactId>
    <version>2.9.1</version>
</dependency>
<dependency>
    <groupId>com.drewnoakes</groupId>
    <artifactId>metadata-extractor</artifactId>
    <version>2.18.0</version>
</dependency>
```

**Consumer:**
```java
@RabbitListener(queues = "file.processing.queue")
public void processFile(FileProcessingMessage message) {
    // 1. Fetch file from PostgreSQL
    // 2. Extract metadata (Tika + Metadata Extractor)
    // 3. Save to MongoDB
    // 4. Log processing
    // 5. Publish to file.hash.queue
}
```

---

### 2. hash-generator-service (Puerto 8083)

**Consumer:**
```java
@RabbitListener(queues = "file.hash.queue")
public void generateHash(FileProcessingMessage message) {
    // 1. Fetch file from PostgreSQL
    // 2. Generate SHA-256 hash
    // 3. Update PostgreSQL with hash
    // 4. Log processing
    // 5. Publish to file.encryption.queue
}
```

---

### 3. encryptor-service (Puerto 8084)

**Dependencias:**
```xml
<dependency>
    <groupId>org.bouncycastle</groupId>
    <artifactId>bcprov-jdk15on</artifactId>
    <version>1.70</version>
</dependency>
```

**Consumer:**
```java
@RabbitListener(queues = "file.encryption.queue")
public void encryptFile(FileProcessingMessage message) {
    // 1. Fetch file from PostgreSQL
    // 2. Generate AES-256 key
    // 3. Encrypt file with AES-GCM
    // 4. Encrypt AES key with RSA-2048
    // 5. Save encrypted key to PostgreSQL
    // 6. Log processing
    // 7. Publish to file.storage.queue (with file data)
}
```

---

### 4. minio-uploader-service (Puerto 8085)

**Dependencias:**
```xml
<dependency>
    <groupId>io.minio</groupId>
    <artifactId>minio</artifactId>
    <version>8.5.7</version>
</dependency>
```

**Consumer:**
```java
@RabbitListener(queues = "file.storage.queue")
public void uploadToMinio(FileProcessingMessage message) {
    // 1. Upload original file to MinIO: /original-files/{fileId}
    // 2. Upload encrypted file to MinIO: /encrypted-files/{fileId}
    // 3. Update PostgreSQL with URLs
    // 4. Optionally delete file_data column
    // 5. Log processing
    // 6. Publish to file.notifications.queue
}
```

---

## 🔍 Tracking y Monitoring

### Tabla: file_processing_logs
```sql
SELECT 
    file_id,
    stage,
    status,
    processing_time_ms,
    retry_count,
    created_at
FROM file_processing_logs
WHERE file_id = 'uuid'
ORDER BY created_at;
```

**Resultado ejemplo:**
```
file_id | stage                | status  | time_ms | retry | created_at
--------|---------------------|---------|---------|-------|-------------------
uuid-1  | METADATA_EXTRACTION | SUCCESS | 450     | 0     | 2026-01-23 10:00:00
uuid-1  | HASH_GENERATION     | SUCCESS | 230     | 0     | 2026-01-23 10:00:05
uuid-1  | ENCRYPTION          | SUCCESS | 1250    | 0     | 2026-01-23 10:00:10
uuid-1  | STORAGE             | SUCCESS | 890     | 0     | 2026-01-23 10:00:15
```

---

## 🚀 Despliegue

### 1. Iniciar Infraestructura
```powershell
# RabbitMQ, PostgreSQL, MongoDB, MinIO
cd infrastructure
docker-compose up -d
```

### 2. Iniciar Core-API
```powershell
cd core-api
mvn spring-boot:run
```

### 3. Iniciar Microservicios Pipeline
```powershell
# Terminal 1: Metadata Extractor
cd metadata-extractor-service
mvn spring-boot:run

# Terminal 2: Hash Generator
cd hash-generator-service
mvn spring-boot:run

# Terminal 3: Encryptor
cd encryptor-service
mvn spring-boot:run

# Terminal 4: MinIO Uploader
cd minio-uploader-service
mvn spring-boot:run
```

---

## 📊 Métricas y Logs

### Ver logs de procesamiento
```sql
-- Archivos en proceso
SELECT id, filename, current_pipeline_stage, status
FROM files
WHERE status = 'PROCESSING';

-- Estadísticas por etapa
SELECT 
    stage,
    COUNT(*) as total,
    AVG(processing_time_ms) as avg_time_ms,
    SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END) as failures
FROM file_processing_logs
GROUP BY stage;
```

### Dead Letter Queues (RabbitMQ Management)
```
http://localhost:15672

Queues:
- file.processing.dlq → Ver mensajes fallidos de Metadata Extractor
- file.hash.dlq       → Ver mensajes fallidos de Hash Generator
- file.encryption.dlq → Ver mensajes fallidos de Encryptor
- file.storage.dlq    → Ver mensajes fallidos de MinIO Uploader
```

---

## ⚠️ Manejo de Errores

### Estrategia de Reintentos
1. **Intento 1:** Inmediato (0s)
2. **Intento 2:** Después de 3 segundos
3. **Intento 3:** Después de 6 segundos
4. **Fallo definitivo:** Mensaje va a DLQ

### Dead Letter Queue (DLQ)
Cuando un mensaje falla después de 3 intentos:
1. Se mueve a la DLQ correspondiente
2. Se registra en `file_processing_logs` con status='FAILED'
3. Se actualiza `files.status='FAILED'`
4. Se envía notificación al usuario vía WebSocket

### Recuperación Manual
```java
// Endpoint REST para reprocesar desde DLQ
POST /api/admin/pipeline/retry/{fileId}
```

---

## 🔐 Seguridad

### Claves RSA
```bash
# Generar claves RSA-2048 (una vez)
openssl genrsa -out private_key.pem 2048
openssl rsa -in private_key.pem -outform PEM -pubout -out public_key.pem
```

Ubicación:
- `encryptor-service/src/main/resources/keys/public_key.pem`
- `decryptor-service/src/main/resources/keys/private_key.pem` (futuro)

---

## 📝 Siguientes Pasos

1. ✅ Entidades y DTOs creados
2. ✅ Configuración RabbitMQ con DLQ
3. ✅ Migración SQL V6
4. 🔄 Crear los 4 microservicios (en progreso)
5. ⏳ Actualizar FileService para iniciar pipeline
6. ⏳ Crear endpoints REST para monitoring
7. ⏳ Implementar desencriptación (microservicio adicional)

---

**Fecha:** 23 de enero de 2026
**Módulo:** Pipeline-Filtros (Módulo 2)
**Estado:** En Implementación
