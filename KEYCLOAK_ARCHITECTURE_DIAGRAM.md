# 🏗️ Arquitectura de Autenticación - Keycloak Integration

## 📐 Vista General de la Arquitectura

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              CLIENTE (Frontend/Postman)                      │
│                                                                              │
│  ┌──────────────┐   ┌──────────────┐   ┌──────────────┐                   │
│  │   Login      │   │  Protected   │   │   Refresh    │                   │
│  │   Request    │   │   Request    │   │   Token      │                   │
│  └──────┬───────┘   └──────┬───────┘   └──────┬───────┘                   │
└─────────┼──────────────────┼──────────────────┼──────────────────────────┘
          │                  │                  │
          │ 1. POST          │ 2. GET           │ 3. POST
          │ /auth/login      │ /api/users       │ /auth/refresh
          │ {user, pass}     │ Bearer token     │ {refresh}
          ▼                  ▼                  ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                          CORE API (Spring Boot)                              │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │                     Presentation Layer                              │    │
│  │  ┌──────────────────┐  ┌──────────────────┐  ┌─────────────────┐  │    │
│  │  │ AuthController   │  │ UserController   │  │ Other Controllers│  │    │
│  │  │ - login()        │  │ - create()       │  │                 │  │    │
│  │  │ - refresh()      │  │ - list()         │  │                 │  │    │
│  │  │ - logout()       │  │ - update()       │  │                 │  │    │
│  │  │ - me()           │  │                  │  │                 │  │    │
│  │  └─────────┬────────┘  └─────────┬────────┘  └────────┬────────┘  │    │
│  └────────────┼─────────────────────┼─────────────────────┼───────────┘    │
│               │                     │                     │                 │
│  ┌────────────┼─────────────────────┼─────────────────────┼───────────┐    │
│  │            │      Application Layer                    │           │    │
│  │            ▼                     ▼                     ▼           │    │
│  │  ┌──────────────────┐  ┌──────────────────┐  ┌─────────────────┐  │    │
│  │  │   Auth Service   │  │  User Service    │  │ Other Services  │  │    │
│  │  │                  │  │                  │  │                 │  │    │
│  │  └─────────┬────────┘  └─────────┬────────┘  └────────┬────────┘  │    │
│  └────────────┼─────────────────────┼─────────────────────┼───────────┘    │
│               │                     │                     │                 │
│  ┌────────────┼─────────────────────┼─────────────────────┼───────────┐    │
│  │            │    Infrastructure Layer                   │           │    │
│  │            ▼                     ▼                     ▼           │    │
│  │  ┌──────────────────┐  ┌──────────────────┐  ┌─────────────────┐  │    │
│  │  │  KeycloakAuth    │  │ KeycloakUser     │  │ UserContext     │  │    │
│  │  │  Service         │  │ Service          │  │ Service         │  │    │
│  │  │ - login()        │  │ - create()       │  │ - getUserId()   │  │    │
│  │  │ - refresh()      │  │ - update()       │  │ - getUsername() │  │    │
│  │  │ - logout()       │  │ - delete()       │  │ - getRoles()    │  │    │
│  │  │                  │  │ - assignRoles()  │  │ - hasRole()     │  │    │
│  │  └─────────┬────────┘  └─────────┬────────┘  └────────┬────────┘  │    │
│  └────────────┼─────────────────────┼─────────────────────┼───────────┘    │
│               │                     │                     │                 │
│  ┌────────────┼─────────────────────┼─────────────────────┼───────────┐    │
│  │            │         Security Configuration            │           │    │
│  │            ▼                     ▼                     ▼           │    │
│  │  ┌──────────────────────────────────────────────────────────────┐  │    │
│  │  │                    SecurityConfig                             │  │    │
│  │  │  - publicSecurityFilterChain (no auth)                       │  │    │
│  │  │  - protectedSecurityFilterChain (JWT validation)             │  │    │
│  │  │  - OAuth2 Resource Server                                    │  │    │
│  │  └──────────────────────────────────────────────────────────────┘  │    │
│  └────────────────────────────────────────────────────────────────────┘    │
└─────────────┬──────────────────────┬────────────────────────────────────────┘
              │                      │
              │ HTTP Requests        │ Database Queries
              ▼                      ▼
