# 🚀 Inicio Rápido con Docker

## Prerequisitos

- Docker Desktop instalado y corriendo
- 8GB de RAM disponible
- Puertos libres: 5432, 27017, 5672, 15672, 6379, 9000, 9001, 18080, 8081-8085

## ⚡ Inicio con 1 Comando

### Opción 1: Script Automatizado (Recomendado)

```powershell
cd infrastructure
.\start-proyecto-completo.ps1
```

### Opción 2: Docker Compose Manual

```powershell
cd infrastructure
docker-compose up -d
```

Ambas opciones inician **TODO EN UNO**:
1. ✅ Infraestructura completa (PostgreSQL, MongoDB, RabbitMQ, Redis, MinIO, Keycloak)
2. ✅ Los 5 microservicios del pipeline
3. ✅ Configuración de red unificada
4. ✅ Health checks automáticos

**Tiempo estimado**: 5-10 minutos la primera vez.

## Servicios Iniciados

### Microservicios (Puerto | Container)
- **Core API**: 8081 | core-api.service
- **Metadata Extractor**: 8082 | metadata-extractor.service  
- **Hash Generator**: 8083 | hash-generator.service
- **Encryptor**: 8084 | encryptor.service
- **MinIO Uploader**: 8085 | minio-uploader.service

### Infraestructura (Puerto | Container)
- **PostgreSQL**: 5432 | postgres.db
- **MongoDB**: 27017 | mongo.db
- **RabbitMQ**: 5672, 15672 | rabbitmq.message
- **Redis**: 6379 | redis.cache
- **MinIO**: 9000, 9001 | minio.storage
- **Keycloak**: 18080 | keycloak.identity

## Probar el Sistema

1. Abre en tu navegador:
   ```
   core-api\websocket-client-example.html
   ```

2. Click en **"Conectar"**

3. Selecciona un archivo y click en **"Subir Archivo"**

4. Observa el procesamiento en tiempo real

## Monitoreo

### RabbitMQ Management
```
http://localhost:15672
Usuario: admin
Password: admin123
```

### MinIO Console
```
http://localhost:9001
Usuario: minioadmin
Password: minioadmin123
```

### Keycloak Admin
```
http://localhost:18080
Usuario: admin
Password: admin123
```

### Ver Logs de un Servicio

```powershell
# Ver logs en tiempo real
docker logs -f core-api.service
docker logs -f metadata-extractor.service
docker logs -f hash-generator.service
docker logs -f encryptor.service
docker logs -f minio-uploader.service

# Ver últimas 100 líneas
docker logs --tail 100 core-api.service
```

### Ver Estado de Todos los Servicios

```powershell
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"
```

## Detener Todo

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

## Comandos Útiles

### Reiniciar un Servicio Específico

```powershell
cd infrastructure
docker-compose restart core-api
```

### Reconstruir un Microservicio

```powershell
cd infrastructure
docker-compose build --no-cache core-api
docker-compose up -d core-api
```

### Ver Recursos Consumidos

```powershell
docker stats
```

### Limpiar Todo (Borrar Volúmenes)

```powershell
cd infrastructure
docker-compose down -v
```

## Verificar Resultados

### PostgreSQL

```sql
-- Conectar
docker exec -it postgres.db psql -U admin -d proyecto_db

-- Ver archivos procesados
SELECT id, filename, status, hash, original_url, encrypted_url, current_pipeline_stage
FROM files
WHERE status = 'COMPLETED'
ORDER BY upload_date DESC
LIMIT 5;

-- Ver logs del pipeline
SELECT file_id, stage, status, message, processing_time_ms
FROM file_processing_logs
ORDER BY created_at DESC
LIMIT 10;
```

### MongoDB

```bash
# Conectar
docker exec -it mongo.db mongosh -u admin -p adminpass123 --authenticationDatabase admin

# Ver metadatos
use metadata_db
db.file_metadata.find().pretty()
```

### MinIO

Abre http://localhost:9001 y verifica:
- Bucket `original-files` con archivos originales
- Bucket `encrypted-files` con archivos encriptados

## Troubleshooting

### "Port already in use"
```powershell
# Ver qué está usando el puerto
netstat -ano | findstr :8081

# Matar el proceso
taskkill /PID <process_id> /F
```

### "Cannot connect to database"
```powershell
# Verificar que PostgreSQL esté corriendo
docker ps | findstr postgres

# Ver logs de PostgreSQL
docker logs postgres.db
```

### Servicios no inician
```powershell
# Verificar logs de construcción
docker-compose -f infrastructure/docker-compose.microservices.yml logs --tail=100

# Reconstruir imágenes
docker-compose -f infrastructure/docker-compose.microservices.yml build --no-cache
```

## Arquitectura

```
┌─────────────────────────────────────────────────────────────┐
│                     Usuario / WebSocket                     │
└────────────────────────────┬────────────────────────────────┘
                             │
                             ▼
                    ┌────────────────┐
                    │   Core API     │
                    │   (8081)       │
                    └────────┬───────┘
                             │
                    ┌────────▼─────────┐
                    │   RabbitMQ       │
                    │   (file.events)  │
                    └────┬─────────────┘
                         │
         ┌───────────────┼───────────────┬───────────────┐
         │               │               │               │
         ▼               ▼               ▼               ▼
┌────────────────┐ ┌──────────┐ ┌────────────┐ ┌──────────────┐
│  Metadata      │ │   Hash   │ │ Encryptor  │ │    MinIO     │
│  Extractor     │ │Generator │ │   (8084)   │ │   Uploader   │
│   (8082)       │ │  (8083)  │ │            │ │   (8085)     │
└────────┬───────┘ └────┬─────┘ └─────┬──────┘ └──────┬───────┘
         │              │              │               │
    ┌────▼────┐    ┌────▼────┐   ┌────▼────┐    ┌─────▼─────┐
    │ MongoDB │    │Postgres │   │Postgres │    │   MinIO   │
    │metadata │    │  hash   │   │encrypted│    │  Storage  │
    └─────────┘    └─────────┘   └─────────┘    └───────────┘
```

## Ventajas de Docker

✅ **Un solo comando** para iniciar todo  
✅ **Aislamiento** entre servicios  
✅ **Reproducibilidad** en cualquier máquina  
✅ **Health checks** automáticos  
✅ **Logs centralizados** con `docker logs`  
✅ **Fácil escalamiento** con `docker-compose scale`  
✅ **Reinicio automático** si un servicio falla  

## Diferencias vs Terminales Individuales

| Aspecto | Docker | Terminales Manuales |
|---------|--------|---------------------|
| Inicio | 1 comando | 5 comandos |
| Configuración | Automática | Manual en cada terminal |
| Health checks | Sí | No |
| Logs | Centralizados | Dispersos |
| Reinicio | Automático | Manual |
| Networking | Integrado | Manual |
| Limpieza | 1 comando | Cerrar 5 terminales |

---

¿Problemas? Revisa [PIPELINE_TESTING_GUIDE.md](PIPELINE_TESTING_GUIDE.md) para pruebas detalladas.
