# Quick Start Guide - WebSocket File Upload System

## 🚀 Inicio Rápido

### 1. Prerequisitos

Asegúrate de tener instalado y corriendo:
- ✅ Docker Desktop
- ✅ PostgreSQL (puerto 5432)
- ✅ Keycloak (puerto 18080)
- ✅ Java 17+
- ✅ Maven

### 2. Iniciar RabbitMQ

```powershell
cd infrastructure
.\start-rabbitmq.ps1
```

Esto iniciará RabbitMQ en Docker y abrirá la consola de administración en http://localhost:15672

**Credenciales**:
- Usuario: `guest`
- Contraseña: `guest`

### 3. Iniciar la Aplicación

```powershell
cd core-api
mvn clean install
mvn spring-boot:run
```

La aplicación iniciará en http://localhost:8081

### 4. Obtener Token JWT

#### Opción A: Registro de nuevo usuario

```bash
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "Test123!",
    "firstName": "Test",
    "lastName": "User"
  }'
```

#### Opción B: Login con usuario existente

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "Test123!"
  }'
```

**Respuesta**:
```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expires_in": 300,
  "refresh_expires_in": 1800,
  "refresh_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "token_type": "Bearer"
}
```

Copia el valor de `access_token`.

### 5. Probar WebSocket

#### Opción A: Cliente HTML (Recomendado)

1. Abre el archivo `websocket-client-example.html` en tu navegador
2. Pega tu JWT token en el campo
3. Haz clic en "Connect to WebSocket"
4. Selecciona un archivo y haz clic en "Upload File"
5. Observa las notificaciones en tiempo real

#### Opción B: cURL (REST API)

```bash
# Guardar token en variable
TOKEN="tu-token-aqui"

# Preparar archivo en base64
BASE64_FILE=$(base64 -w 0 archivo.pdf)

# Subir archivo
curl -X POST http://localhost:8081/api/v1/files \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"filename\": \"documento.pdf\",
    \"contentType\": \"application/pdf\",
    \"fileDataBase64\": \"$BASE64_FILE\",
    \"description\": \"Mi primer archivo\"
  }"
```

### 6. Verificar Funcionamiento

#### A. Verificar en RabbitMQ
- Abre http://localhost:15672
- Ve a "Queues"
- Deberías ver:
  - `file.uploaded.queue`
  - `file.notification.queue`
- Verifica que los mensajes se están procesando

#### B. Verificar en PostgreSQL
```sql
-- Conectar a PostgreSQL
psql -U admin -d proyecto_db

-- Ver archivos
SELECT id, filename, size, status, upload_date 
FROM files 
ORDER BY upload_date DESC;
```

#### C. Verificar Logs
```bash
# En la terminal donde corre la aplicación, busca:
# - "WebSocket connection authenticated"
# - "File uploaded successfully"
# - "Published file uploaded event"
# - "Received file uploaded event"
```

### 7. Probar Notificaciones en Tiempo Real

1. Abre el cliente HTML en **dos ventanas** de navegador diferentes
2. Conecta ambas ventanas con el mismo o diferentes tokens
3. Sube un archivo en una ventana
4. Observa cómo la **otra ventana recibe la notificación automáticamente**

---

## 📋 Endpoints Disponibles

### REST API

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/api/v1/files` | Subir archivo |
| GET | `/api/v1/files/{id}` | Obtener info del archivo |
| GET | `/api/v1/files/{id}/download` | Descargar archivo |
| GET | `/api/v1/files` | Listar archivos (paginado) |
| GET | `/api/v1/files/all` | Listar todos los archivos |
| GET | `/api/v1/files/stats` | Estadísticas del usuario |
| DELETE | `/api/v1/files/{id}` | Eliminar archivo |

### WebSocket

