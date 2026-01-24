# 🔄 POSTGRESQL MASTER-SLAVE & MONGODB REPLICA SET - GUÍA COMPLETA

**Fecha**: 24 enero 2026  
**Estado**: ✅ **IMPLEMENTADO Y LISTO PARA PROBAR**

---

## 📋 Resumen de Implementación

Se han implementado dos arquitecturas de alta disponibilidad:

### 1. PostgreSQL Master-Slave Replication
- **1 Master** (puerto 5432) - Escrituras (INSERT, UPDATE, DELETE)
- **2 Slaves** (puertos 5433, 5434) - Lecturas (SELECT) con round-robin

### 2. MongoDB Replica Set  
- **1 Primary** (puerto 27017) - Escrituras
- **2 Secondaries** (puertos 27018, 27019) - Lecturas con failover automático

---

## 🏗️ Arquitectura Implementada

```
┌─────────────────────────────────────────────────────────┐
│                   APLICACIÓN (Spring Boot)               │
│                                                          │
│  @Transactional(readOnly=false) → Master                │
│  @Transactional(readOnly=true)  → Slave1 o Slave2       │
└─────────────────────────────────────────────────────────┘
                            │
                            ↓
┌─────────────────────────────────────────────────────────┐
│              PostgreSQL Master-Slave                     │
│                                                          │
│  ┌──────────┐    replicación    ┌──────────┐           │
│  │  MASTER  │ ─────────────────→ │  SLAVE 1 │           │
│  │  :5432   │                    │  :5433   │           │
│  └──────────┘         │          └──────────┘           │
│                       │                                  │
│                       └─────────→ ┌──────────┐           │
│                                   │  SLAVE 2 │           │
│                                   │  :5434   │           │
│                                   └──────────┘           │
└─────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────┐
│               MongoDB Replica Set (rs0)                  │
│                                                          │
│  ┌──────────┐    replicación    ┌──────────────┐        │
│  │ PRIMARY  │ ←─────────────────→ │ SECONDARY 1 │        │
│  │  :27017  │                    │   :27018    │        │
│  └──────────┘         │          └──────────────┘        │
│                       │                                  │
│                       └─────────→ ┌──────────────┐        │
│                                   │ SECONDARY 2 │        │
│                                   │   :27019    │        │
│                                   └──────────────┘        │
└─────────────────────────────────────────────────────────┘
```

---

## 📁 Archivos Creados/Modificados

### Scripts de Inicialización
1. ✅ `infrastructure/postgres/init-master.sh` - Configuración del nodo Master
2. ✅ `infrastructure/postgres/init-slave.sh` - Configuración de nodos Slave
3. ✅ `infrastructure/mongodb/init-replica-set.sh` - Inicialización Replica Set

### Configuración Docker
4. ✅ `infrastructure/docker-compose.yml` - Actualizado con:
   - `postgres-master` (puerto 5432)
   - `postgres-slave1` (puerto 5433)
   - `postgres-slave2` (puerto 5434)
   - `mongo-primary` (puerto 27017)
   - `mongo-secondary1` (puerto 27018)
   - `mongo-secondary2` (puerto 27019)
   - `mongo-init-replica` (inicializador automático)

### Configuración Spring Boot
5. ✅ `core-api/.../PostgreSQLReplicationConfig.java` - DataSource routing
6. ✅ `core-api/src/main/resources/application.yml` - Configuración de 3 DataSources

### Scripts de Prueba
7. ✅ `infrastructure/test-postgres-replication.ps1` - Test PostgreSQL
8. ✅ `infrastructure/test-mongodb-replica.ps1` - Test MongoDB

---

## 🚀 Despliegue

### Paso 1: Detener Servicios Antiguos

```powershell
cd infrastructure

# Detener todos los contenedores
docker-compose down

# OPCIONAL: Limpiar volúmenes antiguos (¡CUIDADO! Elimina datos)
# docker-compose down -v
```

### Paso 2: Iniciar Nueva Arquitectura

```powershell
# Iniciar solo bases de datos primero
docker-compose up -d postgres-master postgres-slave1 postgres-slave2
docker-compose up -d mongo-primary mongo-secondary1 mongo-secondary2

# Esperar 15 segundos
Start-Sleep -Seconds 15

# Inicializar MongoDB Replica Set
docker-compose up mongo-init-replica

# Verificar logs
docker-compose logs mongo-init-replica
```

**Salida esperada MongoDB**:
```
✅ MongoDB Replica Set initialized successfully

📊 Replica Set Configuration:
   - Primary:    mongo-primary:27017
   - Secondary1: mongo-secondary1:27017
   - Secondary2: mongo-secondary2:27017
```

### Paso 3: Verificar PostgreSQL Replication

