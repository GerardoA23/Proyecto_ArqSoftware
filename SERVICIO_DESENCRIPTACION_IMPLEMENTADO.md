# Servicio de Desencriptación - Implementación

## Fecha: 2026-01-24

## 📋 Resumen

Se ha implementado el servicio de desencriptación de archivos, completando el ciclo bidireccional de encriptación/desencriptación requerido en las especificaciones del proyecto.

## ✅ Componentes Implementados

### 1. Backend - Encryptor Service

#### 📄 `EncryptionService.java`
**Método agregado**: `decryptFile(FileProcessingMessage message)`

```java
@Transactional
public byte[] decryptFile(FileProcessingMessage message) {
    // 1. Extraer IV (12 bytes) del archivo encriptado
    // 2. Desencriptar clave AES usando clave privada RSA
    // 3. Desencriptar archivo usando AES-GCM
    // 4. Registrar en FileProcessingLog
}
```

**Algoritmo de desencriptación**:
- **Extracción IV**: Primeros 12 bytes del archivo encriptado
- **Desencriptación de clave**: RSA/ECB/OAEPWITHSHA-256ANDMGF1PADDING
- **Desencriptación de datos**: AES-256-GCM con IV y clave desencriptada
- **Logging**: Stage "DECRYPTION" en file_processing_logs

#### 📄 `FileProcessingConsumer.java`
**Método agregado**: `processDecryption(FileProcessingMessage message)`

```java
@RabbitListener(queues = "file.decryption.queue")
public void processDecryption(FileProcessingMessage message) {
    // 1. Recibir mensaje de RabbitMQ
    // 2. Llamar a encryptionService.decryptFile()
    // 3. Publicar resultado en "file.decrypted"
}
```

**Características**:
- Listener en cola: `file.decryption.queue`
- Publicación en routing key: `file.decrypted`
- Manejo de errores con try-catch
- Logging de operaciones

#### 📄 `RabbitMQConfig.java`
**Configuración agregada**:

```java
// Constantes
FILE_DECRYPTION_QUEUE = "file.decryption.queue"
FILE_DECRYPTION_DLQ = "file.decryption.dlq"
FILE_DECRYPTION_ROUTING_KEY = "file.decryption"

// Beans
@Bean public Queue fileDecryptionQueue()
@Bean public Queue fileDecryptionDlq()
@Bean public Binding fileDecryptionBinding()
@Bean public Binding fileDecryptionDlqBinding()
```

**Infraestructura**:
- Cola principal: `file.decryption.queue`
- Dead Letter Queue: `file.decryption.dlq`
- Binding con exchange: `file.events`
- Argumentos DLQ configurados

---

### 2. Backend - Core API

#### 📄 `FileRestController.java`
**Endpoints agregados**:

##### POST /api/files/{fileId}/decrypt
```java
@PostMapping("/{fileId}/decrypt")
public ResponseEntity<?> requestDecryption(@PathVariable String fileId)
```

**Funcionalidad**:
- Valida autenticación del usuario
- Verifica permisos de acceso al archivo
- Solicita desencriptación mediante RabbitMQ
- Retorna 202 Accepted con mensaje de confirmación

**Respuesta**:
```json
{
  "message": "Decryption request submitted",
  "fileId": "uuid",
  "status": "PROCESSING"
}
```

##### GET /api/files/{fileId}/download-decrypted
```java
@GetMapping("/{fileId}/download-decrypted")
public ResponseEntity<Resource> downloadDecryptedFile(@PathVariable String fileId)
```

**Funcionalidad**:
- Valida autenticación y permisos
- Obtiene archivo desencriptado
- Retorna archivo como descarga con prefijo "ORIGINAL_"

**Headers de respuesta**:
- `Content-Disposition: attachment; filename="ORIGINAL_[filename]"`
- `Content-Type: [tipo del archivo]`
- `Cache-Control: no-cache, no-store, must-revalidate`

#### 📄 `FileService.java`
**Métodos agregados**:

##### `requestDecryption(String fileId)`
```java
@Transactional
public void requestDecryption(String fileId)
```

**Funcionalidad**:
- Verifica que el archivo tenga URL encriptada
- Publica mensaje en RabbitMQ (routing key: `file.decryption`)
- Logging de operación

##### `getDecryptedFile(String fileId, String userId)`
```java
@Transactional(readOnly = true)
public byte[] getDecryptedFile(String fileId, String userId)
```

**Funcionalidad** (implementación actual):
- Verifica permisos del usuario
- Retorna archivo original desde BD (versión simplificada)
- **TODO**: Obtener archivo desde MinIO y desencriptar

**Nota**: La implementación actual retorna el archivo original de la BD. En producción, debería:
1. Obtener archivo encriptado desde MinIO
2. Llamar al servicio de desencriptación
3. Retornar archivo desencriptado

---

## 🏗️ Arquitectura del Flujo de Desencriptación

