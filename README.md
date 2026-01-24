# Proyecto EspeArqSoftware

Sistema distribuido con Clean Architecture, Spring Boot y microservicios usando PostgreSQL, MongoDB, Redis, MinIO y Keycloak.

## 📋 Requisitos del Sistema

### Software Necesario
- **Java 17+** (JDK)
- **Maven 3.8+**
- **Docker Desktop** 4.20+
- **Git**
- **VS Code** o **IntelliJ IDEA**

### Puertos Requeridos
- `8761` - Eureka Server (Service Discovery)
- `8080` - API Gateway
- `8081` - Core API
- `5432` - PostgreSQL
- `27017` - MongoDB
- `6379` - Redis
- `9000` - MinIO API
- `9001` - MinIO Console
- `18080` - Keycloak

## 🚀 Instalación y Configuración

### 1. Clonar o ubicar el proyecto

```bash
cd Proyecto.EspeArqSoftware
```

### 2. Configurar Variables de Entorno

Las variables de entorno están configuradas en `infrastructure/.env`:

```env
# PostgreSQL
POSTGRES_USER=admin
POSTGRES_PASSWORD=admin123
POSTGRES_DB=proyecto_db

# MongoDB
MONGO_INITDB_ROOT_USERNAME=admin
MONGO_INITDB_ROOT_PASSWORD=admin123

# MinIO
MINIO_ROOT_USER=minioadmin
MINIO_ROOT_PASSWORD=minioadmin123

# Keycloak
KEYCLOAK_ADMIN=admin
KEYCLOAK_ADMIN_PASSWORD=admin123
```

> **✅ Nota sobre Keycloak:** El realm `espearqsoftware-realm` se importa **automáticamente** al iniciar Docker. No se requiere configuración manual. Ver [KEYCLOAK_INTEGRATION.md](KEYCLOAK_INTEGRATION.md) para detalles.

### 3. Levantar Infraestructura con Docker

```bash
cd infrastructure
docker-compose up -d

# Verificar que todos los contenedores estén corriendo
docker-compose ps

# Esperar 30-60 segundos para que Keycloak importe el realm automáticamente
```

### 4. Compilar el Proyecto

```bash
# Volver a la raíz del proyecto
cd ..

# Compilar todos los módulos
mvn clean install -DskipTests
```

### 5. Iniciar Todo el Sistema (Recomendado)

**Con Docker - Un solo comando para TODO:**

```powershell
cd infrastructure
.\start-proyecto-completo.ps1
```

Este script inicia:
- ✅ Toda la infraestructura (PostgreSQL, MongoDB, Redis, RabbitMQ, MinIO, Keycloak)
- ✅ Todos los microservicios (core-api + 4 servicios pipeline)
- ✅ Health checks y estado del sistema

**Detener todo:**

```powershell
cd infrastructure
.\stop-proyecto-completo.ps1
```

---

### 5b. Opción Alternativa: Maven (Sin Docker para microservicios)

Si prefieres ejecutar los microservicios con Maven localmente:

```bash
# Terminal 1 - Eureka Server
cd eureka-server
mvn spring-boot:run

# Terminal 2 - API Gateway
cd api-gateway
mvn spring-boot:run

# Terminal 3 - Core API
cd core-api
mvn spring-boot:run
```

> ⚠️ **Nota:** Aún necesitas la infraestructura (PostgreSQL, MongoDB, etc.) corriendo en Docker.

---

### 6. Verificar Servicios

Accede a las siguientes URLs para verificar que todo esté funcionando:

| Servicio | URL | Credenciales |
|----------|-----|--------------|
| **Eureka Dashboard** | http://localhost:8761 | - |
| **API Gateway** | http://localhost:8080 | - |
| **Core API Health** | http://localhost:8081/health | - |
| **MinIO Console** | http://localhost:9001 | minioadmin / minioadmin123 |
| **Keycloak** | http://localhost:18080 | admin / admin123 |

## 📁 Estructura del Proyecto

```
Proyecto.EspeArqSoftware/
├── pom.xml                          # Parent POM
├── README.md
│
├── eureka-server/                   # Service Discovery (Puerto 8761)
│   ├── pom.xml
│   └── src/main/
│       ├── java/.../EurekaServerApplication.java
│       └── resources/application.yml
│
├── api-gateway/                     # API Gateway (Puerto 8080)
│   ├── pom.xml
│   └── src/main/
│       ├── java/.../ApiGatewayApplication.java
│       └── resources/application.yml
│
├── core-api/                        # Core REST API (Puerto 8081)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/espearqsoftware/coreapi/
│       │   ├── CoreApiApplication.java
│       │   ├── domain/              # Capa de Dominio
│       │   │   ├── entity/          # Entidades JPA y MongoDB
│       │   │   └── repository/      # Interfaces de repositorio
│       │   ├── application/         # Capa de Aplicación
│       │   │   ├── dto/             # Data Transfer Objects
│       │   │   ├── service/         # Lógica de negocio
│       │   │   └── usecase/         # Casos de uso
│       │   ├── infrastructure/      # Capa de Infraestructura
│       │   │   ├── config/          # Configuraciones (MinIO, Redis)
│       │   │   ├── persistence/     # Implementaciones de persistencia
│       │   │   └── security/        # Configuración de seguridad
│       │   └── presentation/        # Capa de Presentación
│       │       └── controller/      # REST Controllers
│       └── resources/application.yml
│
└── infrastructure/                  # Configuración Docker
    ├── docker-compose.yml
    ├── .env
    └── resources/
```

