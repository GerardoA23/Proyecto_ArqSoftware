# Guía de Pruebas del Pipeline de Procesamiento de Archivos

## 📋 Requisitos Previos

Asegúrate de que toda la infraestructura esté corriendo:

```powershell
docker ps
```

Debes ver:
- ✅ postgres.db (Puerto 5432)
- ✅ mongo.db (Puerto 27017)
- ✅ rabbitmq.message (Puertos 5672, 15672)
- ✅ redis.cache (Puerto 6379)
- ✅ minio.storage (Puertos 9000, 9001)
- ✅ keycloak.identity (Puerto 18080)

---

## 🚀 Paso 1: Iniciar Todos los Microservicios

Ejecuta el script de inicio:

```powershell
.\start-pipeline-services.ps1
```

Esto abrirá 5 terminales con los siguientes servicios:
1. **Core API** (8081) - Recibe archivos por WebSocket
2. **Metadata Extractor** (8082) - Extrae metadatos con Apache Tika
3. **Hash Generator** (8083) - Calcula SHA-256
4. **Encryptor** (8084) - Encripta con AES-GCM + RSA
5. **MinIO Uploader** (8085) - Sube a MinIO y limpia base de datos

---

## 📤 Paso 2: Subir un Archivo

1. Abre el cliente WebSocket:
   ```
   core-api\websocket-client-example.html
   ```

