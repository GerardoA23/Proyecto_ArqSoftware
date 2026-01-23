-- V1__create_users_table.sql
-- Crear tabla de usuarios sin campo password (Keycloak maneja credenciales)

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL UNIQUE,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    active BOOLEAN NOT NULL DEFAULT true,
    keycloak_id VARCHAR(100) UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

-- Índices para mejorar performance
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_keycloak_id ON users(keycloak_id);
CREATE INDEX idx_users_active ON users(active);

-- Comentarios
COMMENT ON TABLE users IS 'Usuarios de la aplicación - Contraseñas gestionadas por Keycloak';
COMMENT ON COLUMN users.keycloak_id IS 'Referencia al ID del usuario en Keycloak';
COMMENT ON COLUMN users.active IS 'Indica si el usuario está activo en el sistema';
