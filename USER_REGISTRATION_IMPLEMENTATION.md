# Implementación de Registro de Usuarios

## 📋 Resumen

Este documento describe la implementación completa del flujo de registro de usuarios con sincronización dual entre **Keycloak** y **PostgreSQL**.

---

## 🎯 Objetivo

Permitir el registro de nuevos usuarios a través del endpoint `POST /api/users` que:
1. ✅ Crea el usuario en **Keycloak** (servidor de identidad)
2. ✅ Asigna el rol por defecto **USER**
3. ✅ Guarda la información del usuario en **PostgreSQL** con referencia al ID de Keycloak
4. ✅ Retorna la información del usuario creado

---

## 🏗️ Arquitectura de Sincronización Dual

```
┌──────────────────────────────────────────────────────────────┐
│                    User Registration Flow                     │
└──────────────────────────────────────────────────────────────┘

1. Cliente → POST /api/users
   {
     "username": "nuevo.usuario",
     "email": "usuario@example.com",
     "password": "password123",
     "firstName": "Nuevo",
     "lastName": "Usuario"
   }

2. UserController.createUser()
   ↓
3. UserService.createUser()
   
   a) Validación de duplicados
      - Verifica username en PostgreSQL
      - Verifica email en PostgreSQL
   
   b) Crear en Keycloak
      - KeycloakUserService.createUser()
      - Obtener keycloakId del usuario creado
   
   c) Asignar rol por defecto
      - KeycloakUserService.assignRolesToUser(keycloakId, ["USER"])
   
   d) Guardar en PostgreSQL
      - User entity con keycloakId
      - UserRepository.save()
   
   e) Retornar UserResponseDTO

4. Response 201 Created
   {
     "id": "uuid-postgresql",
     "username": "nuevo.usuario",
     "email": "usuario@example.com",
     "firstName": "Nuevo",
     "lastName": "Usuario",
     "active": true,
     "keycloakId": "keycloak-uuid",
     "createdAt": "2024-01-15T10:30:00",
     "updatedAt": "2024-01-15T10:30:00"
   }
```

---

## 📁 Componentes Implementados

### 1. **Entidad User** (`User.java`)

```java
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;                    // ID de PostgreSQL
    
    private String keycloakId;          // ⭐ ID del usuario en Keycloak
    
    private String username;
    private String email;
    private String password;            // Hasheada, solo para referencia
    private String firstName;
    private String lastName;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

**Campos clave:**
- `id`: UUID generado por PostgreSQL
- `keycloakId`: UUID del usuario en Keycloak (referencia de sincronización)

---

### 2. **Repositorio** (`UserRepository.java`)

```java
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByKeycloakId(String keycloakId);  // ⭐ Buscar por ID de Keycloak
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByKeycloakId(String keycloakId);       // ⭐ Verificar existencia
}
```

**Métodos importantes:**
- `findByKeycloakId()`: Buscar usuario por su ID de Keycloak
- `existsByKeycloakId()`: Verificar si existe referencia a Keycloak

---

### 3. **Servicio de Negocio** (`UserService.java`)

#### Método Principal: `createUser()`

```java
@Transactional
public UserResponseDTO createUser(UserRequestDTO request) {
    log.info("Creating user: {}", request.getUsername());

    // 1. Validar duplicados en PostgreSQL
    if (userRepository.existsByUsername(request.getUsername())) {
        throw new RuntimeException("Username already exists");
    }
    if (userRepository.existsByEmail(request.getEmail())) {
        throw new RuntimeException("Email already exists");
    }

    try {
        // 2. Crear usuario en Keycloak
        String keycloakId = keycloakUserService.createUser(
            request.getUsername(),
            request.getEmail(),
            request.getPassword(),
            request.getFirstName(),
            request.getLastName(),
            true  // enabled
        );
        log.info("User created in Keycloak with ID: {}", keycloakId);

        // 3. Asignar rol por defecto "USER"
        try {
            keycloakUserService.assignRolesToUser(keycloakId, List.of("USER"));
            log.info("Default role 'USER' assigned to user: {}", keycloakId);
        } catch (Exception e) {
            log.warn("Failed to assign default role: {}. User created but role not assigned.", e.getMessage());
        }

        // 4. Guardar en PostgreSQL con keycloakId
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .active(true)
                .keycloakId(keycloakId)  // ⭐ Referencia a Keycloak
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        User savedUser = userRepository.save(user);
        log.info("User saved to PostgreSQL with ID: {}", savedUser.getId());

        return mapToDTO(savedUser);

    } catch (Exception e) {
        log.error("Error creating user: {}", e.getMessage(), e);
        throw new RuntimeException("Failed to create user: " + e.getMessage());
    }
}
```

#### Métodos de Gestión de Roles

```java
// Buscar usuario por Keycloak ID
public UserResponseDTO getUserByKeycloakId(String keycloakId) {
    User user = userRepository.findByKeycloakId(keycloakId)
            .orElseThrow(() -> new RuntimeException("User not found with keycloakId: " + keycloakId));
    return mapToDTO(user);
}

