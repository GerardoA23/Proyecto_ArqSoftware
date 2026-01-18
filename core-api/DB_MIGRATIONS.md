# Migraciones de Base de Datos con Flyway

Este proyecto usa **Flyway** para gestionar migraciones de base de datos de forma versionada y reproducible.

## 📁 Ubicación de Migraciones

```
src/main/resources/db/migration/
├── V1__create_users_table.sql
├── V2__remove_password_column.sql
└── V{version}__{description}.sql
```

## 📋 Convenciones de Nomenclatura

**Formato:** `V{VERSION}__{DESCRIPTION}.sql`

- `V` = Prefijo obligatorio (mayúscula)
- `{VERSION}` = Número de versión (1, 2, 3, 1.1, 2.1, etc.)
- `__` = Doble guión bajo (obligatorio)
- `{DESCRIPTION}` = Descripción en snake_case

**Ejemplos:**
```
V1__create_users_table.sql
V2__add_email_verification.sql
V3__create_files_table.sql
V4.1__add_user_indexes.sql
```

## 🚀 Cómo Funciona

### En Desarrollo Local

1. **Primera vez**: Flyway crea tabla `flyway_schema_history`
2. **Cada inicio**: Flyway verifica migraciones pendientes
3. **Aplica cambios**: Ejecuta archivos SQL en orden
4. **Registra historial**: Guarda checksums en `flyway_schema_history`

### En Otro Equipo

Cuando alguien clona el proyecto:

```bash
# 1. Clonar repositorio
git clone <repo-url>

# 2. Levantar PostgreSQL
docker-compose -f infrastructure/docker-compose.postgres.yml up -d

# 3. Iniciar aplicación (Flyway se ejecuta automáticamente)
cd core-api
mvn spring-boot:run
```

✅ **Flyway aplica automáticamente todas las migraciones al iniciar**

## 📝 Crear Nueva Migración

### 1. Crear archivo SQL

```bash
# Ejemplo: Agregar tabla de archivos
touch src/main/resources/db/migration/V3__create_files_table.sql
```

### 2. Escribir SQL

```sql
-- V3__create_files_table.sql
CREATE TABLE files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    filename VARCHAR(255) NOT NULL,
    size BIGINT NOT NULL,
    user_id UUID NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_files_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_files_user_id ON files(user_id);
```

### 3. Reiniciar aplicación

```bash
mvn spring-boot:run
```

Flyway detecta y aplica la nueva migración automáticamente.

## 🔍 Verificar Estado de Migraciones

### SQL Directo

```bash
docker exec -it postgres.db psql -U admin -d proyecto_db

SELECT version, description, installed_on, success 
FROM flyway_schema_history 
ORDER BY installed_rank;
```

### Maven Plugin

```bash
# Ver estado
mvn flyway:info

# Validar integridad
mvn flyway:validate

# Ver historial
mvn flyway:history
```

## 🛡️ Buenas Prácticas

### ✅ Hacer

- **Versiones incrementales**: V1, V2, V3, etc.
- **Archivos pequeños**: Una migración = un cambio
- **SQL idempotente**: Usar `IF NOT EXISTS`, `IF EXISTS`
- **Comentarios**: Documentar razón del cambio
- **Probar localmente**: Antes de commit
- **Backup antes de migración crítica**

### ❌ Evitar

- **Modificar migraciones aplicadas**: Flyway usa checksums
- **Borrar migraciones viejas**: Rompe historial
- **SQL complejo**: Dividir en varias migraciones
- **Cambios destructivos sin rollback plan**

## 🔄 Rollback

Flyway **no tiene rollback automático**. Debes crear migración inversa:

```sql
-- V5__add_user_phone.sql
ALTER TABLE users ADD COLUMN phone VARCHAR(20);

-- V6__remove_user_phone.sql (si necesitas revertir)
ALTER TABLE users DROP COLUMN IF EXISTS phone;
```

## 🚨 Solución de Problemas

### Error: "Validate failed: Migration checksum mismatch"

**Causa:** Archivo SQL modificado después de aplicarse

**Solución:**
```bash
# Opción 1: Reparar checksum (solo desarrollo)
mvn flyway:repair

# Opción 2: Limpiar y recrear (CUIDADO: borra datos)
mvn flyway:clean
mvn spring-boot:run
```

### Error: "Found non-empty schema without schema history table"

**Causa:** Base de datos existente sin Flyway

**Solución:** Ya configurado con `baseline-on-migrate: true`

### Migración falla a mitad

**Solución:**
```bash
# 1. Revisar error en logs
# 2. Corregir SQL
# 3. Limpiar estado fallido
mvn flyway:repair
# 4. Reintentar
mvn spring-boot:run
```

## 📚 Referencia

- **Documentación Flyway**: https://flywaydb.org/documentation
- **SQL Naming**: V{version}__{description}.sql
- **Tabla historial**: `flyway_schema_history`

## 🎯 Configuración Actual

```yaml
spring:
  flyway:
    enabled: true
    baseline-on-migrate: true
    locations: classpath:db/migration
    validate-on-migrate: true
  
  jpa:
    hibernate:
      ddl-auto: validate  # ⚠️ Solo validación, NO auto-update
```

**Importante:** 
- `ddl-auto: validate` → Hibernate **solo valida**, no modifica schema
- Flyway es el **único** que modifica la base de datos
- Esto asegura control total y reproducibilidad
