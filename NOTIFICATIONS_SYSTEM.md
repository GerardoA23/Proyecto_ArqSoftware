# Sistema de Notificaciones de Archivos Compartidos

## Descripción

Sistema de notificaciones persistentes para archivos compartidos entre usuarios. Las notificaciones se almacenan en la base de datos PostgreSQL y se envían en tiempo real via WebSocket cuando el usuario está conectado.

## Arquitectura

### Backend

#### 1. **Base de Datos (PostgreSQL)**
- **Tabla**: `file_notifications`
- **Campos**:
  - `id` (UUID): Identificador único
  - `file_id` (UUID): ID del archivo compartido
  - `filename` (VARCHAR): Nombre del archivo
  - `content_type` (VARCHAR): Tipo MIME
  - `file_size` (BIGINT): Tamaño en bytes
  - `shared_by_username` (VARCHAR): Usuario que comparte
  - `shared_by_email` (VARCHAR): Email del usuario
  - `recipient_username` (VARCHAR): Usuario receptor
  - `message` (VARCHAR): Mensaje opcional
  - `is_read` (BOOLEAN): Estado de lectura
  - `created_at` (TIMESTAMP): Fecha de creación
  - `read_at` (TIMESTAMP): Fecha de lectura

#### 2. **Entidad JPA**
- `FileNotificationEntity.java`
- Mapeo con tabla `file_notifications`
- Indices en `recipient_username`, `is_read`, `created_at`

#### 3. **Repositorio**
- `FileNotificationRepository.java`
- Métodos:
  - `findByRecipientUsernameOrderByCreatedAtDesc()`: Todas las notificaciones del usuario
  - `findByRecipientUsernameAndIsReadFalseOrderByCreatedAtDesc()`: Solo no leídas
  - `countByRecipientUsernameAndIsReadFalse()`: Contador de no leídas
  - `markAsRead()`: Marcar como leída
  - `markAllAsReadByRecipient()`: Marcar todas como leídas

#### 4. **Servicio**
- `FileNotificationService.java`
- Funciones:
  - `createNotification()`: Crear nueva notificación
  - `getNotificationsForUser()`: Obtener todas
  - `getUnreadNotificationsForUser()`: Obtener no leídas
  - `getUnreadCount()`: Contar no leídas
  - `markAsRead()`: Marcar como leída
  - `markAllAsRead()`: Marcar todas como leídas

#### 5. **Controlador WebSocket**
- `FileWebSocketController.java`
- Modificado para:
  1. Guardar notificación en BD
  2. Enviar notificación en tiempo real via WebSocket

#### 6. **Controlador REST**
- `FileNotificationController.java`
- Endpoints:
  ```
  GET    /api/notifications              - Todas las notificaciones
  GET    /api/notifications/unread       - Notificaciones no leídas
  GET    /api/notifications/unread/count - Contador de no leídas
  PUT    /api/notifications/{id}/read    - Marcar como leída
  PUT    /api/notifications/read-all     - Marcar todas como leídas
  ```

### Frontend

#### 1. **Servicio API REST**
- `notifications.service.ts`
- Funciones:
  - `getAllNotifications()`
  - `getUnreadNotifications()`
  - `getUnreadCount()`
  - `markAsRead(notificationId)`
  - `markAllAsRead()`

#### 2. **Componente de Notificaciones**
- `SharedFilesNotifications.vue`
- Características:
  - Carga notificaciones persistentes al iniciar
  - Se suscribe a notificaciones en tiempo real
  - Badge con contador de no leídas
  - Marca como leídas al hacer clic
  - Botón para marcar todas como leídas

## Flujo de Funcionamiento

### 1. **Usuario comparte archivo**

```mermaid
sequenceDiagram
    Karen18->>Backend: WebSocket /app/file/share
    Backend->>PostgreSQL: INSERT into file_notifications
    Backend->>PostgreSQL: OK
    Backend->>Tatiana23: WebSocket /user/queue/shared-files (si está conectada)
    Backend->>Karen18: WebSocket /user/queue/share-result
```

### 2. **Usuario receptor se conecta**

```mermaid
sequenceDiagram
    Tatiana23->>Frontend: Abre la aplicación
    Frontend->>Backend: GET /api/notifications/unread
    Backend->>PostgreSQL: SELECT * FROM file_notifications WHERE...
    PostgreSQL->>Backend: Lista de notificaciones
    Backend->>Frontend: JSON con notificaciones
    Frontend->>Componente: Muestra badge con contador
```