// Asignar roles a usuario
@Transactional
public void assignRolesToUser(UUID userId, List<String> roleNames) {
    User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found: " + userId));
    
    if (user.getKeycloakId() == null) {
        throw new RuntimeException("User not linked to Keycloak");
    }
    
    keycloakUserService.assignRolesToUser(user.getKeycloakId(), roleNames);
    log.info("Roles assigned to user {}: {}", userId, roleNames);
}

// Obtener roles de usuario
public List<String> getUserRoles(UUID userId) {
    User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found: " + userId));
    
    if (user.getKeycloakId() == null) {
        throw new RuntimeException("User not linked to Keycloak");
    }
    
    return keycloakUserService.getUserRoles(user.getKeycloakId());
}
```

---

### 4. **Controlador REST** (`UserController.java`)

#### Endpoint de Registro (Público)

```java
/**
 * POST /users - Create new user
 * 
 * Public endpoint for user registration
 * No authentication required
 */
@PostMapping
public ResponseEntity<UserResponseDTO> createUser(@Valid @RequestBody UserRequestDTO request) {
    log.info("REST request to create user: {}", request.getUsername());
    UserResponseDTO response = userService.createUser(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
}
```

#### Endpoints de Gestión de Roles (Protegidos)

```java
/**
 * POST /users/{id}/roles - Assign roles to user
 * 
 * Admin only
 * Request body: { "roles": ["USER", "ADMIN"] }
 */
@PostMapping("/{id}/roles")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<Map<String, String>> assignRoles(
        @PathVariable UUID id,
        @RequestBody Map<String, List<String>> request) {
    List<String> roles = request.get("roles");
    userService.assignRolesToUser(id, roles);
    return ResponseEntity.ok(Map.of(
        "message", "Roles assigned successfully",
        "userId", id.toString(),
        "roles", String.join(", ", roles)
    ));
}

/**
 * GET /users/{id}/roles - Get user roles
 * 
 * USER or ADMIN can access
 * Response: { "userId": "uuid", "roles": ["USER", "ADMIN"] }
 */
@GetMapping("/{id}/roles")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public ResponseEntity<Map<String, Object>> getUserRoles(@PathVariable UUID id) {
    List<String> roles = userService.getUserRoles(id);
    return ResponseEntity.ok(Map.of(
        "userId", id.toString(),
        "roles", roles
    ));
}
```

---

### 5. **Configuración de Seguridad** (`SecurityConfig.java`)

```java
/**
 * User registration endpoint - NO JWT validation
 * 
 * Permite POST /users sin autenticación
 */
@Bean
@Order(2)
public SecurityFilterChain userRegistrationSecurityFilterChain(HttpSecurity http) throws Exception {
    http
        .securityMatcher(HttpMethod.POST, "/users")
        .cors(cors -> cors.configurationSource(corsConfigurationSource()))
        .csrf(csrf -> csrf.disable())
        .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    
    return http.build();
}
```

---

## 🔐 Configuración de Keycloak

### Archivo `application.yml`

```yaml
keycloak:
  admin:
    server-url: http://localhost:8080
    realm: espearqsoftware
    client-id: admin-cli
    username: admin
    password: admin
  auth:
    server-url: http://localhost:8080
    realm: espearqsoftware
    client-id: espearqsoftware-client
    client-secret: your-client-secret
    token-url: http://localhost:8080/realms/espearqsoftware/protocol/openid-connect/token
    logout-url: http://localhost:8080/realms/espearqsoftware/protocol/openid-connect/logout

spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8080/realms/espearqsoftware
          jwk-set-uri: http://localhost:8080/realms/espearqsoftware/protocol/openid-connect/certs
```

### Roles Requeridos en Keycloak

1. **USER** - Rol por defecto para usuarios registrados
2. **ADMIN** - Rol administrativo para gestión

**Crear roles en Keycloak:**
1. Ir a Keycloak Admin Console
2. Seleccionar realm `espearqsoftware`
3. Ir a **Realm Roles**
4. Crear roles: `USER` y `ADMIN`

---

## 🧪 Pruebas

### 1. Registrar Nuevo Usuario

```bash
curl -X POST http://localhost:8081/users \
  -H "Content-Type: application/json" \
  -d '{
    "username": "test.user",
    "email": "test@example.com",
    "password": "password123",
    "firstName": "Test",
    "lastName": "User"
  }'