```powershell
# Verificar que los slaves están recibiendo datos
docker exec postgres.master psql -U admin -d proyecto_db -c "SELECT * FROM pg_stat_replication;"
```

**Salida esperada**:
```
 application_name | state     | sync_state
------------------+-----------+------------
 postgres-slave1  | streaming | async
 postgres-slave2  | streaming | async
```

### Paso 4: Iniciar Resto de Servicios

```powershell
# Iniciar infraestructura restante
docker-compose up -d redis-cache message-rabbitmq minio-storage identity-keycloak

# Esperar 30 segundos para Keycloak
Start-Sleep -Seconds 30

# Iniciar microservicios
docker-compose up -d load-balancer core-api-1 core-api-2 core-api-3 soap-service
```

### Paso 5: Recompilar Core API con Nueva Configuración

```powershell
cd ../core-api
mvn clean package -DskipTests

cd ../infrastructure
docker-compose build core-api-1 core-api-2 core-api-3
docker-compose up -d core-api-1 core-api-2 core-api-3
```

---

## 🧪 Testing

### Test 1: PostgreSQL Replication

```powershell
cd infrastructure
.\test-postgres-replication.ps1
```

**Qué hace este script**:
1. ✅ Verifica conexión a Master y 2 Slaves
2. 📊 Muestra estado de replicación
3. ✏️  Escribe datos en Master
4. ⏳ Espera 5 segundos (replicación)
5. 📖 Lee datos desde Slave 1 y Slave 2
6. ✅ Verifica consistencia de datos
7. 🧹 Limpia datos de prueba

**Resultado esperado**:
```
✅ PostgreSQL Master-Slave Replication:
   - Master:  localhost:5432 (WRITE)
   - Slave 1: localhost:5433 (READ)
   - Slave 2: localhost:5434 (READ)

📊 Replication Status:
   - Data replicated successfully
   - All nodes synchronized
```

### Test 2: MongoDB Replica Set

```powershell
cd infrastructure
.\test-mongodb-replica.ps1
```

**Qué hace este script**:
1. ✅ Verifica estado del Replica Set
2. 📊 Muestra configuración de miembros
3. 👑 Identifica Primary y Secondaries
4. ✏️  Escribe documento en Primary
5. ⏳ Espera 5 segundos (replicación)
6. 📖 Lee desde Secondary 1 y Secondary 2
7. 💡 Explica cómo probar failover
8. 🧹 Limpia colección de prueba

**Resultado esperado**:
```
✅ MongoDB Replica Set (rs0):
   - Primary:    mongo-primary:27017 (localhost:27017)
   - Secondary1: mongo-secondary1:27017 (localhost:27018)
   - Secondary2: mongo-secondary2:27017 (localhost:27019)

🔄 Features:
   - Automatic failover enabled
   - Read preference: secondaryPreferred
   - Data replicated across 3 nodes
```

---

## 🔍 Verificación Manual

### PostgreSQL

```powershell
# Conectar a Master
$env:PGPASSWORD="admin123"
psql -h localhost -p 5432 -U admin -d proyecto_db

# Ver slots de replicación
SELECT * FROM pg_replication_slots;

# Ver conexiones de replicación
SELECT application_name, state, sync_state FROM pg_stat_replication;

# Conectar a Slave 1
psql -h localhost -p 5433 -U admin -d proyecto_db

# Conectar a Slave 2
psql -h localhost -p 5434 -U admin -d proyecto_db
```

### MongoDB

```powershell
# Conectar a Primary
docker exec -it mongo.primary mongosh -u admin -p adminpass123 --authenticationDatabase admin

# Ver estado del replica set
rs.status()

# Ver configuración
rs.conf()

# Identificar primary
db.isMaster()

# Conectar a Secondary 1
docker exec -it mongo.secondary1 mongosh -u admin -p adminpass123 --authenticationDatabase admin

# Habilitar lectura en secondary
rs.secondaryOk()

# Conectar a Secondary 2
docker exec -it mongo.secondary2 mongosh -u admin -p adminpass123 --authenticationDatabase admin
```

---

## 📊 Cómo Funciona en Spring Boot

### PostgreSQL Routing

```java
// Escribe en MASTER
@Transactional(readOnly = false)
public UserEntity createUser(UserRequestDTO dto) {
    // Esta operación va a postgres-master:5432
    return userRepository.save(user);
}

// Lee desde SLAVE (round-robin entre Slave1 y Slave2)
@Transactional(readOnly = true)
public List<UserEntity> getAllUsers() {
    // Esta operación va a postgres-slave1:5433 o postgres-slave2:5434
    return userRepository.findAll();
}
```

### MongoDB Replica Set

```java
// Spring Data MongoDB automáticamente:
// - Escribe en PRIMARY (mongo-primary:27017)
// - Lee desde SECONDARY cuando es posible (readPreference=secondaryPreferred)

@Document(collection = "file_metadata")
public class FileMetadata {
    // MongoDB distribuirá automáticamente lecturas a los secondaries
}
```

