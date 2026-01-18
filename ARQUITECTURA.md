# 🏗️ Arquitectura del Sistema

## Diagrama de Arquitectura General

```
┌─────────────────────────────────────────────────────────────────┐
│                         CLIENTE / NAVEGADOR                      │
└────────────────────────────┬────────────────────────────────────┘
                             │
                             │ HTTP Requests
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                      API GATEWAY (8080)                          │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │  - Spring Cloud Gateway                                     │ │
│  │  - Load Balancing                                           │ │
│  │  - Routing /api/** → core-api                              │ │
│  │  - Redis Cache Integration                                  │ │
│  └────────────────────────────────────────────────────────────┘ │
└────────────────────────────┬────────────────────────────────────┘
                             │
              ┌──────────────┴──────────────┐
              │                             │
              ▼                             ▼
┌─────────────────────────┐   ┌─────────────────────────────────┐
│  EUREKA SERVER (8761)   │   │      CORE API (8081)            │
│  ┌───────────────────┐  │   │  ┌───────────────────────────┐  │
│  │ Service Discovery │  │◄──┤  │   PRESENTATION LAYER      │  │
│  │ Service Registry  │  │   │  │   - UserController        │  │
│  └───────────────────┘  │   │  │   - FileController        │  │
└─────────────────────────┘   │  │   - HealthController      │  │
                              │  └──────────┬────────────────┘  │
                              │             │                    │
                              │  ┌──────────▼────────────────┐  │
                              │  │   APPLICATION LAYER       │  │
                              │  │   - UserService           │  │
                              │  │   - FileStorageService    │  │
                              │  │   - DTOs                  │  │
                              │  └──────────┬────────────────┘  │
                              │             │                    │
                              │  ┌──────────▼────────────────┐  │
                              │  │   INFRASTRUCTURE LAYER    │  │
                              │  │   - MinioConfig           │  │
                              │  │   - RedisConfig           │  │
                              │  │   - SecurityConfig        │  │
                              │  └──────────┬────────────────┘  │
                              │             │                    │
                              │  ┌──────────▼────────────────┐  │
                              │  │   DOMAIN LAYER            │  │
                              │  │   - User (Entity)         │  │
                              │  │   - FileMetadata (Doc)    │  │
                              │  │   - Repositories          │  │
                              │  └──────────┬────────────────┘  │
                              └─────────────┼──────────────────┘
                                            │
                        ┌───────────────────┼───────────────────┐
                        │                   │                   │
                        ▼                   ▼                   ▼
        ┌──────────────────────┐ ┌────────────────┐ ┌─────────────────┐
        │  POSTGRESQL (5432)   │ │ MONGODB (27017)│ │  REDIS (6379)   │
        │  ┌────────────────┐  │ │ ┌────────────┐ │ │  ┌───────────┐  │
        │  │  Users Table   │  │ │ │ file_      │ │ │  │   Cache   │  │
        │  │  - id (UUID)   │  │ │ │ metadata   │ │ │  │   Store   │  │
        │  │  - username    │  │ │ │ collection │ │ │  └───────────┘  │
        │  │  - email       │  │ │ └────────────┘ │ └─────────────────┘
        │  │  - password    │  │ └────────────────┘
        │  │  - first_name  │  │
        │  │  - last_name   │  │          ▼
        │  │  - active      │  │ ┌─────────────────┐
        │  │  - created_at  │  │ │  MINIO          │
        │  │  - updated_at  │  │ │  (9000, 9001)   │
        │  └────────────────┘  │ │  ┌───────────┐  │
        └──────────────────────┘ │  │  Object   │  │
                                 │  │  Storage  │  │
                                 │  │  (Files)  │  │
                                 │  └───────────┘  │
                                 └─────────────────┘
                                          ▼
                                 ┌─────────────────┐
                                 │   KEYCLOAK      │
                                 │   (18080)       │
                                 │  ┌───────────┐  │
                                 │  │  Identity │  │
                                 │  │  & Access │  │
                                 │  │  Mgmt     │  │
                                 │  └───────────┘  │
                                 └─────────────────┘
```