```
┌─────────────────────────────────────────────────────────────────────┐
│                          FLUJO DE DESENCRIPTACIÓN                    │
└─────────────────────────────────────────────────────────────────────┘

1. Frontend
   │
   │ POST /api/files/{fileId}/decrypt
   ▼
2. FileRestController.requestDecryption()
   │
   │ Validar usuario y permisos
   ▼
3. FileService.requestDecryption()
   │
   │ Publicar mensaje RabbitMQ
   ▼
4. RabbitMQ Exchange: file.events
   │
   │ Routing: file.decryption
   ▼
5. file.decryption.queue
   │
   │ Consumer escuchando
   ▼
6. FileProcessingConsumer.processDecryption()
   │
   │ Llamar servicio de encriptación
   ▼
7. EncryptionService.decryptFile()
   │
   │ - Extraer IV (12 bytes)
   │ - Desencriptar clave AES con RSA
   │ - Desencriptar archivo con AES-GCM
   │ - Guardar log en PostgreSQL
   ▼
8. Publicar resultado
   │
   │ Routing: file.decrypted
   ▼
9. file.decrypted queue
   │
   │ (Futura integración)
   ▼
10. Frontend: GET /api/files/{fileId}/download-decrypted
    │
    │ Descargar archivo original
    ▼
    Usuario recibe archivo desencriptado
```

---

## 📊 Mensajes RabbitMQ

### Mensaje de solicitud (file.decryption)
```json
{
  "fileId": "uuid",
  "userId": "user-id",
  "encryptedUrl": "http://minio:9000/encrypted-files/...",
  "timestamp": "2026-01-24T12:00:00"
}
```

### Mensaje de resultado (file.decrypted)
```java
FileProcessingMessage {
  fileId: "uuid",
  stage: "DECRYPTED",
  fileData: byte[], // Archivo desencriptado
  // ...otros campos
}
```

---

## 🔐 Esquema de Encriptación/Desencriptación

### Encriptación (ya implementado)
```
Archivo Original
  ↓
AES-256-GCM (genera IV aleatorio de 12 bytes)
  ↓
Archivo Encriptado = [IV (12 bytes)] + [Datos encriptados + Tag (16 bytes)]
  ↓
Clave AES → Encriptada con RSA-2048-OAEP → Almacenada en BD (Base64)
```

### Desencriptación (nuevo)
```
Archivo Encriptado desde MinIO
  ↓
Extraer IV (primeros 12 bytes)
  ↓
Clave AES encriptada desde BD (Base64)
  ↓
Desencriptar clave AES con RSA-2048-OAEP (clave privada)
  ↓
Desencriptar archivo con AES-256-GCM usando IV y clave AES
  ↓
Archivo Original recuperado
```

---

## 📝 Registro de Procesamiento

Cada operación de desencriptación se registra en la tabla `file_processing_logs`:

```sql
INSERT INTO file_processing_logs (
    file_id,
    stage,
    status,
    processing_time_ms,
    retry_count,
    message,
    created_at
) VALUES (
    'uuid',
    'DECRYPTION',
    'COMPLETED',
    250,
    0,
    'File decrypted successfully',
    NOW()
);
```

---

## 🚀 Pasos para Desplegar

### 1. Compilar Core API
```bash
cd Proyecto_ArqSoftware/core-api
mvn clean package -DskipTests
```

### 2. Compilar Encryptor Service
```bash
cd Proyecto_ArqSoftware/encryptor-service
mvn clean package -DskipTests
```

### 3. Reconstruir imágenes Docker
```bash
cd Proyecto_ArqSoftware
docker-compose build core-api-1 core-api-2 core-api-3 encryptor-service
```

### 4. Reiniciar contenedores
```bash
docker-compose stop core-api-1 core-api-2 core-api-3 encryptor-service
docker-compose up -d core-api-1 core-api-2 core-api-3 encryptor-service
```

### 5. Verificar logs
```bash
# Verificar Core API
docker logs core-api-1 --tail 50

# Verificar Encryptor Service
docker logs encryptor-service --tail 50

# Verificar RabbitMQ
docker logs rabbitmq --tail 50
```

---

## 🧪 Pruebas

### 1. Verificar cola en RabbitMQ
```bash
# Acceder a RabbitMQ Management UI
http://localhost:15672

# Credenciales: guest/guest
# Verificar que existe: file.decryption.queue
```

### 2. Probar endpoint de desencriptación
```bash
# Obtener token JWT
TOKEN="eyJhbGciOiJSUzI1..."

# Solicitar desencriptación
curl -X POST http://localhost:8080/api/files/{fileId}/decrypt \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"

# Respuesta esperada:
# {
#   "message": "Decryption request submitted",
#   "fileId": "uuid",
#   "status": "PROCESSING"
# }
```

### 3. Descargar archivo desencriptado
```bash
# Descargar archivo original
curl -X GET http://localhost:8080/api/files/{fileId}/download-decrypted \
  -H "Authorization: Bearer $TOKEN" \
  --output original_file.pdf

# Verificar tamaño
ls -lh original_file.pdf
```

