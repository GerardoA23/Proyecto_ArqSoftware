# 🚀 SETUP AUTOMÁTICO DE KEYCLOAK

## ✅ Configuración Automática al Iniciar Docker

El proyecto está configurado para que **Keycloak se configure automáticamente** cuando inicias Docker Compose. **NO necesitas ejecutar scripts manuales**.

---

## 📦 ¿Qué se Importa Automáticamente?

Al ejecutar `docker compose up -d`, Keycloak importa automáticamente:

### 1. **Realm:** `espearqsoftware-realm`
- Configurado y listo para usar
- Políticas de seguridad aplicadas
- Timeouts y sesiones configurados

### 2. **Client:** `espearqsoftware-client`
- Client ID: `espearqsoftware-client`
- Client Secret: `espearqsoftware-secret-2026`
- URLs de redirección configuradas
- OAuth2/OIDC activado

### 3. **Roles del Sistema:**
- `USER` - Usuario estándar
- `ADMIN` - Administrador completo
- `MANAGER` - Gestor con privilegios elevados

---

## 🔄 Cómo Funciona

### Archivo de Configuración
```
infrastructure/
└── resources/
    └── keycloak-realm-export.json  ← Configuración del realm
```

### Docker Compose Mount
```yaml
identity-keycloak:
  command: start-dev --import-realm  # ✅ Flag de importación
  volumes:
    - ./resources:/opt/keycloak/data/import  # ✅ Monta configuración
```

### Proceso de Inicio
1. Docker inicia Keycloak
2. Keycloak detecta archivo en `/opt/keycloak/data/import/`
3. Importa automáticamente `keycloak-realm-export.json`
4. Realm `espearqsoftware-realm` queda disponible

---

## 🎯 Para Nuevos Desarrolladores

### Setup Completo en 3 Pasos

```powershell
# 1. Clonar el repositorio
git clone <repo-url>
cd Proyecto.EspeArqSoftware

# 2. Iniciar infraestructura (Keycloak se autoconfigura)
docker compose -f infrastructure/docker-compose.yml up -d

# 3. Verificar que Keycloak esté listo (esperar 30-60 segundos)
docker logs keycloak.identity --follow
```

**¡Eso es todo!** El realm ya está configurado y listo.

---

## 🔍 Verificar Configuración

### 1. Acceder a Keycloak Admin
```
URL: http://localhost:18080
Usuario: admin
Password: admin
```

### 2. Verificar Realm
- Seleccionar `espearqsoftware-realm` en el dropdown superior izquierdo
- Debe aparecer sin necesidad de crearlo

### 3. Verificar Client
- **Clients** → `espearqsoftware-client`
- **Settings** → Client Secret debe ser: `espearqsoftware-secret-2026`

### 4. Verificar Roles
- **Realm roles** → Deben aparecer: `USER`, `ADMIN`, `MANAGER`

---

## 🧪 Probar Autenticación

### Obtener Token (Sin crear usuario manualmente)

Primero crea un usuario mediante la API (esto lo guarda en Keycloak y PostgreSQL):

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

Luego obtén un token:

```http
POST http://localhost:18080/realms/espearqsoftware-realm/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

grant_type=password&client_id=espearqsoftware-client&client_secret=espearqsoftware-secret-2026&username=testuser&password=Password123!
```

Deberías recibir:
```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCI...",
  "expires_in": 3600,
  "token_type": "Bearer"
}
```

---

## 🔄 Reiniciar Configuración

Si necesitas reiniciar la configuración de Keycloak:

```powershell
# Detener y eliminar volumen
docker compose -f infrastructure/docker-compose.yml down
docker volume rm proyecto-espearqsoftware_keycloak-data

# Iniciar nuevamente (reimporta configuración)
docker compose -f infrastructure/docker-compose.yml up -d
```

---

## 🛠️ Modificar Configuración del Realm

### Opción 1: Editar JSON (Recomendado)

1. Editar `infrastructure/resources/keycloak-realm-export.json`
2. Modificar configuraciones deseadas
3. Reiniciar Keycloak (ver sección anterior)

### Opción 2: Exportar desde Keycloak UI

Si haces cambios en la UI de Keycloak y quieres guardarlos:

```powershell
# Entrar al contenedor
docker exec -it keycloak.identity /bin/bash

# Exportar realm actual
/opt/keycloak/bin/kc.sh export --dir /opt/keycloak/data/export --realm espearqsoftware-realm

# Copiar a tu máquina
docker cp keycloak.identity:/opt/keycloak/data/export/espearqsoftware-realm-realm.json ./infrastructure/resources/keycloak-realm-export.json
```

---

## 📋 Configuración Incluida

### Seguridad
- ✅ Brute force protection activada
- ✅ SSL requerido en producción
- ✅ Reset password habilitado
- ✅ Email verification (configurar SMTP si se necesita)

### Sesiones
- Access Token: 3600s (1 hora)
- SSO Session Idle: 1800s (30 minutos)
- SSO Session Max: 36000s (10 horas)

### Políticas de Contraseña
- Configurables en Realm Settings → Authentication → Password Policy

### Locales
- ✅ Español (predeterminado)
- ✅ Inglés

---

## 🔐 Client Secret en Producción

### Para Desarrollo
El secret está hardcodeado: `espearqsoftware-secret-2026`

### Para Producción
1. Generar nuevo secret en Keycloak UI
2. Actualizar `application.yml` en cada microservicio
3. Usar variables de entorno:
```yaml
keycloak:
  admin:
    client-secret: ${KEYCLOAK_CLIENT_SECRET}
```

---

## 🆘 Troubleshooting

### Keycloak no importa el realm
```powershell
# Ver logs
docker logs keycloak.identity

# Buscar: "Importing realm from file"
# Si no aparece, verificar que el archivo JSON esté en:
ls infrastructure/resources/keycloak-realm-export.json
```

### El realm aparece vacío
- Verificar que el archivo JSON sea válido
- Puede usar: https://jsonlint.com/
- Reiniciar con volumen limpio (ver sección "Reiniciar Configuración")

### Client secret no coincide
- Verificar en Keycloak UI: Clients → espearqsoftware-client → Credentials
- Debe ser: `espearqsoftware-secret-2026`
- Si es diferente, actualizar `application.yml` o regenerar realm

### Error "Realm not found"
- Esperar 30-60 segundos después de iniciar Docker
- Keycloak tarda en importar la configuración
- Verificar logs: `docker logs keycloak.identity --follow`

---

## ✅ Ventajas del Setup Automático

### ❌ Antes (Manual)
1. Iniciar Keycloak
2. Ejecutar `setup-keycloak.ps1`
3. Esperar a que cree realm
4. Verificar configuración
5. Documentar para otros desarrolladores

### ✅ Ahora (Automático)
1. `docker compose up -d`
2. ¡Listo! Todo configurado

### Beneficios
- ✅ **Plug & Play**: Cualquier persona solo ejecuta Docker
- ✅ **Consistente**: Todos tienen la misma configuración
- ✅ **Versionado**: La configuración está en Git
- ✅ **CI/CD Friendly**: Se puede usar en pipelines
- ✅ **Documentado como código**: JSON autodocumentado

---

## 📚 Referencias

- [Keycloak Server Installation](https://www.keycloak.org/server/importExport)
- [Keycloak Docker Image](https://www.keycloak.org/server/containers)
- [Realm Export/Import](https://www.keycloak.org/docs/latest/server_admin/#_export_import)

---

**Última actualización:** 17/01/2026  
**Estado:** ✅ AUTOMÁTICO - NO REQUIERE CONFIGURACIÓN MANUAL
