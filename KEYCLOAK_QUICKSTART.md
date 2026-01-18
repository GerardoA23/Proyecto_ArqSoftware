# 🚀 Guía Rápida - Keycloak Authentication Setup

## 📋 Resumen

Esta guía te ayudará a configurar y probar la autenticación con Keycloak en el proyecto **Proyecto.EspeArqSoftware**.

---

## 🔧 1. Configuración Inicial

### 1.1 Levantar Infraestructura

```powershell
# Navegar a la carpeta de infraestructura
cd infrastructure

# Iniciar PostgreSQL
docker-compose -f docker-compose.postgres.yml up -d

# Iniciar Keycloak (esperar a que esté healthy)
docker-compose -f docker-compose.keycloack.yml up -d

# Verificar que Keycloak esté corriendo
docker ps | findstr keycloak

# Ver logs de Keycloak
docker logs keycloak.identity -f
```

### 1.2 Acceder a Keycloak Admin Console

1. Abrir navegador en: http://localhost:18080
2. Credenciales:
   - **Username:** admin
   - **Password:** admin

### 1.3 Configurar Realm y Cliente

#### Opción A: Import Automático (Recomendado)

El realm se importa automáticamente desde `infrastructure/resources/keycloak-realm-export.json`

#### Opción B: Configuración Manual

**1. Crear Realm:**
- Click en dropdown "master" (arriba izquierda)
- Click "Create Realm"
- Name: `espearqsoftware-realm`
- Click "Create"

**2. Crear Cliente para la API:**
- Navegar a: Clients → Create Client
- Client ID: `espearqsoftware-client`
- Client authentication: OFF (public client)
- Standard flow: ON
- Direct access grants: ON (para password grant)
- Click "Save"

**3. Crear Roles:**
- Navegar a: Realm Roles → Create Role
- Crear roles:
  - `USER`
  - `ADMIN`
  - `MANAGER`

**4. Crear Usuario de Prueba:**
- Navegar a: Users → Add user
- Username: `testuser`
- Email: `testuser@example.com`
- First name: `Test`
- Last name: `User`
- Email verified: ON
- Click "Create"

**5. Asignar Contraseña:**
- En la página del usuario, ir a: Credentials tab
- Click "Set password"
- Password: `test123`
- Temporary: OFF
- Click "Save"

**6. Asignar Roles:**
- En la página del usuario, ir a: Role mapping tab
- Click "Assign role"
- Seleccionar `USER`
- Click "Assign"

---

## 🏃 2. Iniciar Aplicación

### 2.1 Compilar el Proyecto

```powershell
# Desde la raíz del proyecto Proyecto.EspeArqSoftware
cd Proyecto.EspeArqSoftware

# Compilar con Maven
mvn clean install -DskipTests
```

### 2.2 Iniciar Core API

```powershell
# Opción 1: Maven
cd core-api
mvn spring-boot:run

# Opción 2: JAR
java -jar target/core-api-1.0.0.jar

# Opción 3: Script PowerShell
.\core-api\start-core-api.ps1
```

### 2.3 Verificar que está corriendo

```powershell
# Verificar health
curl http://localhost:8081/actuator/health

# Debería retornar: {"status":"UP"}
```

---

## 🧪 3. Probar Autenticación

### 3.1 Usando cURL

#### **Login**
```powershell
curl -X POST http://localhost:8081/api/auth/login `
  -H "Content-Type: application/json" `
  -d '{
    "username": "testuser",
    "password": "test123"
  }'
```

**Response esperado:**
```json
{
  "accessToken": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 300,
  "refreshExpiresIn": 1800
}
```

#### **Obtener Información del Usuario**
```powershell
# Guardar el token en una variable
$token = "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."

curl -X GET http://localhost:8081/api/auth/me `
  -H "Authorization: Bearer $token"
```

**Response esperado:**
```json
{
  "userId": "abc123-def456-ghi789",
  "username": "testuser",
  "email": "testuser@example.com",
  "firstName": "Test",
  "lastName": "User",
  "fullName": "Test User",
  "roles": ["ROLE_USER"]
}
```

#### **Refresh Token**
```powershell
curl -X POST http://localhost:8081/api/auth/refresh `
  -H "Content-Type: application/json" `
  -d '{
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
  }'
```

#### **Logout**
```powershell
curl -X POST http://localhost:8081/api/auth/logout `
  -H "Content-Type: application/json" `
  -d '{
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
  }'
```

### 3.2 Usando Postman

**Importar Colección:**

1. Crear nueva colección "Keycloak Auth"
2. Agregar las siguientes requests:

**Request 1: Login**
```
POST http://localhost:8081/api/auth/login
Content-Type: application/json

Body (JSON):
{
  "username": "testuser",
  "password": "test123"
}

Tests Script:
pm.test("Status is 200", function () {
    pm.response.to.have.status(200);
});

pm.test("Has access token", function () {
    var json = pm.response.json();
    pm.expect(json.accessToken).to.exist;
    pm.environment.set("access_token", json.accessToken);
    pm.environment.set("refresh_token", json.refreshToken);
});
```