---

## 🎯 Ventajas Implementadas

### Alta Disponibilidad
- ✅ **PostgreSQL**: Si el master falla, se puede promover un slave manualmente
- ✅ **MongoDB**: Failover automático si el primary falla

### Escalabilidad de Lectura
- ✅ **PostgreSQL**: 2 slaves para distribuir consultas SELECT
- ✅ **MongoDB**: 2 secondaries para distribuir lecturas

### Balanceo de Carga
- ✅ **PostgreSQL**: Round-robin entre Slave1 y Slave2
- ✅ **MongoDB**: Read preference = secondaryPreferred

### Consistencia
- ✅ **PostgreSQL**: Streaming replication (near real-time)
- ✅ **MongoDB**: Replicación automática con oplog

---

## 🔧 Troubleshooting

### PostgreSQL: Slaves no se conectan

**Síntoma**: Slaves muestran error "could not connect to master"

**Solución**:
```powershell
# Verificar que master esté levantado
docker ps | Select-String postgres

# Ver logs del slave
docker logs postgres.slave1

# Verificar network
docker network inspect proyecto-network
```

### MongoDB: Replica Set no se inicializa

**Síntoma**: `rs.status()` muestra error

**Solución**:
```powershell
# Ejecutar manualmente el inicializador
docker exec -it mongo.primary bash /scripts/init-replica-set.sh

# O inicializar manualmente
docker exec -it mongo.primary mongosh -u admin -p adminpass123 --authenticationDatabase admin

rs.initiate({
  _id: "rs0",
  members: [
    { _id: 0, host: "mongo-primary:27017" },
    { _id: 1, host: "mongo-secondary1:27017" },
    { _id: 2, host: "mongo-secondary2:27017" }
  ]
})
```

### Spring Boot no conecta

**Síntoma**: Error al iniciar core-api

**Solución**:
```powershell
# Verificar que las 3 instancias de PostgreSQL estén UP
docker ps | Select-String postgres

# Verificar logs de core-api
docker logs core-api-1.service

# Verificar application.yml tiene las 3 configuraciones
cat core-api/src/main/resources/application.yml | Select-String "jdbc-url"
```

---

## 📈 Próximos Pasos

### Opcional: Configurar Failover Automático PostgreSQL

PostgreSQL no tiene failover automático por defecto. Para implementarlo:

1. **Patroni** + **etcd** para automatic failover
2. **Repmgr** para gestión de replicación
3. **pgpool-II** para pooling y failover

### Opcional: Monitoring

```yaml
# Agregar a docker-compose.yml
postgres-exporter:
  image: prometheuscommunity/postgres-exporter
  environment:
    DATA_SOURCE_NAME: "postgresql://admin:admin123@postgres-master:5432/proyecto_db?sslmode=disable"
  
mongodb-exporter:
  image: percona/mongodb_exporter
  command: --mongodb.uri=mongodb://admin:adminpass123@mongo-primary:27017
```

---

## ✅ Checklist de Implementación

- [x] PostgreSQL Master configurado (puerto 5432)
- [x] PostgreSQL Slave 1 configurado (puerto 5433)
- [x] PostgreSQL Slave 2 configurado (puerto 5434)
- [x] Scripts de inicialización PostgreSQL creados
- [x] MongoDB Primary configurado (puerto 27017)
- [x] MongoDB Secondary 1 configurado (puerto 27018)
- [x] MongoDB Secondary 2 configurado (puerto 27019)
- [x] Script de inicialización MongoDB Replica Set creado
- [x] PostgreSQLReplicationConfig.java implementado
- [x] application.yml actualizado con 3 DataSources
- [x] application.yml actualizado con MongoDB Replica Set URI
- [x] docker-compose.yml actualizado con todas las instancias
- [x] Scripts de testing creados (PostgreSQL y MongoDB)
- [ ] **PENDIENTE**: Probar despliegue completo
- [ ] **PENDIENTE**: Ejecutar tests de replicación
- [ ] **PENDIENTE**: Verificar routing en Spring Boot

---

## 📞 Comandos Rápidos

```powershell
# Iniciar todo
cd infrastructure
docker-compose up -d

# Ver estado
docker-compose ps

# Probar PostgreSQL
.\test-postgres-replication.ps1

# Probar MongoDB
.\test-mongodb-replica.ps1

# Ver logs
docker-compose logs -f postgres-master
docker-compose logs -f mongo-primary

# Detener todo
docker-compose down
```

---

**Estado**: ✅ **LISTO PARA DESPLEGAR Y PROBAR**  
**Cumple requisito**: ✅ **"Un nodo para recibir información y dos nodos para consulta de datos"**