┌─────────────────────────┐   ┌────────────────────────┐
│   KEYCLOAK (IAM)        │   │   POSTGRESQL (DB)      │
│                         │   │                        │
│  ┌──────────────────┐   │   │  ┌──────────────────┐  │
│  │  OAuth2/OIDC     │   │   │  │   Users Table    │  │
│  │  Token Endpoint  │   │   │  │ - id             │  │
│  │                  │   │   │  │ - keycloak_id    │  │
│  └──────────────────┘   │   │  │ - username       │  │
│                         │   │  │ - email          │  │
│  ┌──────────────────┐   │   │  │ - ...            │  │
│  │  Admin REST API  │   │   │  └──────────────────┘  │
│  │  User Management │   │   │                        │
│  │  Role Management │   │   │  ┌──────────────────┐  │
│  │                  │   │   │  │  Other Tables    │  │
│  └──────────────────┘   │   │  │                  │  │
│                         │   │  └──────────────────┘  │
│  ┌──────────────────┐   │   │                        │
│  │  User Database   │   │   └────────────────────────┘
│  │  (Internal)      │   │
│  └──────────────────┘   │
│                         │
└─────────────────────────┘
```

---

## 🔄 Flujo de Autenticación Detallado

### 1. Login Flow

```
Cliente                Core API           Keycloak           PostgreSQL
  │                      │                    │                  │
  │ POST /auth/login     │                    │                  │
  ├─────────────────────>│                    │                  │
  │ {username, password} │                    │                  │
  │                      │                    │                  │
  │                      │ Token Request      │                  │
  │                      │ (OAuth2 Password   │                  │
  │                      │  Grant)            │                  │
  │                      ├───────────────────>│                  │
  │                      │                    │                  │
  │                      │                    │ Validate User    │
  │                      │                    │ Check Password   │
  │                      │                    │                  │
  │                      │ JWT Tokens         │                  │
  │                      │ (access+refresh)   │                  │
  │                      │<───────────────────┤                  │
  │                      │                    │                  │
  │ LoginResponse        │                    │                  │
  │ {access, refresh}    │                    │                  │
  │<─────────────────────┤                    │                  │
  │                      │                    │                  │
```

### 2. Protected Request Flow

```
Cliente                Core API           Keycloak           PostgreSQL
  │                      │                    │                  │
  │ GET /api/users       │                    │                  │
  │ Authorization:       │                    │                  │
  │ Bearer <access>      │                    │                  │
  ├─────────────────────>│                    │                  │
  │                      │                    │                  │
  │                      │ Validate JWT       │                  │
  │                      │ (using JWK)        │                  │
  │                      ├───────────────────>│                  │
  │                      │                    │                  │
  │                      │ JWT Valid          │                  │
  │                      │ (Claims)           │                  │
  │                      │<───────────────────┤                  │
  │                      │                    │                  │
  │                      │ Extract User Info  │                  │
  │                      │ from JWT           │                  │
  │                      │ (UserContext)      │                  │
  │                      │                    │                  │
  │                      │ Query Database     │                  │
  │                      ├────────────────────────────────────────>│
  │                      │                    │                  │
  │                      │ User Data          │                  │
  │                      │<────────────────────────────────────────┤
  │                      │                    │                  │
  │ Response Data        │                    │                  │
  │<─────────────────────┤                    │                  │
  │                      │                    │                  │
```

### 3. User Creation Flow (con Sincronización Dual)

```
Cliente                Core API           Keycloak           PostgreSQL
  │                      │                    │                  │
  │ POST /api/users      │                    │                  │
  ├─────────────────────>│                    │                  │
  │ {user data}          │                    │                  │
  │                      │                    │                  │
  │                      │ Create User        │                  │
  │                      │ (Admin Client)     │                  │
  │                      ├───────────────────>│                  │
  │                      │                    │                  │
  │                      │ Keycloak User ID   │                  │
  │                      │<───────────────────┤                  │
  │                      │                    │                  │
  │                      │ Assign Roles       │                  │
  │                      │ (Admin Client)     │                  │
  │                      ├───────────────────>│                  │
  │                      │                    │                  │
  │                      │ Success            │                  │
  │                      │<───────────────────┤                  │
  │                      │                    │                  │
  │                      │ Save User          │                  │
  │                      │ (with keycloak_id) │                  │
  │                      ├────────────────────────────────────────>│
  │                      │                    │                  │
  │                      │ User Saved         │                  │
  │                      │<────────────────────────────────────────┤
  │                      │                    │                  │
  │ UserResponse         │                    │                  │
  │<─────────────────────┤                    │                  │
  │                      │                    │                  │