**Request 2: Get Current User**
```
GET http://localhost:8081/api/auth/me
Authorization: Bearer {{access_token}}
```

**Request 3: Get Users (Protected)**
```
GET http://localhost:8081/api/users
Authorization: Bearer {{access_token}}
```

**Request 4: Refresh Token**
```
POST http://localhost:8081/api/auth/refresh
Content-Type: application/json

Body (JSON):
{
  "refreshToken": "{{refresh_token}}"
}
```

---

## 🔍 4. Troubleshooting

### 4.1 Keycloak no inicia

**Problema:** `docker ps` no muestra keycloak.identity

**Solución:**
```powershell
# Ver logs
docker logs keycloak.identity

# Si hay error de puerto ocupado:
# 1. Cambiar puerto en .env:
KEYCLOAK_HTTP_PORT=28080

# 2. Actualizar application.yml con el nuevo puerto
# 3. Reiniciar:
docker-compose -f docker-compose.keycloack.yml down
docker-compose -f docker-compose.keycloack.yml up -d
```

### 4.2 Error 401 Unauthorized

**Problema:** Token inválido o expirado

**Solución:**
```powershell
# 1. Verificar que el token no esté expirado (default 5 minutos)
# 2. Hacer login nuevamente
# 3. Verificar que el issuer URI sea correcto en application.yml
```

### 4.3 Error de conexión a Keycloak

**Problema:** Core API no puede conectarse a Keycloak

**Solución:**
```yaml
# En application.yml, verificar:
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:18080/realms/espearqsoftware-realm
          # ↑ Debe coincidir con el puerto de Keycloak

keycloak:
  admin:
    server-url: http://localhost:18080
    # ↑ Mismo puerto
  auth:
    token-url: http://localhost:18080/realms/espearqsoftware-realm/protocol/openid-connect/token
    # ↑ Mismo puerto
```

### 4.4 Error al crear usuario

**Problema:** KeycloakAdminConfig no se inicializa

**Solución:**
```powershell
# 1. Verificar que Keycloak esté corriendo
docker ps | findstr keycloak

# 2. Verificar credenciales en application.yml:
keycloak:
  admin:
    username: admin      # Default
    password: admin      # Default
    client-id: admin-cli # Default para admin

# 3. Reiniciar la aplicación
```

---

## 📊 5. Verificación de Componentes

### 5.1 Checklist de Servicios

```powershell
# ✅ PostgreSQL
docker ps | findstr postgres

# ✅ Keycloak
docker ps | findstr keycloak

# ✅ Core API
curl http://localhost:8081/actuator/health

# ✅ Eureka (opcional)
curl http://localhost:8761
```

### 5.2 Endpoints Disponibles

| Endpoint | Method | Auth | Descripción |
|----------|--------|------|-------------|
| `/api/auth/login` | POST | ❌ | Login |
| `/api/auth/refresh` | POST | ❌ | Refresh token |
| `/api/auth/logout` | POST | ❌ | Logout |
| `/api/auth/me` | GET | ✅ | Usuario actual |
| `/api/users` | GET | ✅ | Listar usuarios |
| `/api/users` | POST | ❌ | Crear usuario |
| `/actuator/health` | GET | ❌ | Health check |

---

## 📚 6. Documentación Adicional

- [KEYCLOAK_INTEGRATION.md](./KEYCLOAK_INTEGRATION.md) - Documentación técnica detallada
- [KEYCLOAK_ANALYSIS_AND_IMPROVEMENTS.md](./KEYCLOAK_ANALYSIS_AND_IMPROVEMENTS.md) - Análisis comparativo
- [KEYCLOAK_IMPLEMENTATION_SUMMARY.md](./KEYCLOAK_IMPLEMENTATION_SUMMARY.md) - Resumen de implementación
- [ARQUITECTURA.md](./ARQUITECTURA.md) - Arquitectura del proyecto

---

## 🆘 7. Soporte

### Logs Útiles

```powershell
# Logs de Keycloak
docker logs keycloak.identity -f

# Logs de PostgreSQL
docker logs postgres.db -f

# Logs de Core API
# (Si se ejecuta con Maven, aparecen en la consola)
```

### Comandos de Limpieza

```powershell
# Limpiar todo y empezar de cero
docker-compose -f docker-compose.keycloack.yml down -v
docker-compose -f docker-compose.postgres.yml down -v

# Eliminar imágenes
docker rmi quay.io/keycloak/keycloak:26.4.2
docker rmi postgres:17

# Recompilar y reiniciar
mvn clean install -DskipTests
mvn spring-boot:run
```

---

**¡Listo! Tu sistema de autenticación con Keycloak está configurado y funcionando! 🎉**

---

**Última actualización:** Enero 2026  
**Versión:** 1.0
