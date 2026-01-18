# 🔐 INTEGRACIÓN DE KEYCLOAK - EspeArqSoftware

## 📋 Resumen de la Integración

Este proyecto implementa una **sincronización dual** entre PostgreSQL y Keycloak para gestión de usuarios:

- **Keycloak**: Maneja autenticación y autorización (OAuth2/OIDC)
- **PostgreSQL**: Almacena datos de usuario adicionales y específicos del negocio

---

## 🏗️ Arquitectura de Autenticación

```
┌─────────────────┐      ┌─────────────────┐      ┌─────────────────┐
│   Cliente       │      │   Core API      │      │   Keycloak      │
│   (Postman)     │────→ │   (Spring)      │────→ │   (OAuth2)      │
└─────────────────┘      └─────────────────┘      └─────────────────┘
                                │
                                ↓
                         ┌─────────────────┐
                         │   PostgreSQL    │
                         │   (Usuarios)    │
                         └─────────────────┘
```

### Flujo de Creación de Usuario

1. **Cliente** envía request a `POST /api/users`
2. **Core API** valida y procesa:
   - Crea usuario en **Keycloak** (Admin Client API)
   - Obtiene `keycloak_id`
   - Guarda usuario en **PostgreSQL** con referencia a Keycloak
3. **Resultado**: Usuario sincronizado en ambos sistemas

### Flujo de Autenticación

1. **Cliente** solicita token a Keycloak:
   ```
   POST http://localhost:18080/realms/espearqsoftware-realm/protocol/openid-connect/token
   ```
2. **Keycloak** valida credenciales y retorna JWT
3. **Cliente** usa JWT en header `Authorization: Bearer <token>`
4. **Core API** valida JWT automáticamente (OAuth2 Resource Server)

---

## ⚙️ Configuración Implementada

### 1. Dependencies (pom.xml)

```xml
<!-- OAuth2 Resource Server -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>

<!-- Keycloak Admin Client -->
<dependency>
    <groupId>org.keycloak</groupId>
    <artifactId>keycloak-admin-client</artifactId>
    <version>23.0.3</version>
</dependency>
```

### 2. Application Configuration (application.yml)

```yaml
# Keycloak Configuration
keycloak:
  realm: espearqsoftware-realm
  auth-server-url: http://localhost:18080
  resource: espearqsoftware-client
  
  # Admin Client
  admin:
    server-url: http://localhost:18080
    realm: master
    client-id: admin-cli
    client-secret: ""
    username: admin
    password: admin

# OAuth2 Resource Server
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:18080/realms/espearqsoftware-realm
          jwk-set-uri: http://localhost:18080/realms/espearqsoftware-realm/protocol/openid-connect/certs
```

### 3. Entidad User con Keycloak ID

```java
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    private String username;
    private String email;
    private String password; // BCrypt hash
    
    @Column(name = "keycloak_id", unique = true)
    private String keycloakId; // ✅ Referencia a Keycloak
    
    // ... otros campos
}
```

### 4. Componentes Principales

#### KeycloakConfig
- Configura cliente admin de Keycloak
- Inyecta `Keycloak` bean para administrar usuarios

#### KeycloakUserService
- `createKeycloakUser()`: Crea usuario en Keycloak
- `updateKeycloakUser()`: Actualiza usuario en Keycloak
- `deleteKeycloakUser()`: Elimina usuario de Keycloak
- `setUserEnabled()`: Habilita/deshabilita usuario

#### SecurityConfig
- Configuración de OAuth2 Resource Server
- Validación automática de JWT
- Conversión de roles de Keycloak a Spring Security

#### UserService (Sincronización Dual)
```java
@Transactional
public UserResponseDTO createUser(UserRequestDTO request) {
    // 1. Crear en Keycloak
    String keycloakId = keycloakUserService.createKeycloakUser(...);
    
    // 2. Guardar en PostgreSQL con referencia
    User user = User.builder()
        .username(request.getUsername())
        .keycloakId(keycloakId) // ✅ Vinculación
        .build();
    
    return userRepository.save(user);
}
```

---

## 🚀 Configuración Inicial de Keycloak

### Paso 1: Iniciar Keycloak

```powershell
# Iniciar Docker con Keycloak
docker compose -f infrastructure/docker-compose.yml up -d

# Verificar que esté corriendo
docker ps | Select-String keycloak
```

### Paso 2: Ejecutar Script de Configuración

```powershell
# Desde la raíz del proyecto
cd infrastructure
.\setup-keycloak.ps1
```

El script realiza:
- ✅ Crea realm `espearqsoftware-realm`
- ✅ Crea client `espearqsoftware-client`
- ✅ Configura client secret: `espearqsoftware-secret-2026`
- ✅ Crea roles: `USER`, `ADMIN`, `MANAGER`
- ✅ Configura URLs de redirección

### Paso 3: Verificar Configuración

1. Abrir Keycloak Admin Console:
   ```
   http://localhost:18080
   Username: admin
   Password: admin
   ```

2. Seleccionar realm `espearqsoftware-realm`
3. Verificar en **Clients** → `espearqsoftware-client`
4. Verificar en **Realm roles** los roles creados

---

## 🧪 Pruebas de Integración

### 1. Crear Usuario (Se guarda en PostgreSQL y Keycloak)

```http
POST http://localhost:8080/api/users
Content-Type: application/json

{
  "username": "carlos.espe",
  "email": "carlos@espearqsoftware.com",
  "password": "Password123!",
  "firstName": "Carlos",
  "lastName": "Espinoza"
}
```