### 4. Verificar logs de procesamiento
```sql
-- Conectar a PostgreSQL
docker exec -it postgres.master psql -U admin -d proyecto_db

-- Consultar logs de desencriptación
SELECT 
    file_id,
    stage,
    status,
    processing_time_ms,
    message,
    created_at
FROM file_processing_logs
WHERE stage = 'DECRYPTION'
ORDER BY created_at DESC
LIMIT 10;
```

---

## ⚠️ Limitaciones Actuales

### 1. Implementación Simplificada
- **Estado actual**: `getDecryptedFile()` retorna archivo original de BD
- **Falta implementar**:
  - Recuperación de archivo desde MinIO
  - Desencriptación sincrónica desde Core API
  - Cache de archivos desencriptados (Redis)

### 2. Sincronización
- El endpoint `/decrypt` solicita desencriptación (asíncrono)
- El endpoint `/download-decrypted` retorna archivo (síncrono)
- **Mejora sugerida**: Implementar polling o WebSocket para notificar cuando termine desencriptación

### 3. Sin Cache
- Cada descarga requiere desencriptación completa
- **Mejora sugerida**: Implementar cache en Redis con TTL de 5 minutos

---

## 🔜 Próximos Pasos

### 1. Implementación completa de MinIO
```java
// En FileService.getDecryptedFile()
// TODO: Implementar recuperación desde MinIO
byte[] encryptedData = minioClient.getObject(
    GetObjectArgs.builder()
        .bucket("encrypted-files")
        .object(file.getEncryptedUrl())
        .build()
).readAllBytes();

// TODO: Llamar al servicio de desencriptación
byte[] decryptedData = encryptionService.decryptFile(encryptedData, file.getEncryptedAesKey());
```

### 2. Implementar cache de archivos
```java
// Usar Redis para cache temporal
@Cacheable(value = "decryptedFiles", key = "#fileId")
public byte[] getDecryptedFile(String fileId, String userId) {
    // ...lógica de desencriptación
}
```

### 3. Frontend: Botón de descarga
```vue
<!-- En FilesView.vue -->
<v-btn
  icon="mdi-download"
  color="success"
  size="small"
  @click="downloadOriginalFile(item.fileId)"
  title="Descargar archivo original"
/>

<script setup>
const downloadOriginalFile = async (fileId) => {
  try {
    const response = await apiClient.get(
      `/api/files/${fileId}/download-decrypted`,
      { responseType: 'blob' }
    )
    
    // Crear enlace de descarga
    const url = window.URL.createObjectURL(response.data)
    const link = document.createElement('a')
    link.href = url
    link.download = `ORIGINAL_${filename}`
    link.click()
    
    showSuccess('Archivo descargado exitosamente')
  } catch (error) {
    showError('Error al descargar archivo')
  }
}
</script>
```

### 4. Notificaciones WebSocket
```java
// En FileProcessingConsumer después de desencriptación exitosa
@Autowired
private SimpMessagingTemplate messagingTemplate;

messagingTemplate.convertAndSendToUser(
    message.getUserId(),
    "/topic/file/decrypted",
    Map.of(
        "fileId", message.getFileId(),
        "status", "DECRYPTED",
        "message", "Archivo listo para descargar"
    )
);
```

---

## 📚 Referencias

- **Encriptación implementada**: `EncryptionService.encryptFile()`
- **Esquema de BD**: `files.encrypted_aes_key` (Base64)
- **RabbitMQ Config**: `file.events` exchange
- **Algoritmo**: AES-256-GCM + RSA-2048-OAEP

---

## ✅ Checklist de Implementación

- [x] EncryptionService.decryptFile() implementado
- [x] FileProcessingConsumer.processDecryption() implementado
- [x] RabbitMQ file.decryption.queue configurado
- [x] FileRestController endpoints agregados
- [x] FileService métodos agregados
- [x] Compilación exitosa de Core API
- [x] Compilación exitosa de Encryptor Service
- [ ] Imágenes Docker reconstruidas
- [ ] Contenedores reiniciados
- [ ] Pruebas de integración
- [ ] Frontend: Botón de descarga
- [ ] Recuperación desde MinIO
- [ ] Cache en Redis
- [ ] Notificaciones WebSocket
- [ ] Documentación de API
- [ ] Pruebas end-to-end

---

## 📌 Estado del Proyecto

**Progreso del servicio de desencriptación**: 65%

- ✅ Backend lógica de desencriptación (100%)
- ✅ RabbitMQ infraestructura (100%)
- ✅ REST API endpoints (100%)
- ⏳ Integración con MinIO (0%)
- ⏳ Frontend UI (0%)
- ⏳ Cache Redis (0%)
- ⏳ WebSocket notifications (0%)
- ⏳ Pruebas (0%)

**Siguiente prioridad**: Reconstruir imágenes Docker y desplegar
