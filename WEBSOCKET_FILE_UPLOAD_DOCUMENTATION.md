# WebSocket File Upload System - Documentación Completa

## 📋 Índice

1. [Descripción General](#descripción-general)
2. [Arquitectura](#arquitectura)
3. [Componentes Implementados](#componentes-implementados)
4. [Flujo Completo](#flujo-completo)
5. [Configuración](#configuración)
6. [Endpoints WebSocket](#endpoints-websocket)
7. [Endpoints REST](#endpoints-rest)
8. [Seguridad JWT](#seguridad-jwt)
9. [Ejemplos de Uso](#ejemplos-de-uso)
10. [Troubleshooting](#troubleshooting)

---

## 🎯 Descripción General

Sistema completo de carga y gestión de archivos mediante WebSockets con notificaciones en tiempo real utilizando RabbitMQ. Los archivos se almacenan en PostgreSQL codificados en base64, y cada evento de carga genera notificaciones que se distribuyen a través de RabbitMQ a todos los clientes conectados.

### Características Principales

- ✅ Carga de archivos en base64 mediante WebSocket y REST API
- ✅ Autenticación JWT integrada con Keycloak
- ✅ Notificaciones en tiempo real vía WebSocket
- ✅ Sistema de mensajería con RabbitMQ
- ✅ Almacenamiento en PostgreSQL
- ✅ Validación de archivos y manejo de errores
- ✅ Cálculo de hash SHA-256 para deduplicación
- ✅ Estadísticas de archivos por usuario

---

## 🏗️ Arquitectura

```
┌──────────────┐         ┌──────────────┐         ┌──────────────┐
│   Cliente    │◄───────►│  WebSocket   │◄───────►│  RabbitMQ    │
│  (Browser)   │         │   Server     │         │  (Broker)    │
└──────────────┘         └──────────────┘         └──────────────┘
       │                        │                         │
       │                        │                         │
       ▼                        ▼                         ▼
┌──────────────┐         ┌──────────────┐         ┌──────────────┐
│     JWT      │         │  FileService │         │   Consumer   │
│  Auth Filter │         │              │         │  (Listener)  │
└──────────────┘         └──────────────┘         └──────────────┘
                                │                         │
                                ▼                         │
                         ┌──────────────┐                │
                         │  PostgreSQL  │◄───────────────┘
                         │   Database   │
                         └──────────────┘
```

### Tecnologías Utilizadas

- **Backend**: Spring Boot 3.2+, Java 17
- **WebSocket**: STOMP over SockJS
- **Message Broker**: RabbitMQ
- **Database**: PostgreSQL
- **Security**: JWT + Keycloak OAuth2
- **Build Tool**: Maven

---

## 📦 Componentes Implementados

### 1. **Entidades y Dominio**

#### FileEntity
```java
@Entity
@Table(name = "files")
public class FileEntity {
    private String id;              // UUID
    private String filename;        // Nombre original
    private String contentType;     // MIME type
    private Long size;              // Tamaño en bytes
    private LocalDateTime uploadDate;
    private String userId;          // Usuario propietario
    private byte[] fileData;        // Datos en base64 decodificados
    private String hash;            // SHA-256
    private FileStatus status;      // PENDING, COMPLETED, FAILED
    private String description;     // Descripción opcional
}
```

#### FileStatus (Enum)
- `PENDING`: Archivo pendiente de procesamiento
- `PROCESSING`: En proceso
- `COMPLETED`: Completado exitosamente
- `FAILED`: Error en el procesamiento

### 2. **DTOs**

#### FileUploadRequest
```json
{
  "filename": "documento.pdf",
  "contentType": "application/pdf",
  "fileDataBase64": "JVBERi0xLjQKJeLjz9M...",
  "description": "Documento importante"
}
```

#### FileUploadResponse
```json
{
  "fileId": "uuid-string",
  "filename": "documento.pdf",
  "contentType": "application/pdf",
  "size": 1024567,
  "status": "COMPLETED",
  "uploadDate": "2026-01-21T10:30:00",
  "userId": "user-uuid",
  "hash": "sha256-hash"
}
```

#### FileEventMessage
```json
{
  "fileId": "uuid-string",
  "filename": "documento.pdf",
  "userId": "user-uuid",
  "status": "COMPLETED",
  "size": 1024567,
  "timestamp": "2026-01-21T10:30:00",
  "eventType": "UPLOADED"
}
```

### 3. **Repositorio**

```java
@Repository
public interface FileRepository extends JpaRepository<FileEntity, String> {
    Optional<FileEntity> findByHash(String hash);
    Page<FileEntity> findByUserId(String userId, Pageable pageable);
    List<FileEntity> findByUserIdAndStatus(String userId, FileStatus status);
    boolean existsByHash(String hash);
    long countByUserId(String userId);
    long sumFileSizeByUserId(String userId);
}
```

### 4. **Configuraciones**

#### RabbitMQConfig
- **Exchange**: `file.events` (TopicExchange)
- **Queues**:
  - `file.uploaded.queue`: Cola para eventos de subida
  - `file.notification.queue`: Cola para notificaciones generales
- **Routing Keys**:
  - `file.uploaded`: Para archivos subidos
  - `file.notification`: Para notificaciones

#### WebSocketConfig
- **Endpoints**:
  - `/ws/upload`: Endpoint para subida de archivos
  - `/ws/notifications`: Endpoint para notificaciones
- **Message Broker Prefixes**:
  - `/app`: Destino de mensajes desde cliente
  - `/topic`: Broadcast a todos los suscriptores
  - `/queue`: Mensajes a usuarios específicos
  - `/user`: Prefijo para destinos de usuario

#### JwtWebSocketInterceptor
Intercepta conexiones WebSocket y valida el token JWT antes de establecer la conexión.

### 5. **Servicios**

#### FileService
Métodos principales:
- `uploadFile()`: Procesar y almacenar archivo
- `getFileById()`: Obtener archivo por ID
- `findByUser()`: Listar archivos del usuario con paginación
- `getAllUserFiles()`: Obtener todos los archivos del usuario
- `getUserFileCount()`: Contar archivos del usuario
- `getUserTotalFileSize()`: Calcular tamaño total
- `deleteFile()`: Eliminar archivo

### 6. **Controladores**

#### FileWebSocketController
Maneja mensajes WebSocket:
- `@MessageMapping("/file/upload")`: Subir archivo
- `@MessageMapping("/file/list")`: Listar archivos
- `@MessageMapping("/file/stats")`: Obtener estadísticas

#### FileController (REST)
Endpoints REST tradicionales:
- `POST /api/v1/files`: Subir archivo
- `GET /api/v1/files/{id}`: Obtener archivo
- `GET /api/v1/files/{id}/download`: Descargar archivo
- `GET /api/v1/files`: Listar con paginación
- `GET /api/v1/files/all`: Listar todos
- `GET /api/v1/files/stats`: Estadísticas
- `DELETE /api/v1/files/{id}`: Eliminar archivo

### 7. **Consumer de RabbitMQ**

#### FileEventConsumer
```java
@RabbitListener(queues = "file.uploaded.queue")
public void handleFileUploadedEvent(FileEventMessage message) {
    // Broadcast a todos los clientes conectados
    messagingTemplate.convertAndSend("/topic/file/notifications", message);
    
    // Enviar a usuario específico
    messagingTemplate.convertAndSendToUser(
        message.getUserId(), 
        "/queue/notifications", 
        message
    );
}
```

---

## 🔄 Flujo Completo

### 1. Autenticación y Conexión

```
Cliente → POST /api/auth/login
       ← JWT Token
       
Cliente → WebSocket CONNECT (/ws/upload)
          Headers: {Authorization: "Bearer <token>"}
       ← WebSocket CONNECTED
```

### 2. Subida de Archivo

```
Cliente → /app/file/upload
          {filename, contentType, fileDataBase64, description}
          
Backend → Validar JWT
       → Decodificar base64
       → Validar tamaño (max 50MB)
       → Calcular hash SHA-256
       → Guardar en PostgreSQL
       → Publicar a RabbitMQ (file.events)
       ← FileUploadResponse
       
RabbitMQ → Consumer recibe mensaje
        → Broadcast a /topic/file/notifications
        → Enviar a /user/{userId}/queue/notifications
```

### 3. Notificaciones en Tiempo Real

```
Todos los clientes conectados reciben:
/topic/file/notifications → FileEventMessage

Usuario específico recibe:
/user/queue/notifications → FileEventMessage
```

---

## ⚙️ Configuración

### application.yml

```yaml
spring:
  rabbitmq:
    host: localhost
    port: 5672
    username: guest
    password: guest
    listener:
      simple:
        retry:
          enabled: true
          initial-interval: 3000
          max-attempts: 3
          multiplier: 2.0
```

### RabbitMQ Setup

```bash
# Iniciar RabbitMQ con Docker
docker run -d --name rabbitmq \
  -p 5672:5672 \
  -p 15672:15672 \
  rabbitmq:3-management

# Acceder a la consola de administración
# http://localhost:15672
# Usuario: guest / Contraseña: guest
```

### PostgreSQL Migration

La migración `V4__create_files_table.sql` crea automáticamente:
- Tabla `files`
- Índices para optimización
- Constraints de validación

---

## 🔌 Endpoints WebSocket

### Conexión

```javascript
const socket = new SockJS('http://localhost:8081/ws/upload');
const stompClient = Stomp.over(socket);

const headers = {
    'Authorization': 'Bearer ' + jwtToken
};

stompClient.connect(headers, function(frame) {
    console.log('Connected: ' + frame);
});
```

### Suscripciones

```javascript
// Broadcast a todos
stompClient.subscribe('/topic/file/uploaded', function(message) {
    const response = JSON.parse(message.body);
});

// Notificaciones generales
stompClient.subscribe('/topic/file/notifications', function(message) {
    const notification = JSON.parse(message.body);
});

// Cola privada del usuario
stompClient.subscribe('/user/queue/files', function(message) {
    const files = JSON.parse(message.body);
});

// Estadísticas del usuario
stompClient.subscribe('/user/queue/stats', function(message) {
    const stats = JSON.parse(message.body);
});

// Errores
stompClient.subscribe('/user/queue/errors', function(message) {
    const error = JSON.parse(message.body);
});
```

### Envío de Mensajes

```javascript
// Subir archivo
const uploadRequest = {
    filename: "documento.pdf",
    contentType: "application/pdf",
    fileDataBase64: base64String,
    description: "Mi archivo"
};
stompClient.send('/app/file/upload', {}, JSON.stringify(uploadRequest));

// Listar archivos
stompClient.send('/app/file/list', {}, JSON.stringify({}));

// Obtener estadísticas
stompClient.send('/app/file/stats', {}, JSON.stringify({}));
```

---

## 🔐 Seguridad JWT

### Flujo de Autenticación WebSocket

1. **Cliente obtiene JWT** (vía `/api/auth/login`)
2. **Conecta a WebSocket** con header `Authorization: Bearer <token>`
3. **JwtWebSocketInterceptor intercepta** el CONNECT
4. **Valida el token** usando JwtDecoder
5. **Extrae información del usuario** (sub, roles, etc.)
6. **Establece autenticación** en el contexto
7. **Permite o rechaza** la conexión

### Extracción del Token

El interceptor busca el token en:
1. Header `Authorization: Bearer <token>`
2. Header personalizado `X-Authorization: <token>`

### Validaciones

- Token válido y no expirado
- Firma correcta
- Issuer correcto (Keycloak)
- Claims necesarios presentes

---

## 💡 Ejemplos de Uso

### Ejemplo 1: Cliente JavaScript

Ver archivo `websocket-client-example.html` incluido en el proyecto.

### Ejemplo 2: REST API con cURL

```bash
# Login y obtener token
TOKEN=$(curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user","password":"pass"}' \
  | jq -r '.access_token')

# Subir archivo vía REST
BASE64_FILE=$(base64 -w 0 archivo.pdf)
curl -X POST http://localhost:8081/api/v1/files \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"filename\": \"archivo.pdf\",
    \"contentType\": \"application/pdf\",
    \"fileDataBase64\": \"$BASE64_FILE\",
    \"description\": \"Mi documento\"
  }"

# Listar archivos
curl -X GET "http://localhost:8081/api/v1/files?page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"

# Obtener estadísticas
curl -X GET http://localhost:8081/api/v1/files/stats \
  -H "Authorization: Bearer $TOKEN"

# Descargar archivo
curl -X GET http://localhost:8081/api/v1/files/{fileId}/download \
  -H "Authorization: Bearer $TOKEN" \
  -o archivo_descargado.pdf
```

### Ejemplo 3: Java Client

```java
String serverUrl = "http://localhost:8081/ws/upload";
WebSocketStompClient stompClient = new WebSocketStompClient(
    new SockJsClient(Collections.singletonList(
        new WebSocketTransport(new StandardWebSocketClient())
    ))
);

StompHeaders headers = new StompHeaders();
headers.add("Authorization", "Bearer " + jwtToken);

StompSession session = stompClient.connect(serverUrl, headers, 
    new StompSessionHandlerAdapter() {}).get();

// Suscribirse
session.subscribe("/topic/file/notifications", new StompFrameHandler() {
    @Override
    public Type getPayloadType(StompHeaders headers) {
        return FileEventMessage.class;
    }

    @Override
    public void handleFrame(StompHeaders headers, Object payload) {
        FileEventMessage message = (FileEventMessage) payload;
        System.out.println("Received: " + message);
    }
});
```

---

## 🐛 Troubleshooting

### Error: "Authentication required"

**Causa**: No se envió el token JWT o es inválido.

**Solución**:
```javascript
// Asegúrate de incluir el token en el header
const headers = {
    'Authorization': 'Bearer ' + jwtToken
};
stompClient.connect(headers, ...);
```

### Error: "File size exceeds maximum"

**Causa**: El archivo supera los 50 MB.

**Solución**: Reduce el tamaño del archivo o ajusta `FileConstants.MAX_FILE_SIZE`.

### Error: "Invalid base64 data"

**Causa**: Los datos base64 están malformados.

**Solución**:
```javascript
// Asegúrate de eliminar el prefijo data:*/*;base64,
const base64Data = fileReader.result.split(',')[1];
```

### RabbitMQ Connection Refused

**Causa**: RabbitMQ no está corriendo.

**Solución**:
```bash
# Verificar estado
docker ps | grep rabbitmq

# Si no está corriendo, iniciarlo
docker start rabbitmq
```

### WebSocket no conecta

**Causa**: Endpoint incorrecto o CORS bloqueado.

**Solución**:
1. Verificar que el endpoint sea correcto: `/ws/upload`
2. Revisar configuración CORS en `WebSocketConfig`
3. Verificar logs del servidor

---

## 📊 Monitoreo

### Logs importantes

```bash
# Ver logs del servicio
tail -f logs/application.log | grep -E "WebSocket|RabbitMQ|File"

# Logs específicos de WebSocket
grep "WebSocket connection authenticated" logs/application.log

# Logs de RabbitMQ
grep "Received file uploaded event" logs/application.log
```

### RabbitMQ Management Console

Accede a http://localhost:15672 para:
- Ver colas y mensajes
- Monitorear consumidores
- Ver estadísticas de throughput

---

## 🚀 Próximos Pasos

1. **Implementar MinIO**: Migrar archivos grandes a MinIO en lugar de PostgreSQL
2. **Compresión**: Comprimir archivos antes de almacenar
3. **Thumbnails**: Generar miniaturas para imágenes
4. **Compartir archivos**: Permitir compartir archivos entre usuarios
5. **Expiración**: Implementar TTL para archivos temporales
6. **Antivirus**: Integrar escaneo de virus
7. **Cuotas**: Implementar límites de almacenamiento por usuario

---

## 📝 Notas Importantes

- Los archivos se almacenan en PostgreSQL como BYTEA (máx 50 MB)
- Para archivos más grandes, considera usar MinIO
- El hash SHA-256 permite detección de duplicados
- Las notificaciones son en tiempo real vía WebSocket
- Todos los endpoints requieren autenticación JWT
- Los eventos se persisten en RabbitMQ con TTL de 1 hora

---

## 📞 Contacto y Soporte

Para preguntas o reportar problemas, consulta los logs y la documentación de cada componente.

**Componentes clave**:
- Spring WebSocket: https://docs.spring.io/spring-framework/reference/web/websocket.html
- RabbitMQ: https://www.rabbitmq.com/documentation.html
- Keycloak: https://www.keycloak.org/documentation

---

**Última actualización**: 21 de enero de 2026