```

**Response esperado:**
```json
{
  "id": "uuid-postgresql",
  "username": "test.user",
  "email": "test@example.com",
  "firstName": "Test",
  "lastName": "User",
  "active": true,
  "keycloakId": "keycloak-uuid",
  "createdAt": "2024-01-15T10:30:00",
  "updatedAt": "2024-01-15T10:30:00"
}
```

### 2. Autenticar Usuario

```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "test.user",
    "password": "password123"
  }'
```

**Response esperado:**
```json
{
  "accessToken": "eyJhbGciOiJSUzI1NiIs...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIs...",
  "expiresIn": 300,
  "refreshExpiresIn": 1800,
  "tokenType": "Bearer"
}
```

### 3. Asignar Roles (ADMIN solamente)

```bash
curl -X POST http://localhost:8081/users/{userId}/roles \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer {admin-token}" \
  -d '{
    "roles": ["ADMIN"]
  }'
```

### 4. Consultar Roles de Usuario

```bash
curl -X GET http://localhost:8081/users/{userId}/roles \
  -H "Authorization: Bearer {user-token}"
```

**Response esperado:**
```json
{
  "userId": "uuid",
  "roles": ["USER", "ADMIN"]
}
```

---

## 🔍 Verificación

### Verificar en PostgreSQL

```sql
-- Ver usuarios creados
SELECT id, username, email, keycloak_id, active, created_at 
FROM users 
ORDER BY created_at DESC;

-- Buscar usuario por keycloak_id
SELECT * FROM users WHERE keycloak_id = 'keycloak-uuid';
```

### Verificar en Keycloak Admin Console

1. Ir a **Users** en el realm `espearqsoftware`
2. Buscar el usuario creado
3. Verificar:
   - ✅ Usuario existe
   - ✅ Email es correcto
   - ✅ Usuario está habilitado
   - ✅ Rol **USER** está asignado

---

## ⚠️ Manejo de Errores

### Errores Comunes

| Error | Causa | Solución |
|-------|-------|----------|
| Username already exists | Usuario duplicado en PostgreSQL | Usar otro username |
| Email already exists | Email duplicado en PostgreSQL | Usar otro email |
| Failed to create user in Keycloak | Keycloak no disponible | Verificar docker-compose |
| Role 'USER' not found | Rol no existe en Keycloak | Crear rol en Keycloak Admin |
| User not linked to Keycloak | keycloakId es null | Error en sincronización |

### Logs Importantes

```bash
# Logs de creación exitosa
INFO - Creating user: test.user
INFO - User created in Keycloak with ID: keycloak-uuid
INFO - Default role 'USER' assigned to user: keycloak-uuid
INFO - User saved to PostgreSQL with ID: postgresql-uuid

