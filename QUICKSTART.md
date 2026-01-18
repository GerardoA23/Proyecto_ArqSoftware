# 🚀 Quick Start - EspeArqSoftware

Guía rápida para iniciar el proyecto en **menos de 5 minutos**.

---

## ✅ Pre-requisitos Verificados

```powershell
# Verificar instalaciones
java -version          # Java 17+
mvn -version          # Maven 3.8+
docker --version      # Docker Desktop
```

---

## 🏃 Inicio Rápido (3 Pasos)

### 1️⃣ Iniciar Infraestructura

```powershell
cd infrastructure
docker compose up -d
```

**⏱️ Esperar 60 segundos** para que Keycloak importe el realm automáticamente.

### 2️⃣ Compilar Proyecto

```powershell
cd ..
mvn clean install -DskipTests
```

### 3️⃣ Iniciar Microservicios

```powershell
# Terminal 1 - Eureka (Service Discovery)
cd eureka-server
mvn spring-boot:run

# Terminal 2 - API Gateway (esperar 30s después de Eureka)
cd api-gateway
mvn spring-boot:run

# Terminal 3 - Core API (esperar 30s después de Gateway)
cd core-api
mvn spring-boot:run
```

---

## 🎯 Verificar que Todo Funciona

### 1. Eureka Dashboard
```
http://localhost:8761
```
Deberías ver `API-GATEWAY` y `CORE-API` registrados.

### 2. Health Check
```
http://localhost:8081/health
```
Debe responder: `{"status":"UP"}`

### 3. Keycloak (Importado Automáticamente)
```
http://localhost:18080
Usuario: admin
Password: admin
```
Selecciona realm: `espearqsoftware-realm` ✅

---

## 🧪 Primera Prueba

### 1. Crear Usuario
```http
POST http://localhost:8080/api/users
Content-Type: application/json

{
  "username": "testuser",
  "email": "test@example.com",
  "password": "Password123!",
  "firstName": "Test",
  "lastName": "User"
}
```

✅ Esto guarda el usuario en **PostgreSQL** y **Keycloak**.

### 2. Obtener Token
```http
POST http://localhost:18080/realms/espearqsoftware-realm/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

grant_type=password&client_id=espearqsoftware-client&client_secret=espearqsoftware-secret-2026&username=testuser&password=Password123!
```

### 3. Usar Token
```http
GET http://localhost:8080/api/users
Authorization: Bearer <tu_token_aquí>
```

---

## 🔗 URLs Importantes

| Servicio | URL | Credenciales |
|----------|-----|--------------|
| Eureka | http://localhost:8761 | - |
| API Gateway | http://localhost:8080 | - |
| Core API | http://localhost:8081 | - |
| Keycloak | http://localhost:18080 | admin/admin |
| MinIO Console | http://localhost:9001 | minioadmin/minioadmin123 |

---

## 📚 Documentación Completa

- [README.md](README.md) - Documentación principal
- [KEYCLOAK_INTEGRATION.md](KEYCLOAK_INTEGRATION.md) - Integración de Keycloak
- [infrastructure/KEYCLOAK_SETUP.md](infrastructure/KEYCLOAK_SETUP.md) - Setup automático
- [ARQUITECTURA.md](ARQUITECTURA.md) - Arquitectura del sistema

---

## 🛑 Detener Todo

```powershell
# Detener microservicios (Ctrl+C en cada terminal)

# Detener infraestructura
cd infrastructure
docker compose down
```

---

**¡Listo! 🎉** El proyecto está corriendo con **Keycloak autoconfigurado**.