### 3. **Usuario lee notificación**

```mermaid
sequenceDiagram
    Tatiana23->>Frontend: Click en notificación
    Frontend->>Backend: PUT /api/notifications/{id}/read
    Backend->>PostgreSQL: UPDATE file_notifications SET is_read=true
    PostgreSQL->>Backend: OK
    Backend->>Frontend: 204 No Content
    Frontend->>Componente: Actualiza UI (quita badge)
```

## Ventajas del Sistema

✅ **Persistencia**: Las notificaciones no se pierden si el usuario no está conectado  
✅ **Tiempo Real**: Notificaciones instantáneas para usuarios conectados  
✅ **Escalable**: Usa índices en BD para consultas eficientes  
✅ **Auditoría**: Registro de cuándo se compartió y cuándo se leyó  
✅ **UX mejorada**: Usuario siempre ve sus notificaciones pendientes  

## Configuración

### 1. **Migración de Base de Datos**
La tabla se crea automáticamente con Flyway:
- Archivo: `V9__Create_file_notifications_table.sql`
- Se ejecuta automáticamente al iniciar la aplicación

### 2. **Backend (Spring Boot)**
- Dependencias: Ya están configuradas en `pom.xml`
- Configuración: Usa la configuración existente de PostgreSQL

### 3. **Frontend (Vue + TypeScript)**
- Servicio: `notifications.service.ts` 
- Componente: `SharedFilesNotifications.vue`
- Se carga automáticamente en el layout

## Limpieza de Datos

Para evitar acumulación de notificaciones antiguas, se puede ejecutar periódicamente:

```sql
-- Eliminar notificaciones leídas de más de 30 días
DELETE FROM file_notifications 
WHERE is_read = true 
  AND read_at < NOW() - INTERVAL '30 days';
```

O implementar un scheduled task en Spring:

```java
@Scheduled(cron = "0 0 2 * * ?") // Diariamente a las 2 AM
public void cleanupOldNotifications() {
    LocalDateTime cutoff = LocalDateTime.now().minusDays(30);
    notificationRepository.deleteOldReadNotifications(cutoff);
}
```

## Testing

### 1. **Probar persistencia**
1. Usuario A comparte archivo con Usuario B
2. Usuario B NO está conectado
3. Usuario B se conecta más tarde
4. ✅ Usuario B ve la notificación

### 2. **Probar tiempo real**
1. Usuario A y Usuario B están conectados
2. Usuario A comparte archivo con Usuario B
3. ✅ Usuario B ve la notificación inmediatamente
4. ✅ Notificación persiste en BD

### 3. **Probar marcado como leída**
1. Usuario B tiene notificaciones
2. Usuario B hace clic en una notificación
3. ✅ La notificación se marca como leída en BD
4. ✅ El badge actualiza el contador

## API Endpoints

### REST (Persistencia)
```http
GET    /api/notifications              # Todas las notificaciones del usuario actual
GET    /api/notifications/unread       # Solo las no leídas
GET    /api/notifications/unread/count # Contador: { "count": 5 }
PUT    /api/notifications/{id}/read    # Marcar como leída
PUT    /api/notifications/read-all     # Marcar todas como leídas
```

### WebSocket (Tiempo Real)
```
SEND   /app/file/share                 # Compartir archivo
SUBSCRIBE /user/queue/shared-files     # Recibir notificaciones
SUBSCRIBE /user/queue/share-result     # Resultado de compartir
```

## Modelo de Datos

### FileNotificationResponseDTO
```typescript
{
  id: string;                 // UUID
  fileId: string;             // UUID
  filename: string;           // "documento.pdf"
  contentType: string;        // "application/pdf"
  size: number;               // 1024000
  sharedBy: string;           // "karen18"
  sharedByEmail: string;      // "karen@example.com"
  message: string;            // "Te comparto este archivo"
  read: boolean;              // false
  sharedAt: string;           // "2026-01-26T06:00:00"
  readAt?: string;            // "2026-01-26T06:30:00"
}
```

## Mantenimiento

- **Backup**: Incluir tabla `file_notifications` en backup de PostgreSQL
- **Monitoreo**: Vigilar crecimiento de la tabla
- **Índices**: Los índices ya están creados automáticamente
- **Limpieza**: Configurar tarea programada para eliminar notificaciones antiguas

---

**Implementado**: 26 de enero de 2026  
**Versión**: 1.0.0  
**Estado**: Producción