```

---

## 🧩 Componentes Principales

### Core API Components

```
┌─────────────────────────────────────────────────────────────────┐
│                         CORE API                                │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  Controllers (Presentation)                                     │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ AuthenticationController                                  │ │
│  │ - POST /auth/login → login()                             │ │
│  │ - POST /auth/refresh → refresh()                         │ │
│  │ - POST /auth/logout → logout()                           │ │
│  │ - GET  /auth/me → getCurrentUser()                       │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  Services (Application)                                         │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ KeycloakAuthenticationService                             │ │
│  │ - LoginResponse login(LoginRequest)                      │ │
│  │ - LoginResponse refreshToken(RefreshTokenRequest)        │ │
│  │ - void logout(String refreshToken)                       │ │
│  │ - boolean validateToken(String token)                    │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ KeycloakUserService                                       │ │
│  │ - String createKeycloakUser(...)                         │ │
│  │ - void updateKeycloakUser(...)                           │ │
│  │ - void deleteKeycloakUser(...)                           │ │
│  │ - void assignRolesToUser(...)                            │ │
│  │ - void removeRolesFromUser(...)                          │ │
│  │ - List<String> getUserRoles(...)                         │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ UserContextService                                        │ │
│  │ - String getUserId()                                     │ │
│  │ - String getUsername()                                   │ │
│  │ - String getEmail()                                      │ │
│  │ - List<String> getRoles()                                │ │
│  │ - boolean hasRole(String role)                           │ │
│  │ - Jwt getJwtToken()                                      │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  Configuration (Infrastructure)                                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ KeycloakAdminConfig                                       │ │
│  │ - @Bean Keycloak keycloakAdminClient()                   │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ SecurityConfig                                            │ │
│  │ - publicSecurityFilterChain (no auth endpoints)          │ │
│  │ - protectedSecurityFilterChain (JWT validation)          │ │
│  │ - OAuth2 Resource Server configuration                   │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## 🔐 Security Configuration

### Security Filter Chains

```
┌─────────────────────────────────────────────────────────────────┐
│                     SECURITY FILTER CHAINS                      │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  @Order(1) - Public Endpoints (No Authentication)               │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ Paths:                                                    │ │
│  │ - /actuator/**                                            │ │
│  │ - /api/health/**                                          │ │
│  │ - /api/auth/**                                            │ │
│  │ - /swagger-ui/**                                          │ │
│  │ - /v3/api-docs/**                                         │ │
│  │                                                           │ │
│  │ Configuration:                                            │ │
│  │ - CSRF: Disabled                                          │ │
│  │ - Session: STATELESS                                      │ │
│  │ - Auth: permitAll()                                       │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  @Order(2) - User Registration (No Authentication)              │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ Paths:                                                    │ │
│  │ - POST /users                                             │ │
│  │                                                           │ │
│  │ Configuration:                                            │ │
│  │ - CSRF: Disabled                                          │ │
│  │ - Session: STATELESS                                      │ │
│  │ - Auth: permitAll()                                       │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
│  @Order(3) - Protected Endpoints (JWT Required)                 │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ Paths:                                                    │ │
│  │ - All other endpoints                                     │ │
│  │                                                           │ │
│  │ Configuration:                                            │ │
│  │ - CSRF: Disabled                                          │ │
│  │ - Session: STATELESS                                      │ │
│  │ - Auth: authenticated()                                   │ │
│  │ - OAuth2 Resource Server:                                 │ │
│  │   * JWT Validation (via JWK)                             │ │
│  │   * Extract roles from realm_access.roles                │ │
│  │   * Add ROLE_ prefix                                      │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

### JWT Token Structure

```
JWT Header:
{
  "alg": "RS256",
  "typ": "JWT",
  "kid": "..."
}

