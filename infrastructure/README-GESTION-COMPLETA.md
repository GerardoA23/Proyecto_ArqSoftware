# Gestión Completa del Proyecto EspeArqSoftware

## 📦 Arquitectura Consolidada

Todos los servicios del proyecto (infraestructura + microservicios) están ahora gestionados desde un único `docker-compose.yml` en la carpeta `infrastructure/`.

### Servicios Incluidos

#### 🗄️ Infraestructura
- **PostgreSQL** (puerto 5432) - Base de datos relacional
- **MongoDB** (puerto 27017) - Base de datos NoSQL
- **Redis** (puerto 6379) - Cache en memoria
- **RabbitMQ** (puertos 5672, 15672) - Message broker
- **MinIO** (puertos 9000, 9001) - Object storage
- **Keycloak** (puerto 18080) - Identity & Access Management

#### 🚀 Microservicios
- **core-api** (puerto 8081) - API principal con WebSocket
- **metadata-extractor** (puerto 8082) - Extracción de metadatos con Apache Tika
- **hash-generator** (puerto 8083) - Generación de hash SHA-256
- **encryptor** (puerto 8084) - Encriptación AES-256-GCM + RSA-2048
- **minio-uploader** (puerto 8085) - Upload a MinIO

---

## 🚀 Inicio Rápido

### Opción 1: Comando Único (Recomendado)

```powershell
cd infrastructure
.\start-proyecto-completo.ps1
```

Este script:
1. ✅ Inicia toda la infraestructura
2. ✅ Inicia todos los microservicios
3. ✅ Espera 60 segundos para inicialización
4. ✅ Muestra el estado de todos los servicios
5. ✅ Muestra las URLs de acceso

### Opción 2: Docker Compose Manual

```powershell
cd infrastructure
docker-compose up -d
```

---

## 🛑 Detener Todos los Servicios

### Opción 1: Script

```powershell
cd infrastructure
.\stop-proyecto-completo.ps1
```

### Opción 2: Docker Compose

```powershell
cd infrastructure
docker-compose down
```

---

## 📊 Monitoreo

### Ver Estado de Todos los Servicios

```powershell
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"
```

### Ver Logs de un Servicio Específico

```powershell
# Infraestructura
docker logs postgres.db
docker logs mongo.db
docker logs redis.cache
docker logs rabbitmq.message
docker logs minio.storage
docker logs keycloak.identity

# Microservicios
docker logs core-api.service
docker logs metadata-extractor.service
docker logs hash-generator.service
docker logs encryptor.service
docker logs minio-uploader.service
```

### Ver Logs en Tiempo Real

```powershell
docker logs -f core-api.service
```

---

## 🔧 Gestión Avanzada

### Reiniciar un Servicio Específico

```powershell
docker-compose restart core-api
```

### Reconstruir un Microservicio

```powershell
# Reconstruir
docker-compose build core-api

# Reconstruir y reiniciar
docker-compose up -d --build core-api
```

### Reconstruir Todos los Microservicios

```powershell
docker-compose build
docker-compose up -d
```

### Ver Solo Microservicios

```powershell
docker ps --filter "name=service"
```

### Ver Solo Infraestructura

```powershell
docker ps --filter "name=.db" --filter "name=.cache" --filter "name=.storage" --filter "name=.message" --filter "name=.identity"
```

---

## 🔗 URLs de Acceso

### Consolas de Administración

| Servicio | URL | Credenciales |
|----------|-----|--------------|
| RabbitMQ Management | http://localhost:15672 | admin / admin123 |
| MinIO Console | http://localhost:9001 | minioadmin / minioadmin123 |
| Keycloak Admin | http://localhost:18080 | admin / admin123 |

### APIs de Microservicios

| Servicio | URL | Health Check |
|----------|-----|--------------|
| Core API | http://localhost:8081 | http://localhost:8081/actuator/health |
| Metadata Extractor | http://localhost:8082 | http://localhost:8082/actuator/health |
| Hash Generator | http://localhost:8083 | http://localhost:8083/actuator/health |
| Encryptor | http://localhost:8084 | http://localhost:8084/actuator/health |
| MinIO Uploader | http://localhost:8085 | http://localhost:8085/actuator/health |

---

## 🧪 Verificación Post-Inicio

### 1. Verificar Salud de los Servicios

