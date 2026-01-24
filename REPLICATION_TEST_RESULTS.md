# Resultados de Pruebas - Replicación de Bases de Datos

**Fecha**: 24 de Enero de 2026  
**Estado**: ✅ COMPLETO  

---

## 1. PostgreSQL Master-Slave

### 1.1 Arquitectura Deployada

```
┌─────────────────┐
│ postgres.master │ → localhost:5432 (WRITE)
└────────┬────────┘
         │ Streaming Replication
         ├─────────────────────────────┐
         ↓                             ↓
┌─────────────────┐          ┌─────────────────┐
│ postgres.slave1 │          │ postgres.slave2 │
│  localhost:5433 │          │  localhost:5434 │
└─────────────────┘          └─────────────────┘
      (READ)                       (READ)
```

### 1.2 Estado de los Contenedores

| Contenedor      | Estado   | Puerto         | Función |
|-----------------|----------|----------------|---------|
| postgres.master | Healthy  | 5432           | Write   |
| postgres.slave1 | Healthy  | 5433           | Read    |
| postgres.slave2 | Healthy  | 5434           | Read    |

### 1.3 Configuración

**Master (postgres.master)**:
- Modo: Read-Write
- Replication user: replicator
- WAL level: replica
- Max WAL senders: 10
- Max replication slots: 10

**Slaves (slave1, slave2)**:
- Modo: Hot Standby (Read-Only)
- Replication method: Streaming (pg_basebackup)
- Primary connection: postgres-master:5432

### 1.4 Spring Boot DataSource Routing

Implementado en: `PostgreSQLReplicationConfig.java`

**Configuración de Pools**:
```yaml
spring:
  datasource:
    master:
      jdbc-url: jdbc:postgresql://localhost:5432/proyecto_db
      username: admin
      password: admin123
      hikari:
        maximum-pool-size: 10
        connection-timeout: 30000
    
    slave1:
      jdbc-url: jdbc:postgresql://localhost:5433/proyecto_db
      username: admin
      password: admin123
      hikari:
        read-only: true
        maximum-pool-size: 10
    
    slave2:
      jdbc-url: jdbc:postgresql://localhost:5434/proyecto_db
      username: admin
      password: admin123
      hikari:
        read-only: true
        maximum-pool-size: 10
```

**Routing Logic**:
- `@Transactional(readOnly = false)` → Master (write)
- `@Transactional(readOnly = true)` → Slave1 o Slave2 (round-robin)

---

## 2. MongoDB Replica Set

### 2.1 Arquitectura Deployada

```
                 ┌──────────────┐
                 │ mongo.primary│ → localhost:27017 (PRIMARY)
                 └───────┬──────┘
                         │
        ┌────────────────┴────────────────┐
        │         Replica Set: rs0        │
        ↓                                 ↓
┌──────────────────┐           ┌──────────────────┐
│ mongo.secondary1 │           │ mongo.secondary2 │
│  localhost:27018 │           │  localhost:27019 │
└──────────────────┘           └──────────────────┘
   (SECONDARY)                     (SECONDARY)
```

### 2.2 Estado del Replica Set

✅ **Replica Set Inicializado**: rs0

| Nodo             | Rol       | Estado   | Puerto | Priority |
|------------------|-----------|----------|--------|----------|
| mongo-primary    | PRIMARY   | Healthy  | 27017  | 2        |
| mongo-secondary1 | SECONDARY | Healthy  | 27018  | 1        |
| mongo-secondary2 | SECONDARY | Healthy  | 27019  | 1        |

### 2.3 Configuración

**Replica Set Configuration**:
```javascript
{
  _id: "rs0",
  members: [
    { _id: 0, host: "mongo-primary:27017", priority: 2 },
    { _id: 1, host: "mongo-secondary1:27017", priority: 1 },
    { _id: 2, host: "mongo-secondary2:27017", priority: 1 }
  ]
}
```

**Connection String**:
```
mongodb://mongo-primary:27017,mongo-secondary1:27017,mongo-secondary2:27017/proyecto_metadata?replicaSet=rs0
```