---

## Flujo de Peticiones

### 1. Crear Usuario

```
Cliente
  │
  │ POST /api/users
  │ { username, email, password, ... }
  ▼
API Gateway (8080)
  │
  │ Route to core-api
  ▼
Core API (8081)
  │
  │ UserController.createUser()
  ▼
UserService
  │
  │ 1. Validate data
  │ 2. Encode password
  │ 3. Save to PostgreSQL
  │ 4. Clear Redis cache
  ▼
PostgreSQL
  │
  │ INSERT INTO users
  ▼
Return User DTO
  │
  │ Cache in Redis
  ▼
Response to Client
```

### 2. Subir Archivo

```
Cliente
  │
  │ POST /api/files
  │ (multipart/form-data)
  ▼
API Gateway (8080)
  │
  │ Route to core-api
  ▼
Core API (8081)
  │
  │ FileController.uploadFile()
  ▼
FileStorageService
  │
  ├─► MinIO
  │   │ Upload file
  │   │ Get URL
  │   └─► Return
  │
  └─► MongoDB
      │ Save metadata
      │   - filename
      │   - size
      │   - content-type
      │   - minio-url
      │   - uploaded-by
      └─► Return
  │
  │ Cache in Redis
  ▼
Response with FileMetadata
```

---

## Clean Architecture - Dependencias

```
┌─────────────────────────────────────────────────────────┐
│                   PRESENTATION LAYER                     │
│              (Controllers, REST Endpoints)               │
└────────────────────────┬────────────────────────────────┘
                         │ depends on
                         ▼
┌─────────────────────────────────────────────────────────┐
│                   APPLICATION LAYER                      │
│            (Use Cases, Services, DTOs)                   │
└────────────────────────┬────────────────────────────────┘
                         │ depends on
                         ▼
┌─────────────────────────────────────────────────────────┐
│                     DOMAIN LAYER                         │
│           (Entities, Business Rules)                     │
│              NO DEPENDENCIES                             │
└─────────────────────────┬───────────────────────────────┘
                         ▲ implements
                         │
┌────────────────────────┴────────────────────────────────┐
│                 INFRASTRUCTURE LAYER                     │
│    (Database, External Services, Configurations)         │
└─────────────────────────────────────────────────────────┘

Regla: Las capas internas NO conocen las capas externas
```

---

## Microservicios - Service Discovery

```
┌──────────────────────────────────────────────────────────┐
│              EUREKA SERVER (8761)                         │
│  ┌────────────────────────────────────────────────────┐  │
│  │           SERVICE REGISTRY                          │  │
│  │                                                      │  │
│  │  ┌────────────┐  ┌────────────┐  ┌─────────────┐  │  │
│  │  │ api-gateway│  │  core-api  │  │  (future)   │  │  │
│  │  │            │  │            │  │  services   │  │  │
│  │  │ Instance 1 │  │ Instance 1 │  │             │  │  │
│  │  └────────────┘  └────────────┘  └─────────────┘  │  │
│  │                                                      │  │
│  │  ┌──────────────────────────────────────────────┐  │  │
│  │  │ Health Checks, Load Balancing                │  │  │
│  │  │ Service Location, Failover                   │  │  │
│  │  └──────────────────────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────┘
           │                    │                   │
           │ Register           │ Register          │ Discover
           │                    │                   │
           ▼                    ▼                   ▼
    ┌─────────────┐      ┌──────────┐       ┌───────────┐
    │ API Gateway │      │ Core API │       │  Clients  │
    └─────────────┘      └──────────┘       └───────────┘
```

---

## Datos y Persistencia

### PostgreSQL (SQL - Structured Data)
```sql
users
├── id (UUID, PK)
├── username (VARCHAR, UNIQUE)
├── email (VARCHAR, UNIQUE)
├── password (VARCHAR, HASHED)
├── first_name (VARCHAR)
├── last_name (VARCHAR)
├── active (BOOLEAN)
├── created_at (TIMESTAMP)
└── updated_at (TIMESTAMP)
```

