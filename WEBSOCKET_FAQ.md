# FAQ - Sistema WebSocket de Carga de Archivos

## ❓ Preguntas Frecuentes

### General

#### ¿Qué es este sistema?
Es un sistema completo de carga y gestión de archivos que utiliza WebSocket para comunicación en tiempo real. Permite a múltiples usuarios subir archivos simultáneamente y recibir notificaciones instantáneas cuando otros usuarios suben archivos.

#### ¿Qué tecnologías usa?
- **Backend**: Spring Boot 3.2+, Java 17
- **WebSocket**: STOMP over SockJS
- **Message Broker**: RabbitMQ
- **Database**: PostgreSQL
- **Security**: JWT + Keycloak OAuth2

#### ¿Cuál es el tamaño máximo de archivo?
El límite actual es **50 MB** por archivo. Este valor se puede ajustar en `FileConstants.MAX_FILE_SIZE`.

---

### Conexión WebSocket

#### ¿Cómo me conecto al WebSocket?
```javascript
const socket = new SockJS('http://localhost:8081/ws/upload');
const stompClient = Stomp.over(socket);

const headers = {
    'Authorization': 'Bearer ' + jwtToken
};

stompClient.connect(headers, function(frame) {
    console.log('Conectado!');
});
```

#### ¿Dónde obtengo el JWT token?
```bash
# Login
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user","password":"pass"}'
```

El token está en `access_token` de la respuesta.

#### ¿Cuánto dura el token?
Por defecto, **5 minutos** (300 segundos). Puedes renovarlo con el `refresh_token`.

#### ¿Por qué mi conexión WebSocket falla?
Revisa:
1. ✅ JWT token válido y no expirado
2. ✅ Header correcto: `Authorization: Bearer <token>`
3. ✅ Endpoint correcto: `/ws/upload`
4. ✅ Servidor corriendo en puerto 8081

---

### Subida de Archivos

#### ¿Cómo subo un archivo?
```javascript
// 1. Leer archivo como base64
const reader = new FileReader();
reader.onload = function(e) {
    const base64 = e.target.result.split(',')[1]; // Quitar prefijo
    
    // 2. Crear request
    const request = {
        filename: file.name,
        contentType: file.type,
        fileDataBase64: base64,
        description: "Opcional"
    };
    
    // 3. Enviar
    stompClient.send('/app/file/upload', {}, JSON.stringify(request));
};
reader.readAsDataURL(file);
```

#### ¿Puedo subir varios archivos a la vez?
Sí, pero se recomienda un delay entre archivos:
```javascript
for (const file of files) {
    uploadFile(file);
    await new Promise(r => setTimeout(r, 1000)); // Esperar 1 segundo
}
```

#### ¿Qué formatos de archivo soporta?
Todos los formatos. El sistema guarda el archivo tal cual con su `contentType`.

#### ¿Cómo sé si la subida fue exitosa?
Suscríbete a los topics de respuesta:
```javascript
// Para tu subida específica
stompClient.subscribe('/topic/file/uploaded', function(message) {
    const response = JSON.parse(message.body);
    console.log('Archivo subido:', response.fileId);
});

// Para todas las notificaciones
stompClient.subscribe('/topic/file/notifications', function(message) {
    const event = JSON.parse(message.body);
    console.log('Evento:', event);
});
```

---

### Notificaciones

#### ¿Quién recibe las notificaciones?
- **Broadcast** (`/topic/*`): Todos los usuarios conectados
- **Privado** (`/user/queue/*`): Solo el usuario específico

#### ¿Cómo me suscribo a notificaciones?
```javascript
// Notificaciones de todos los usuarios
stompClient.subscribe('/topic/file/notifications', function(msg) {
    console.log('Notificación global:', JSON.parse(msg.body));
});

// Solo mis notificaciones
stompClient.subscribe('/user/queue/notifications', function(msg) {
    console.log('Mi notificación:', JSON.parse(msg.body));
});
```

#### ¿Las notificaciones son en tiempo real?
Sí, gracias a RabbitMQ y WebSocket, las notificaciones llegan **instantáneamente** a todos los clientes conectados.

---

### RabbitMQ