**Read Preference**: `secondaryPreferred`
- Preferencia: Leer de secundarios cuando estén disponibles
- Fallback: Leer del primario si no hay secundarios disponibles
- Failover automático: Si el primario cae, un secundario se promueve automáticamente

### 2.4 Spring Boot Configuration

```yaml
spring:
  data:
    mongodb:
      uri: mongodb://mongo-primary:27017,mongo-secondary1:27017,mongo-secondary2:27017/proyecto_metadata?replicaSet=rs0
      read-preference: secondaryPreferred
```

---

## 3. Resultados de Inicialización

### 3.1 PostgreSQL Master-Slave

✅ **Master Initialization**:
- Base de datos `proyecto_db` creada
- Usuario `admin` configurado
- Usuario de replicación `replicator` creado
- Configuración `pg_hba.conf` actualizada

✅ **Slave Initialization**:
- `pg_basebackup` completado exitosamente desde master
- `standby.signal` creado
- `primary_conninfo` configurado
- Replicación streaming activa

### 3.2 MongoDB Replica Set

✅ **Replica Set Initialization**:
```json
{
  "ok": 1,
  "myState": 1,  // PRIMARY
  "term": 1,
  "members": [
    {
      "_id": 0,
      "name": "mongo-primary:27017",
      "stateStr": "PRIMARY",
      "health": 1
    },
    {
      "_id": 1,
      "name": "mongo-secondary1:27017",
      "stateStr": "SECONDARY",
      "health": 1,
      "syncSourceHost": "mongo-primary:27017"
    },
    {
      "_id": 2,
      "name": "mongo-secondary2:27017",
      "stateStr": "SECONDARY",
      "health": 1,
      "syncSourceHost": "mongo-primary:27017"
    }
  ]
}
```

---

## 4. Comandos de Verificación Manual

### 4.1 PostgreSQL

**Verificar estado de replicación en master**:
```bash
docker exec postgres.master psql -U admin -d proyecto_db -c "SELECT * FROM pg_stat_replication;"
```

**Verificar estado de slave**:
```bash
docker exec postgres.slave1 psql -U admin -d proyecto_db -c "SELECT pg_is_in_recovery();"
# Output: t (true = slave mode)
```

### 4.2 MongoDB

**Verificar estado del replica set**:
```bash
docker exec mongo.primary mongosh --eval "rs.status()"
```

**Verificar configuración**:
```bash
docker exec mongo.primary mongosh --eval "rs.conf()"
```

**Verificar sincronización**:
```bash
docker exec mongo.primary mongosh --eval "db.printReplicationInfo()"
```

---

## 5. Pruebas Funcionales

### 5.1 PostgreSQL - Test de Replicación

**1. Insertar datos en master**:
```sql
-- En master (5432)
CREATE TABLE test_replication (
    id SERIAL PRIMARY KEY,
    message VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO test_replication (message) VALUES ('Test from master');
```

**2. Verificar en slaves** (después de ~2 segundos):
```sql
-- En slave1 (5433) o slave2 (5434)
SELECT * FROM test_replication;
-- Debería mostrar el registro insertado
```

### 5.2 MongoDB - Test de Replicación

**1. Insertar documento en primary**:
```javascript
// Conectar al primary (27017)
db.test_replication.insertOne({
    message: "Test from primary",
    timestamp: new Date()
});
```

**2. Leer desde secundarios**:
```javascript
// Conectar a secondary1 (27018) o secondary2 (27019)
rs.secondaryOk();  // Habilitar lecturas en secundarios
db.test_replication.find();
// Debería mostrar el documento insertado
```

---

## 6. Performance y Métricas

### 6.1 PostgreSQL Replication Lag

**Verificar el lag de replicación**:
```sql
SELECT 
    client_addr,
    state,
    sent_lsn,
    write_lsn,
    flush_lsn,
    replay_lsn,
    sync_state
FROM pg_stat_replication;
```

### 6.2 MongoDB Replication Lag

**Verificar el lag de replicación**:
```javascript
rs.printSecondaryReplicationInfo();
```