| Destino | Tipo | Descripción |
|---------|------|-------------|
| `/app/file/upload` | SEND | Subir archivo |
| `/app/file/list` | SEND | Solicitar lista de archivos |
| `/app/file/stats` | SEND | Solicitar estadísticas |
| `/topic/file/uploaded` | SUBSCRIBE | Notificaciones de subida (broadcast) |
| `/topic/file/notifications` | SUBSCRIBE | Notificaciones generales |
| `/user/queue/files` | SUBSCRIBE | Lista de archivos (privado) |
| `/user/queue/stats` | SUBSCRIBE | Estadísticas (privado) |
| `/user/queue/errors` | SUBSCRIBE | Errores (privado) |

---

## 🐛 Solución de Problemas Comunes

### Error: "Connection refused to RabbitMQ"

```powershell
# Verificar si RabbitMQ está corriendo
docker ps | findstr rabbitmq

# Si no está corriendo
cd infrastructure
.\start-rabbitmq.ps1
```

### Error: "JWT token validation failed"

1. Verifica que Keycloak esté corriendo: http://localhost:18080
2. Asegúrate de que el token no haya expirado (5 minutos por defecto)
3. Obtén un nuevo token con `/api/auth/login`

### Error: "File size exceeds maximum"

El límite actual es 50 MB. Para archivos más grandes:
1. Ajusta `FileConstants.MAX_FILE_SIZE`
2. Considera implementar streaming o chunking

### WebSocket no conecta

```javascript
// Verifica que incluyas el token correctamente
const headers = {
    'Authorization': 'Bearer ' + jwtToken  // Debe incluir "Bearer "
};
```

---

## 📊 Monitoreo

### Verificar estado de servicios

```powershell
# PostgreSQL
psql -U admin -d proyecto_db -c "SELECT COUNT(*) FROM files;"

# RabbitMQ
curl -u guest:guest http://localhost:15672/api/overview

# Spring Boot
curl http://localhost:8081/actuator/health
```

### Ver logs en tiempo real

```powershell
# En la terminal donde corre Spring Boot
# Busca líneas que contengan:
# - "WebSocket"
# - "File uploaded"
# - "RabbitMQ"
```

---

## 🎯 Casos de Uso Comunes

### 1. Subir múltiples archivos

```javascript
async function uploadMultipleFiles(files) {
    for (const file of files) {
        const reader = new FileReader();
        reader.onload = function(e) {
            const base64 = e.target.result.split(',')[1];
            const request = {
                filename: file.name,
                contentType: file.type,
                fileDataBase64: base64,
                description: "Batch upload"
            };
            stompClient.send('/app/file/upload', {}, JSON.stringify(request));
        };
        reader.readAsDataURL(file);
        await new Promise(resolve => setTimeout(resolve, 1000)); // Esperar 1s entre archivos
    }
}
```

### 2. Compartir archivos entre usuarios

```javascript
// Usuario A sube archivo
stompClient.send('/app/file/upload', {}, JSON.stringify(uploadRequest));

// Todos los usuarios suscritos a /topic/file/notifications
// reciben la notificación automáticamente
stompClient.subscribe('/topic/file/notifications', function(message) {
    const event = JSON.parse(message.body);
    console.log('Nuevo archivo de ' + event.userId + ': ' + event.filename);
});
```

### 3. Sistema de progreso

```javascript
// Frontend
let uploadedFiles = 0;
let totalFiles = 10;

stompClient.subscribe('/topic/file/uploaded', function(message) {
    uploadedFiles++;
    updateProgressBar(uploadedFiles / totalFiles * 100);
});
```

---

## 📚 Recursos Adicionales

- [Documentación Completa](WEBSOCKET_FILE_UPLOAD_DOCUMENTATION.md)
- [Spring WebSocket Docs](https://docs.spring.io/spring-framework/reference/web/websocket.html)
- [RabbitMQ Tutorials](https://www.rabbitmq.com/getstarted.html)
- [STOMP Protocol](https://stomp.github.io/)

---

**¡Listo para comenzar!** 🎉

Si tienes problemas, revisa los logs de la aplicación y RabbitMQ.