#### ¿Para qué se usa RabbitMQ?
RabbitMQ actúa como intermediario entre:
1. El servicio que procesa archivos
2. El servicio que envía notificaciones WebSocket

Esto permite **desacoplar** componentes y **escalar** horizontalmente.

#### ¿Cómo inicio RabbitMQ?
```powershell
cd infrastructure
.\start-rabbitmq.ps1
```

#### ¿Cómo verifico que RabbitMQ funciona?
1. Abre http://localhost:15672
2. Login: `guest` / `guest`
3. Ve a "Queues"
4. Deberías ver:
   - `file.uploaded.queue`
   - `file.notification.queue`

#### ¿Qué pasa si RabbitMQ no está corriendo?
El sistema **seguirá funcionando** para subir archivos, pero las **notificaciones en tiempo real no llegarán**. Los archivos se guardan en la base de datos igualmente.

---

### Base de Datos

#### ¿Dónde se guardan los archivos?
En **PostgreSQL**, en la tabla `files`, columna `file_data` (tipo BYTEA).

#### ¿Por qué PostgreSQL y no un file system?
Para **demostración** y **simplicidad**. Para producción con archivos grandes, se recomienda usar **MinIO** u otro object storage.

#### ¿Cómo veo los archivos guardados?
```sql
psql -U admin -d proyecto_db

SELECT id, filename, size, status, upload_date 
FROM files 
ORDER BY upload_date DESC 
LIMIT 10;
```

#### ¿Qué es el hash SHA-256?
Es una huella digital del archivo que permite:
- Detectar archivos duplicados
- Verificar integridad del archivo

---

### Seguridad

#### ¿Es seguro subir archivos por WebSocket?
Sí, siempre que:
1. ✅ Uses HTTPS/WSS en producción (no HTTP/WS)
2. ✅ Valides el JWT correctamente
3. ✅ Limites el tamaño de archivos
4. ✅ Valides el content type

#### ¿Cómo se valida el JWT en WebSocket?
El `JwtWebSocketInterceptor` intercepta el `CONNECT` y:
1. Extrae el token del header
2. Valida con `JwtDecoder` (verifica firma, expiración, issuer)
3. Extrae claims (user, roles)
4. Establece autenticación en la sesión

#### ¿Puedo usar el mismo token para REST y WebSocket?
**Sí**, el mismo JWT funciona para ambos.

#### ¿Qué pasa si el token expira durante la conexión?
La conexión WebSocket se **mantiene abierta**, pero al enviar un nuevo mensaje podría fallar. Se recomienda:
1. Renovar el token antes de que expire
2. Reconectar con el nuevo token

---

### Errores Comunes

#### Error: "Authentication required"
**Causa**: Token no enviado o inválido.
**Solución**: Verifica que el header incluya `Authorization: Bearer <token>`.

#### Error: "Invalid JWT token"
**Causa**: Token expirado o malformado.
**Solución**: Obtén un nuevo token con `/api/auth/login`.

#### Error: "File size exceeds maximum"
**Causa**: Archivo > 50 MB.
**Solución**: Reduce el tamaño o ajusta `MAX_FILE_SIZE`.

#### Error: "Invalid base64 data"
**Causa**: Base64 malformado.
**Solución**: Asegúrate de quitar el prefijo `data:*/*;base64,`.

#### Error: "Connection refused to RabbitMQ"
**Causa**: RabbitMQ no está corriendo.
**Solución**: 
```powershell
cd infrastructure
.\start-rabbitmq.ps1
```

---

### REST API vs WebSocket

#### ¿Cuándo usar REST?
- Subir un archivo puntual
- Descargar un archivo
- Listar archivos con paginación
- Eliminar archivos

#### ¿Cuándo usar WebSocket?
- Subir múltiples archivos con feedback en tiempo real
- Recibir notificaciones de otros usuarios
- Chat o interacción en tiempo real
- Aplicaciones colaborativas

#### ¿Puedo mezclar REST y WebSocket?
**Sí**, puedes:
1. Subir por REST: `POST /api/v1/files`
2. Conectar WebSocket para notificaciones: `/ws/notifications`
3. Todos recibirán la notificación igual

---

### Performance