JWT Payload:
{
  "exp": 1706140800,
  "iat": 1706140500,
  "jti": "...",
  "iss": "http://localhost:18080/realms/espearqsoftware-realm",
  "aud": "account",
  "sub": "abc123-def456-ghi789",
  "typ": "Bearer",
  "azp": "espearqsoftware-client",
  "session_state": "...",
  "realm_access": {
    "roles": [
      "USER",
      "offline_access",
      "uma_authorization"
    ]
  },
  "scope": "profile email",
  "email_verified": true,
  "name": "Test User",
  "preferred_username": "testuser",
  "given_name": "Test",
  "family_name": "User",
  "email": "testuser@example.com"
}
```

---

## 📊 Database Schema

### PostgreSQL - Users Table

```sql
CREATE TABLE users (
    id UUID PRIMARY KEY,
    keycloak_id VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    enabled BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_keycloak_user 
        FOREIGN KEY (keycloak_id) 
        REFERENCES keycloak.users(id) 
        ON DELETE CASCADE
);

CREATE INDEX idx_users_keycloak_id ON users(keycloak_id);
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
```

### Sincronización Dual

```
┌─────────────────────────────────────────────────────────────────┐
│                    DUAL SYNCHRONIZATION                         │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  Keycloak Database (Internal)                                   │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ User Table                                                │ │
│  │ - id (UUID) ← keycloak_id                                │ │
│  │ - username                                                │ │
│  │ - email                                                   │ │
│  │ - first_name                                              │ │
│  │ - last_name                                               │ │
│  │ - enabled                                                 │ │
│  │ - credentials (hashed password)                           │ │
│  │                                                           │ │
│  │ Role Table                                                │ │
│  │ - id                                                      │ │
│  │ - name                                                    │ │
│  │ - description                                             │ │
│  │                                                           │ │
│  │ User_Role_Mapping Table                                   │ │
│  │ - user_id                                                 │ │
│  │ - role_id                                                 │ │
│  └───────────────────────────────────────────────────────────┘ │
│                            ↕                                    │
│                       (Sync via API)                            │
│                            ↕                                    │
│  PostgreSQL (Application Database)                              │
│  ┌───────────────────────────────────────────────────────────┐ │
│  │ Users Table                                               │ │
│  │ - id (UUID)                                               │ │
│  │ - keycloak_id → References Keycloak user                 │ │
│  │ - username                                                │ │
│  │ - email                                                   │ │
│  │ - first_name                                              │ │
│  │ - last_name                                               │ │
│  │ - enabled                                                 │ │
│  │ - additional_app_data (...)                              │ │
│  │ - created_at                                              │ │
│  │ - updated_at                                              │ │
│  └───────────────────────────────────────────────────────────┘ │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## 🌐 API Endpoints Map

```
┌─────────────────────────────────────────────────────────────────┐
│                         API ENDPOINTS                           │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  Authentication (Public)                                        │
│  POST   /api/auth/login    → Login                            │
│  POST   /api/auth/refresh  → Refresh token                    │
│  POST   /api/auth/logout   → Logout                           │
│  GET    /api/auth/me       → Current user info (requires JWT)  │
│                                                                 │
│  User Management (Protected)                                    │
│  GET    /api/users         → List users (ADMIN)               │
│  POST   /api/users         → Create user (Public)             │
│  GET    /api/users/{id}    → Get user (USER/ADMIN)            │
│  PUT    /api/users/{id}    → Update user (USER/ADMIN)         │
│  DELETE /api/users/{id}    → Delete user (ADMIN)              │
│                                                                 │
│  Health & Monitoring (Public)                                   │
│  GET    /actuator/health   → Health check                     │
│  GET    /actuator/info     → App info                         │
│                                                                 │
│  Documentation (Public)                                         │
│  GET    /swagger-ui.html   → Swagger UI                       │
│  GET    /v3/api-docs       → OpenAPI spec                     │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

**Autor:** GitHub Copilot  
**Fecha:** Enero 2026  
**Versión:** 1.0