# Logs de error
ERROR - Error creating user: Username already exists
WARN - Failed to assign default role: Role not found. User created but role not assigned.
```

---

## 📊 Flujo de Datos

```
┌─────────────────────────────────────────────────────────────┐
│                    Data Synchronization                      │
└─────────────────────────────────────────────────────────────┘

PostgreSQL (users table)          Keycloak (espearqsoftware realm)
┌──────────────────────┐          ┌─────────────────────────────┐
│ id (UUID)            │          │ id (UUID) ◄─────┐           │
│ username             │──────────┼─► username      │           │
│ email                │──────────┼─► email         │           │
│ keycloakId (String) ─┼──────────┼─► ID            │           │
│ firstName            │──────────┼─► firstName     │           │
│ lastName             │──────────┼─► lastName      │           │
│ active               │──────────┼─► enabled       │           │
│ password (hashed)    │          │ (managed by KC) │           │
│ createdAt            │          │                 │           │
│ updatedAt            │          │ roles:          │           │
└──────────────────────┘          │  - USER         │           │
                                  │  - ADMIN (opt)  │           │
                                  └─────────────────────────────┘

                    ⬇ Referencia bidireccional
                    keycloakId es la clave de sincronización
```

---

## 🚀 Endpoints Disponibles

| Método | Endpoint | Autenticación | Rol | Descripción |
|--------|----------|---------------|-----|-------------|
| POST | `/users` | ❌ No | - | Registrar usuario |
| GET | `/users` | ✅ Sí | ADMIN | Listar todos los usuarios |
| GET | `/users/{id}` | ✅ Sí | USER/ADMIN | Obtener usuario por ID |
| GET | `/users/username/{username}` | ✅ Sí | USER/ADMIN | Obtener usuario por username |
| PUT | `/users/{id}` | ✅ Sí | USER/ADMIN | Actualizar usuario |
| DELETE | `/users/{id}` | ✅ Sí | ADMIN | Eliminar usuario |
| POST | `/users/{id}/roles` | ✅ Sí | ADMIN | Asignar roles |
| GET | `/users/{id}/roles` | ✅ Sí | USER/ADMIN | Obtener roles |

---

## 📝 Mejoras Futuras

1. ✅ **Validación de contraseña**
   - Política de contraseñas (longitud mínima, complejidad)
   - Validación en backend antes de enviar a Keycloak

2. ✅ **Confirmación por email**
   - Enviar email de verificación
   - Usuario requiere activación

3. ✅ **Rollback automático**
   - Si falla PostgreSQL, eliminar de Keycloak
   - Transacción distribuida

4. ✅ **Sincronización bidireccional**
   - Webhook de Keycloak para actualizar PostgreSQL
   - Escuchar eventos de Keycloak

5. ✅ **Cache de roles**
   - Cachear roles de usuario para mejor performance
   - Invalidar cache al cambiar roles

---

## 📞 Soporte

Para más información, consultar:
- [KEYCLOAK_INTEGRATION.md](KEYCLOAK_INTEGRATION.md) - Integración completa
- [KEYCLOAK_IMPLEMENTATION_SUMMARY.md](KEYCLOAK_IMPLEMENTATION_SUMMARY.md) - Resumen técnico
- [KEYCLOAK_QUICKSTART.md](KEYCLOAK_QUICKSTART.md) - Guía rápida