#### ¿Cuántos usuarios simultáneos soporta?
Depende de tu servidor, pero WebSocket puede manejar **miles de conexiones concurrentes** en un servidor moderno.

#### ¿Cómo optimizar para archivos grandes?
1. Usar **MinIO** en lugar de PostgreSQL
2. Implementar **chunking** (subir en partes)
3. Usar **streaming** en lugar de base64
4. Comprimir archivos

#### ¿El base64 afecta el rendimiento?
Sí, base64 aumenta el tamaño en ~33%. Para producción, considera:
- Subir binario directo (multipart/form-data)
- Usar MinIO
- Comprimir antes de codificar

---

### Desarrollo y Testing

#### ¿Cómo pruebo sin frontend?
Usa el cliente HTML incluido: `websocket-client-example.html`

#### ¿Cómo debuggeo mensajes WebSocket?
1. Chrome DevTools → Network → WS
2. Logs del servidor (busca "WebSocket")
3. RabbitMQ Management Console

#### ¿Cómo simulo múltiples usuarios?
Abre el cliente HTML en múltiples ventanas/navegadores con diferentes tokens.

---

### Producción

#### ¿Qué debo cambiar para producción?
1. **HTTPS/WSS**: Usa certificados SSL
2. **CORS**: Restringe orígenes permitidos
3. **MinIO**: Para almacenamiento de archivos
4. **Scaling**: Múltiples instancias + Load Balancer
5. **Monitoring**: Logs centralizados, métricas
6. **Backups**: Base de datos y archivos
7. **Rate Limiting**: Limitar requests por usuario

#### ¿Cómo escalo horizontalmente?
1. Múltiples instancias de Spring Boot
2. RabbitMQ en cluster
3. PostgreSQL con replicación
4. Redis para sesiones compartidas
5. Load balancer (Nginx, HAProxy)

---

### Integración

#### ¿Cómo integro con mi app Angular/React?
```typescript
// Angular/TypeScript
import * as SockJS from 'sockjs-client';
import * as Stomp from 'stompjs';

const socket = new SockJS('http://localhost:8081/ws/upload');
const stompClient = Stomp.over(socket);

stompClient.connect(
  { Authorization: `Bearer ${token}` },
  (frame) => {
    console.log('Conectado');
    
    stompClient.subscribe('/topic/file/notifications', (message) => {
      const event = JSON.parse(message.body);
      this.onNotification(event);
    });
  }
);
```

#### ¿Puedo usar desde móvil?
Sí, WebSocket funciona en:
- iOS (Swift/Objective-C)
- Android (Java/Kotlin)
- React Native
- Flutter

---

### Troubleshooting

#### Los mensajes no llegan a todos los clientes
**Verificar**:
1. Todos están conectados al mismo servidor
2. Suscritos al mismo topic
3. RabbitMQ está corriendo
4. Revisar logs del consumer

#### Las notificaciones llegan duplicadas
**Causa**: Múltiples consumers escuchando la misma cola.
**Solución**: Usa `@RabbitListener` con un solo consumer o configura grupos de consumidores.

#### El frontend no conecta desde otra máquina
**Causa**: CORS o firewall.
**Solución**:
1. Verifica CORS en `WebSocketConfig`
2. Usa IP en lugar de localhost
3. Verifica firewall del servidor

---

## 📚 Recursos Adicionales

- [Documentación Completa](WEBSOCKET_FILE_UPLOAD_DOCUMENTATION.md)
- [Quick Start](QUICKSTART_WEBSOCKET.md)
- [Resumen de Implementación](WEBSOCKET_IMPLEMENTATION_SUMMARY.md)
- [Spring WebSocket Docs](https://docs.spring.io/spring-framework/reference/web/websocket.html)
- [STOMP Protocol](https://stomp.github.io/)
- [RabbitMQ Tutorials](https://www.rabbitmq.com/getstarted.html)

---

## 💬 ¿Más Preguntas?

Si tu pregunta no está aquí, revisa:
1. Logs de la aplicación
2. RabbitMQ Management Console
3. Chrome DevTools (Network → WS)
4. Documentación completa del proyecto

---

**Última actualización**: 21 de enero de 2026
