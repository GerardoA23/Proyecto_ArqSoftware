# Proyecto EspeArqSoftware - Sistema de Gestión de Archivos

Sistema completo de gestión de archivos con autenticación, procesamiento asíncrono y notificaciones en tiempo real.

## 🏗️ Arquitectura

### Microservicios

- **core-api** (3 instancias): API principal con WebSocket para subida/compartición de archivos
- **minio-uploader-service**: Gestión de almacenamiento en MinIO
- **hash-generator-service**: Generación de hashes para archivos
- **metadata-extractor-service**: Extracción de metadatos
- **encryptor-service**: Encriptación/desencriptación de archivos
- **soap-service**: Servicio SOAP para desencriptación
- **eureka-server**: Descubrimiento de servicios
- **api-gateway**: Gateway con load balancer

### Infraestructura

- **Keycloak**: Autenticación y autorización OAuth2/OIDC
- **PostgreSQL**: Base de datos (Master-Slave replication)
- **MinIO**: Almacenamiento de objetos S3-compatible
- **MongoDB**: Metadatos de archivos
- **Redis**: Caché y sesiones
- **RabbitMQ**: Mensajería asíncrona
- **Nginx**: Reverse proxy y load balancer

## 🚀 Inicio Rápido

### Prerrequisitos

- Docker y Docker Compose
- Java 17+
- Node.js 20+
- Maven 3.8+

### Levantar Infraestructura

```powershell
cd infrastructure
.\start-proyecto-completo.ps1
```

Este script:
1. Levanta toda la infraestructura (bases de datos, Keycloak, MinIO, etc.)
2. Compila y despliega todos los microservicios
3. Construye y despliega el frontend

### Acceso

- **Frontend**: http://localhost:3001
- **Keycloak**: http://localhost:18080
- **API Gateway**: http://localhost:8080
- **MinIO Console**: http://localhost:9001

### Credenciales por Defecto

**Keycloak Admin**:
- Usuario: `admin`
- Password: `admin123`

**Usuarios de Prueba**:
- `karen18` / `password123`
- `tatiana23` / `password123`

**MinIO**:
- Access Key: `minioadmin`
- Secret Key: `minioadmin123`

## 📁 Estructura del Proyecto

```
Proyecto_ArqSoftware/
├── core-api/                    # API principal (Java Spring Boot)
├── minio-uploader-service/      # Servicio de carga a MinIO
├── hash-generator-service/      # Generación de hashes
├── metadata-extractor-service/  # Extracción de metadatos
├── encryptor-service/           # Encriptación
├── soap-service/                # Servicio SOAP
├── eureka-server/               # Service Discovery
├── api-gateway/                 # Gateway
├── frontend/                    # Aplicación Vue 3
└── infrastructure/              # Docker Compose y configuración
```

## ✨ Características Principales

### Gestión de Archivos

- ✅ Subida de archivos vía WebSocket con progreso en tiempo real
- ✅ Descarga de archivos
- ✅ Eliminación de archivos
- ✅ Búsqueda y filtrado
- ✅ Vista de detalles con metadatos

### Procesamiento Asíncrono

- ✅ Generación automática de hashes (MD5, SHA-256)
- ✅ Extracción de metadatos (imágenes, PDFs, documentos)
- ✅ Encriptación de archivos sensibles
- ✅ Pipeline de procesamiento con RabbitMQ

### Compartición de Archivos

- ✅ Compartir archivos con otros usuarios
- ✅ Notificaciones en tiempo real vía WebSocket
- ✅ Agregar archivos compartidos a "Mis archivos"
- ✅ Historial de notificaciones persistente

### Seguridad

- ✅ Autenticación OAuth2 con Keycloak
- ✅ JWT para autenticación de API y WebSocket
- ✅ Control de acceso basado en roles
- ✅ Validación de permisos en descarga/eliminación

### Alta Disponibilidad

- ✅ 3 instancias de core-api con load balancing
- ✅ PostgreSQL Master-Slave replication
- ✅ Redis para caché distribuida
- ✅ Circuit breakers y retries

## 🛠️ Tecnologías

### Backend

- **Framework**: Spring Boot 3.x
- **Comunicación**: REST, WebSocket (STOMP), SOAP
- **Mensajería**: RabbitMQ (AMQP)
- **Bases de Datos**: PostgreSQL, MongoDB, Redis
- **Almacenamiento**: MinIO (S3)
- **Service Discovery**: Netflix Eureka
- **API Gateway**: Spring Cloud Gateway

### Frontend

- **Framework**: Vue 3 (Composition API)
- **UI**: Vuetify 3
- **State Management**: Pinia
- **WebSocket**: STOMP.js
- **HTTP Client**: Axios
- **Routing**: Vue Router 4

## 📊 Flujos Principales

### Subida de Archivos

1. Usuario selecciona archivos en el frontend
2. Frontend establece conexión WebSocket
3. Archivos se envían vía WebSocket al core-api
4. core-api guarda metadata en PostgreSQL
5. core-api envía archivo a minio-uploader-service
6. minio-uploader sube a MinIO
7. core-api publica evento en RabbitMQ
8. Servicios de procesamiento consumen eventos:
   - hash-generator calcula hashes
   - metadata-extractor extrae metadatos
   - encryptor encripta si es necesario
9. Resultados se persisten en MongoDB y PostgreSQL

### Compartición de Archivos

1. Usuario A selecciona archivo y destinatarios
2. Frontend envía mensaje WebSocket `/app/file/share`
3. core-api crea notificación en PostgreSQL
4. core-api envía notificación vía WebSocket a Usuario B
5. Usuario B recibe notificación en tiempo real
6. Usuario B puede agregar archivo a sus archivos
7. core-api copia metadata y mantiene referencia al mismo objeto en MinIO

## 🔧 Configuración

### Variables de Entorno

Ver archivos `.env` en cada servicio para configuración detallada.

### Puertos

- Frontend: 3001
- Core API (3 instancias): 8081, 8091, 8092
- API Gateway: 8080
- Eureka: 8761
- Keycloak: 18080
- PostgreSQL Master: 5432
- PostgreSQL Slaves: 5433, 5434
- MongoDB: 27017
- Redis: 6379
- RabbitMQ: 5672, 15672
- MinIO: 9000, 9001

## 📝 Desarrollo

### Compilar Backend

```powershell
cd core-api
mvn clean package -DskipTests
```

### Desarrollar Frontend

```powershell
cd frontend
npm install
npm run dev
```

### Construir Imágenes Docker

```powershell
# Backend
cd core-api
docker build -t proyecto-espearqsoftware-core-api .

# Frontend
cd frontend
docker build -t proyecto-espearqsoftware-frontend .
```

## 🧪 Testing

```powershell
# Backend
mvn test

# Frontend
npm run test
```

## 📚 Documentación Adicional

- **Infraestructura**: `infrastructure/README-GESTION-COMPLETA.md`
- **Keycloak**: `infrastructure/KEYCLOAK_SETUP.md`
- **Frontend**: Archivos `*_GUIDE.md` en directorio frontend

## 👥 Autores

Proyecto desarrollado para el curso de Arquitectura de Software - Especialización Universidad.

## 📄 Licencia

Proyecto académico - Todos los derechos reservados.