2. En el navegador:
   - Click en **"Conectar"** (se conectará a ws://localhost:8081)
   - Click en **"Seleccionar archivo"**
   - Elige cualquier archivo (PDF, imagen, documento)
   - Click en **"Subir Archivo"**

---

## 👀 Paso 3: Observar el Pipeline

### En las Terminales de los Microservicios

Verás logs en orden:

**Terminal Core API:**
```
Published file to pipeline: fileId=xxx, stage=METADATA_EXTRACTION
```

**Terminal Metadata Extractor:**
```
Received file for metadata extraction: fileId=xxx
Metadata extraction successful: fileId=xxx, time=XXXms
```

**Terminal Hash Generator:**
```
Received file for hash generation: fileId=xxx
Hash generation successful: fileId=xxx, hash=abc123..., time=XXXms
```

**Terminal Encryptor:**
```
Received file for encryption: fileId=xxx
Encryption successful: fileId=xxx, size=XXKindB, time=XXXms
```

**Terminal MinIO Uploader:**
```
Received file for storage: fileId=xxx
Upload successful: fileId=xxx, original=http://..., encrypted=http://...
```

### En el Cliente WebSocket

Recibirás notificaciones en tiempo real sobre el progreso del archivo.

---

## 🔍 Paso 4: Verificar Resultados

### 4.1 PostgreSQL - Tabla files

```sql
SELECT id, filename, status, hash, 
       original_url, encrypted_url, 
       current_pipeline_stage,
       processing_started_at, processing_completed_at
FROM files 
ORDER BY upload_date DESC 
LIMIT 5;
```

Debes ver:
- ✅ `status` = 'COMPLETED'
- ✅ `hash` con valor SHA-256
- ✅ `original_url` apuntando a MinIO
- ✅ `encrypted_url` apuntando a MinIO
- ✅ `current_pipeline_stage` = 'COMPLETED'
- ✅ `file_data` = NULL (liberado después de subir a MinIO)

### 4.2 PostgreSQL - Tabla file_processing_logs

```sql
SELECT file_id, stage, status, message, processing_time_ms, retry_count
FROM file_processing_logs
WHERE file_id = 'xxx'
ORDER BY created_at;
```

Debes ver 4 registros con `status = 'SUCCESS'`:
1. METADATA_EXTRACTION
2. HASH_GENERATION
3. ENCRYPTION
4. STORAGE

### 4.3 MongoDB - Colección file_metadata

```javascript
db.file_metadata.find({ fileId: "xxx" }).pretty()
```

Debes ver metadatos extraídos según el tipo de archivo:
- **Imágenes**: width, height, cameraModel, gpsLatitude, gpsLongitude
- **PDFs**: pageCount, author, title, createdDate, modifiedDate
- **Videos**: duration, codec, bitrate, resolution

### 4.4 RabbitMQ Management

Abre: http://localhost:15672 (admin / admin123)

1. Ve a **Queues**
2. Verás las colas del pipeline:
   - `file.processing.queue`
   - `file.hash.queue`
   - `file.encryption.queue`
   - `file.storage.queue`
   - `file.notifications.queue`

3. Las colas DLQ (Dead Letter Queues):
   - `file.processing.dlq`
   - `file.hash.dlq`
   - `file.encryption.dlq`
   - `file.storage.dlq`

4. Todos los mensajes deben haber sido procesados (Ready = 0)

### 4.5 MinIO Storage

Abre: http://localhost:9001 (minioadmin / minioadmin123)

1. Ve a **Buckets**
2. Verás dos buckets:
   - **original-files**: Archivos originales organizados por userId/fileId
   - **encrypted-files**: Archivos encriptados organizados por userId/fileId-encrypted

3. Descarga ambos archivos para verificar:
   - El original debe ser idéntico al subido
   - El encriptado debe ser ilegible (binario encriptado)

---

## 🧪 Paso 5: Pruebas de Error

### 5.1 Probar Retry con Dead Letter Queue

Para simular un error, detén temporalmente uno de los microservicios:

1. Cierra la terminal de **Hash Generator** (Ctrl+C)
2. Sube un archivo por WebSocket
3. Observa en RabbitMQ Management:
   - El mensaje quedará en `file.hash.queue`
   - Después de 3 reintentos (3s, 6s, 12s) irá a `file.hash.dlq`

4. Reinicia Hash Generator:
   ```powershell
   cd hash-generator-service
   mvn spring-boot:run
   ```

5. En RabbitMQ, puedes mover el mensaje manualmente de DLQ a la cola original para reprocesarlo

### 5.2 Verificar Logs de Errores

```sql
SELECT file_id, stage, status, message, error_details, retry_count
FROM file_processing_logs
WHERE status = 'FAILED'
ORDER BY created_at DESC;
```

---

## 📊 Paso 6: Consultas de Monitoreo

### Tiempo promedio por etapa

```sql
SELECT stage, 
       AVG(processing_time_ms) as avg_time_ms,
       COUNT(*) as total_processed
FROM file_processing_logs
WHERE status = 'SUCCESS'
GROUP BY stage;
```

### Tasa de éxito/fallo

```sql
SELECT stage, status, COUNT(*) as count
FROM file_processing_logs
GROUP BY stage, status
ORDER BY stage, status;
```

### Archivos en proceso

```sql
SELECT id, filename, current_pipeline_stage, 
       EXTRACT(EPOCH FROM (NOW() - processing_started_at)) as seconds_in_process
FROM files
WHERE status = 'PROCESSING'
ORDER BY processing_started_at;
```

### Intentos fallidos por archivo

```sql
SELECT file_id, stage, COUNT(*) as failed_attempts
FROM file_processing_logs
WHERE status IN ('FAILED', 'RETRYING')
GROUP BY file_id, stage
HAVING COUNT(*) > 1;
```

---

## 🎯 Resultados Esperados

Después de subir un archivo de prueba:

1. **PostgreSQL files**:
   - Status: COMPLETED
   - Hash: SHA-256 de 64 caracteres
   - URLs: Apuntando a MinIO
   - file_data: NULL (liberado)

2. **PostgreSQL file_processing_logs**:
   - 4 registros con SUCCESS
   - Tiempos de procesamiento registrados
   - Sin reintentos (retry_count = 0)

3. **MongoDB file_metadata**:
   - Metadatos extraídos según tipo de archivo
   - Información de EXIF si es imagen
   - Propiedades del documento si es PDF

4. **RabbitMQ**:
   - Todas las colas vacías (Ready = 0)
   - Sin mensajes en DLQs

5. **MinIO**:
   - Archivo original en bucket `original-files`
   - Archivo encriptado en bucket `encrypted-files`

---

## 🔧 Troubleshooting

### Error: "Unable to connect to database"
- Verifica que PostgreSQL esté corriendo: `docker ps | grep postgres`
- Verifica credenciales en `application.yml`

### Error: "Connection refused to RabbitMQ"
- Verifica que RabbitMQ esté corriendo: `docker ps | grep rabbitmq`
- Intenta acceder a http://localhost:15672

### Error: "Bucket does not exist"
- MinIO creará los buckets automáticamente en el primer upload
- Verifica credenciales en `application.yml` del minio-uploader-service

### Archivo queda en PROCESSING
- Revisa logs de los microservicios para ver dónde falló
- Consulta `file_processing_logs` para ver errores específicos
- Verifica que todos los servicios estén corriendo

---

## 🎉 Conclusión

Si todos los pasos funcionan correctamente, has validado:

✅ **Módulo 1**: WebSocket upload con notificaciones en tiempo real  
✅ **Módulo 2**: Pipeline de 4 etapas con procesamiento distribuido  
✅ **PostgreSQL**: Almacenamiento transaccional con auditoría  
✅ **MongoDB**: Almacenamiento de metadatos flexibles  
✅ **RabbitMQ**: Orquestación con reintentos y DLQ  
✅ **MinIO**: Almacenamiento de objetos con archivos originales y encriptados  
✅ **Clean Architecture**: Separación por capas en cada microservicio  

¡Pipeline completo funcionando! 🚀