### MongoDB (NoSQL - Document Store)
```json
file_metadata
{
  "_id": "ObjectId",
  "fileName": "uuid_originalname.ext",
  "originalFileName": "document.pdf",
  "contentType": "application/pdf",
  "fileSize": 1024000,
  "minioObjectName": "uuid_file.pdf",
  "minioUrl": "http://minio:9000/bucket/file",
  "uploadedBy": "username",
  "customMetadata": {},
  "createdAt": "ISODate",
  "updatedAt": "ISODate"
}
```

### Redis (Cache)
```
Key: users::{userId}
Value: UserResponseDTO (JSON)
TTL: 1 hour

Key: files::{fileId}
Value: FileMetadataDTO (JSON)
TTL: 1 hour
```

---

## Seguridad

```
┌──────────────────────────────────────────────────────┐
│              SPRING SECURITY FILTER CHAIN            │
│                                                       │
│  1. CorsFilter                                        │
│      └─► Allow cross-origin requests                 │
│                                                       │
│  2. CSRF Disabled (for API)                          │
│                                                       │
│  3. Authorization Rules                               │
│      ├─► /actuator/** → PERMIT ALL                   │
│      ├─► /api/health/** → PERMIT ALL                 │
│      ├─► /api/auth/** → PERMIT ALL                   │
│      └─► /** → AUTHENTICATED                         │
│                                                       │
│  4. Stateless Session (JWT)                          │
│      └─► No session cookies                          │
│                                                       │
│  5. Password Encoder (BCrypt)                        │
│      └─► Hash passwords before saving                │
│                                                       │
└──────────────────────────────────────────────────────┘
                      │
                      ▼
          ┌───────────────────────┐
          │   KEYCLOAK (18080)    │
          │  Identity Provider    │
          │  - User Management    │
          │  - OAuth2 / OIDC      │
          │  - SSO                │
          └───────────────────────┘
```

---

## Escalabilidad

### Horizontal Scaling
```
                   ┌─── core-api:8081 (instance 1)
                   │
API Gateway ───────┼─── core-api:8082 (instance 2)
                   │
                   └─── core-api:8083 (instance 3)

                   Round-robin Load Balancing
                   via Eureka Client
```

### Vertical Scaling
```
Increase resources per container:
- CPU limits
- Memory limits
- Database connections pool
```

---

## Monitoreo y Observabilidad

```
┌────────────────────────────────────────────────┐
│          ACTUATOR ENDPOINTS                     │
│                                                 │
│  /actuator/health    - Health status            │
│  /actuator/info      - Application info         │
│  /actuator/metrics   - Metrics                  │
│                                                 │
└────────────────────────────────────────────────┘

┌────────────────────────────────────────────────┐
│          EUREKA DASHBOARD                       │
│                                                 │
│  http://localhost:8761                          │
│  - Registered services                          │
│  - Instances status                             │
│  - Replica information                          │
│                                                 │
└────────────────────────────────────────────────┘
```

---

## Resumen de Puertos

| Servicio | Puerto | URL |
|----------|--------|-----|
| Eureka Server | 8761 | http://localhost:8761 |
| API Gateway | 8080 | http://localhost:8080 |
| Core API | 8081 | http://localhost:8081 |
| PostgreSQL | 5432 | jdbc:postgresql://localhost:5432/proyecto_db |
| MongoDB | 27017 | mongodb://localhost:27017/proyecto_metadata |
| Redis | 6379 | redis://localhost:6379 |
| MinIO API | 9000 | http://localhost:9000 |
| MinIO Console | 9001 | http://localhost:9001 |
| Keycloak | 18080 | http://localhost:18080 |

---

**Arquitectura diseñada para:**
- ✅ Escalabilidad horizontal
- ✅ Alta disponibilidad
- ✅ Mantenibilidad
- ✅ Testabilidad
- ✅ Independencia de frameworks
- ✅ Separación de responsabilidades