## 🏗️ Arquitectura Clean Architecture

El proyecto sigue los principios de Clean Architecture dividido en capas:

### 1. **Domain Layer** (Capa de Dominio)
- **Entities**: Entidades de negocio (`User`, `FileMetadata`)
- **Repositories**: Interfaces de repositorio (Spring Data JPA/MongoDB)
- **Sin dependencias externas**: Solo lógica de negocio pura

### 2. **Application Layer** (Capa de Aplicación)
- **DTOs**: Objetos de transferencia de datos
- **Services**: Lógica de negocio y casos de uso
- **Use Cases**: Implementaciones específicas de casos de uso

### 3. **Infrastructure Layer** (Capa de Infraestructura)
- **Config**: Configuraciones de MinIO, Redis, bases de datos
- **Security**: Configuración de Spring Security
- **Persistence**: Implementaciones de acceso a datos

### 4. **Presentation Layer** (Capa de Presentación)
- **Controllers**: REST Controllers (endpoints HTTP)

## 🔧 Tecnologías Utilizadas

| Categoría | Tecnología |
|-----------|------------|
| **Framework** | Spring Boot 3.2.1 |
| **Service Discovery** | Netflix Eureka |
| **API Gateway** | Spring Cloud Gateway |
| **Base de Datos SQL** | PostgreSQL 17 |
| **Base de Datos NoSQL** | MongoDB |
| **Cache** | Redis |
| **Object Storage** | MinIO |
| **Identity Server** | Keycloak |
| **Build Tool** | Maven |
| **Java Version** | Java 17 |

## 📝 Endpoints Principales

### Users API
```
POST   /users              - Crear usuario
GET    /users              - Listar todos los usuarios
GET    /users/{id}         - Obtener usuario por ID
GET    /users/username/{username} - Obtener usuario por username
PUT    /users/{id}         - Actualizar usuario
DELETE /users/{id}         - Eliminar usuario
```

### Files API
```
POST   /files              - Subir archivo
GET    /files              - Listar todos los archivos
GET    /files/{id}/metadata - Obtener metadata del archivo
GET    /files/{id}/download - Descargar archivo
GET    /files/user/{username} - Listar archivos por usuario
DELETE /files/{id}          - Eliminar archivo
```

### Health Check
```
GET    /health             - Estado del servicio
```

## 🧪 Pruebas con cURL

### Crear un usuario
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "password123",
    "firstName": "Test",
    "lastName": "User"
  }'
```

### Listar usuarios
```bash
curl http://localhost:8080/api/users
```

### Subir archivo
```bash
curl -X POST http://localhost:8080/api/files \
  -F "file=@/path/to/file.pdf" \
  -F "uploadedBy=testuser"
```

### Listar archivos
```bash
curl http://localhost:8080/api/files
```

## 🐛 Troubleshooting

### Problema: Puertos ocupados
```bash
# Windows - Ver qué proceso está usando un puerto
netstat -ano | findstr :8080

# Matar proceso
taskkill /PID <PID> /F
```

### Problema: Docker containers no inician
```bash
# Ver logs
docker-compose logs <servicio>

# Reiniciar servicio
docker-compose restart <servicio>

# Limpiar todo y empezar de nuevo
docker-compose down -v
docker-compose up -d
```

### Problema: Compilación Maven falla
```bash
# Limpiar y reinstalar
mvn clean install -U

# Si persiste, limpiar repositorio local
rm -rf ~/.m2/repository/com/espearqsoftware
mvn clean install
```

## 📚 Recursos Adicionales

- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [Spring Cloud Documentation](https://spring.io/projects/spring-cloud)
- [Clean Architecture by Robert C. Martin](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
- [PostgreSQL Documentation](https://www.postgresql.org/docs/)
- [MongoDB Documentation](https://www.mongodb.com/docs/)
- [MinIO Documentation](https://min.io/docs/minio/linux/index.html)
- [Keycloak Documentation](https://www.keycloak.org/documentation)

## 👥 Autor

Proyecto desarrollado para la Especialización en Arquitectura de Software.

## 📄 Licencia

Este proyecto es de uso académico.

---

**🎯 Sistema desarrollado con Spring Boot 3.2, Clean Architecture y microservicios**