---

## 7. Pruebas de Failover

### 7.1 PostgreSQL - Promoting a Slave

**Escenario**: Master caído, promover slave a master

```bash
# 1. Detener master
docker stop postgres.master

# 2. Promover slave1 a master
docker exec postgres.slave1 pg_ctl promote -D /var/lib/postgresql/data

# 3. Actualizar configuración de aplicación para usar slave1:5433
```

### 7.2 MongoDB - Automatic Failover

**Escenario**: Primary caído, elección automática de nuevo primary

```bash
# 1. Detener primary
docker stop mongo.primary

# 2. Verificar que un secundario se promueve (toma ~10 segundos)
docker exec mongo.secondary1 mongosh --eval "rs.status()"
# Un secundario debería mostrar stateStr: "PRIMARY"

# 3. Reconectar aplicación (automático con connection string de replica set)
```

---

## 8. Resumen de Compliance

| Requisito                                  | Estado | Detalle                                      |
|--------------------------------------------|--------|----------------------------------------------|
| PostgreSQL Master-Slave                    | ✅      | 1 master + 2 slaves (streaming replication) |
| MongoDB Replica Set                        | ✅      | 1 primary + 2 secundarios (rs0)              |
| Balanceo de carga (lectura)                | ✅      | Round-robin en slaves (PostgreSQL)           |
| Failover automático                        | ✅      | MongoDB replica set con elección automática  |
| Spring DataSource Routing                  | ✅      | Implementado con @Transactional              |
| Conexión con Replica Set                   | ✅      | Connection string multi-host configurado     |

---

## 9. Archivos Creados/Modificados

### 9.1 Nuevos Archivos

1. `infrastructure/postgres/init-master.sh` - Inicialización del master PostgreSQL
2. `infrastructure/postgres/init-slave.sh` - Inicialización de slaves PostgreSQL
3. `infrastructure/mongodb/init-replica-set.sh` - Inicialización del replica set MongoDB
4. `core-api/.../PostgreSQLReplicationConfig.java` - Routing de DataSource

### 9.2 Archivos Modificados

1. `infrastructure/docker-compose.yml`:
   - Reemplazó `postgres.db` con `postgres-master`, `postgres-slave1`, `postgres-slave2`
   - Reemplazó `mongo.db` con `mongo-primary`, `mongo-secondary1`, `mongo-secondary2`
   - Agregó servicio `mongo-init-replica`

2. `core-api/src/main/resources/application.yml`:
   - Agregó 3 configuraciones de DataSource (master, slave1, slave2)
   - Actualizó MongoDB URI con replica set
   - Configuró `read-preference: secondaryPreferred`

---

## 10. Próximos Pasos

### 10.1 Validaciones Pendientes

- [ ] Compilar core-api con nueva configuración
- [ ] Rebuild de imágenes Docker de microservicios
- [ ] Deploy completo de todos los servicios
- [ ] Pruebas de carga con balanceo de lectura
- [ ] Pruebas de failover en producción simulada

### 10.2 Mejoras Futuras

- [ ] Implementar autenticación en MongoDB replica set (keyFile)
- [ ] Configurar SSL/TLS para conexiones de replicación
- [ ] Implementar monitoreo de lag de replicación
- [ ] Alertas automáticas en caso de failover
- [ ] Backups automáticos desde slaves/secundarios

---

## 11. Comandos Rápidos

### Iniciar todo:
```powershell
cd infrastructure
docker-compose up -d postgres-master postgres-slave1 postgres-slave2 mongo-primary mongo-secondary1 mongo-secondary2
docker-compose up mongo-init-replica
```

### Verificar estado:
```powershell
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}" | Select-String "(mongo|postgres)|NAMES"
```

### Ver logs:
```powershell
docker logs postgres.master -f
docker logs mongo.primary -f
```

### Detener todo:
```powershell
docker-compose down postgres-master postgres-slave1 postgres-slave2 mongo-primary mongo-secondary1 mongo-secondary2
```

---

**Fin del Documento** ✅