**Resultado:**
- ✅ Usuario creado en Keycloak
- ✅ Usuario guardado en PostgreSQL con `keycloak_id`
- ✅ Contraseña hasheada en ambos sistemas

### 2. Obtener Token de Keycloak

```http
POST http://localhost:18080/realms/espearqsoftware-realm/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

grant_type=password&client_id=espearqsoftware-client&client_secret=espearqsoftware-secret-2026&username=carlos.espe&password=Password123!
```

**Respuesta:**
```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCI...",
  "expires_in": 3600,
  "refresh_token": "eyJhbGciOiJIUzI1NiIsInR5cCI...",
  "token_type": "Bearer"
}
```

### 3. Usar Token en Requests

```http
GET http://localhost:8080/api/users
Authorization: Bearer eyJhbGciOiJSUzI1NiIsInR5cCI...
```

**Core API valida automáticamente:**
- ✅ Verifica firma del JWT con clave pública de Keycloak
- ✅ Valida expiración
- ✅ Extrae roles y permisos
- ✅ Crea contexto de seguridad de Spring

---

## 🔄 Flujos de Sincronización

### Crear Usuario
```
Cliente → Core API → Keycloak (crear usuario)
                  → PostgreSQL (guardar con keycloak_id)
```

### Actualizar Usuario
```
Cliente → Core API → Keycloak (actualizar)
                  → PostgreSQL (actualizar)
```

### Eliminar Usuario
```
Cliente → Core API → Keycloak (eliminar)
                  → PostgreSQL (eliminar)
```

### Autenticación
```
Cliente → Keycloak (login) → JWT Token
Cliente → Core API (con token) → Validación automática
```

---

## 🛡️ Seguridad

### Endpoints Públicos (Sin autenticación)
- `/actuator/**`
- `/api/health/**`
- `/api/auth/**`
- `/swagger-ui/**`

### Endpoints Protegidos (Requieren token)
- `/api/users/**`
- `/api/files/**`

### Validación de Token

Spring Security valida automáticamente:
1. Firma digital del JWT
2. Emisor (issuer): `espearqsoftware-realm`
3. Audiencia (audience)
4. Expiración
5. Algoritmo: RS256

---

## 📊 Ventajas de la Sincronización Dual

### PostgreSQL
- ✅ Datos adicionales de negocio
- ✅ Relaciones con otras entidades (archivos, metadatos)
- ✅ Consultas complejas
- ✅ Respaldo y auditoría

### Keycloak
- ✅ Autenticación centralizada
- ✅ OAuth2/OIDC estándar
- ✅ Single Sign-On (SSO)
- ✅ Gestión de sesiones
- ✅ Políticas de contraseñas
- ✅ Autenticación multifactor (MFA)
- ✅ Federación de identidades

---

## 🔧 Configuración de Roles

### En Keycloak Admin
1. **Realm Roles** → Create Role:
   - `USER` (usuarios estándar)
   - `ADMIN` (administradores)
   - `MANAGER` (gestores)

2. **Users** → Select User → Role Mappings
   - Asignar roles desde realm roles

### En Spring Security
```java
@PreAuthorize("hasRole('ADMIN')")
public void deleteUser(UUID id) {
    // Solo accesible por ADMIN
}

@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public UserResponseDTO getUser(UUID id) {
    // Accesible por USER o ADMIN
}
```

---

## 📝 Postman Collection

Agregar estos endpoints a la colección:

### 1. Obtener Token
```
POST {{keycloak_url}}/realms/espearqsoftware-realm/protocol/openid-connect/token
Body (x-www-form-urlencoded):
  grant_type: password
  client_id: espearqsoftware-client
  client_secret: espearqsoftware-secret-2026
  username: {{username}}
  password: {{password}}
```

### 2. Variables de Entorno
```
keycloak_url: http://localhost:18080
api_url: http://localhost:8080
access_token: (se obtiene del login)
```

### 3. Headers Globales
```
Authorization: Bearer {{access_token}}
Content-Type: application/json
```

---

## 🐛 Troubleshooting

### Error: "Failed to create user in Keycloak"
- Verificar que Keycloak esté corriendo
- Verificar credenciales de admin en `application.yml`
- Verificar que el realm `espearqsoftware-realm` exista

### Error: "Invalid token"
- Token expirado (refresh token o login nuevamente)
- Client secret incorrecto
- Realm incorrecto en configuración

### Error: "403 Forbidden"
- Usuario no tiene el rol necesario
- Verificar `@PreAuthorize` en el controller

### Error: "Unable to connect to Keycloak"
- Verificar que Keycloak esté en puerto 18080
- Verificar conectividad: `curl http://localhost:18080/health`

---

## 📚 Referencias

- [Keycloak Documentation](https://www.keycloak.org/documentation)
- [Spring OAuth2 Resource Server](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/index.html)
- [Keycloak Admin REST API](https://www.keycloak.org/docs-api/latest/rest-api/index.html)

---

## ✅ Checklist de Implementación

- [x] Dependencias OAuth2 y Keycloak Admin Client
- [x] Configuración de Keycloak en application.yml
- [x] KeycloakConfig con Admin Client bean
- [x] KeycloakUserService para sincronización
- [x] SecurityConfig con OAuth2 Resource Server
- [x] UserService actualizado con sincronización dual
- [x] Campo keycloak_id en entidad User
- [x] Script setup-keycloak.ps1
- [x] Documentación completa

---

**Última actualización:** 16/01/2026  
**Versión:** 1.0.0  
**Estado:** ✅ Integración Completa