```powershell
# Verificar todos los health checks
docker ps --format "table {{.Names}}\t{{.Status}}"
```

Debe mostrar:
- `(healthy)` para infraestructura
- `(healthy)` para microservicios después de ~60 segundos

### 2. Verificar RabbitMQ Queues

```powershell
docker exec rabbitmq.message rabbitmqctl list_queues name messages consumers
```

Debe mostrar 9 colas:
- `file.processing.queue`
- `file.hash.queue`
- `file.encryption.queue`
- `file.storage.queue`
- `file.notifications.queue`
- 4 Dead Letter Queues (DLQ)

### 3. Test de Login

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/auth/login" `
  -Method POST `
  -Headers @{"Content-Type"="application/json"} `
  -Body '{"username":"userprueba2","password":"password123"}'
```

### 4. Test de WebSocket (Upload)

Abrir en navegador: `core-api/websocket-client-example.html`

---

## 📁 Estructura de Archivos

```
infrastructure/
├── docker-compose.yml              # ✨ ARCHIVO PRINCIPAL (TODO EN UNO)
├── start-proyecto-completo.ps1     # Script de inicio
├── stop-proyecto-completo.ps1      # Script de parada
├── postgres.env                    # Variables de PostgreSQL
├── mongo.env                       # Variables de MongoDB
├── keycloak.env                    # Variables de Keycloak
├── minio.env                       # Variables de MinIO
└── resources/
    └── keycloak-realm-export.json  # Configuración de Keycloak
```

---

## 🐛 Troubleshooting

### Problema: Servicio no inicia

```powershell
# Ver logs del servicio
docker logs <nombre-contenedor> --tail 50

# Reiniciar servicio específico
docker-compose restart <nombre-servicio>
```

### Problema: ERROR PRECONDITION_FAILED en RabbitMQ

```powershell
# Eliminar colas conflictivas
docker exec rabbitmq.message rabbitmqctl delete_queue file.processing.queue
docker exec rabbitmq.message rabbitmqctl delete_queue file.hash.queue

# Reiniciar microservicios
docker-compose restart core-api metadata-extractor hash-generator encryptor minio-uploader
```

### Problema: Keycloak no alcanzable

Verificar que todos los servicios estén en la misma red:

```powershell
docker network inspect proyecto-network
```

Todos deben aparecer en `Containers`.

### Problema: Base de datos no conecta

```powershell
# Verificar estado
docker ps --filter "name=postgres.db" --filter "name=mongo.db"

# Verificar logs
docker logs postgres.db
docker logs mongo.db
```

---

##  Dependencias entre Servicios

```
Infraestructura Base:
├── postgres.db (independiente)
├── mongo.db (independiente)
├── redis.cache (independiente)
├── rabbitmq.message (independiente)
├── minio.storage (independiente)
└── keycloak.identity (independiente)

Microservicios:
├── core-api
│   └── depends_on: ALL infrastructure
├── metadata-extractor
│   └── depends_on: postgres, mongo, rabbitmq
├── hash-generator
│   └── depends_on: postgres, rabbitmq
├── encryptor
│   └── depends_on: postgres, rabbitmq
└── minio-uploader
    └── depends_on: postgres, rabbitmq, minio
```

---

## ✅ Ventajas del Sistema Consolidado

1. **Un solo comando**: `docker-compose up -d` inicia todo
2. **Gestión simplificada**: Un solo archivo de configuración
3. **Dependencias automáticas**: Docker maneja el orden de inicio
4. **Red unificada**: Todos en `proyecto-network`
5. **Fácil debugging**: Logs centralizados con `docker-compose logs`
6. **Producción-ready**: Configuración replicable

---

## 📝 Notas Importantes

- ⏱️ Los microservicios tardan ~60 segundos en estar completamente operativos
- 🔒 Las credenciales están en los archivos `.env` correspondientes
- 🌐 Todos los servicios usan la red `proyecto-network`
- 💾 Los datos persisten en volúmenes Docker (postgres-data, mongo-data, etc.)
- 🔄 Los microservicios se reconstruyen automáticamente si cambias código

---

## 🎯 Próximos Pasos

1. ✅ Todo funciona con `docker-compose up -d`
2. 🧪 Probar el flujo completo de upload
3. 📊 Monitorear logs durante operación
4. 🚀 Deploy a producción (opcional)

