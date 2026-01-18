-- V2__remove_password_column.sql
-- Migración de seguridad: Eliminación del campo password
-- Fecha: 2026-01-17
-- Razón: Las contraseñas son gestionadas exclusivamente por Keycloak
--        No deben almacenarse en PostgreSQL por seguridad

-- Nota: Esta columna ya fue eliminada antes de implementar Flyway
-- Esta migración documenta el cambio para el historial del proyecto

-- Actualizar comentario de la tabla
COMMENT ON TABLE users IS 'Usuarios de la aplicación - Contraseñas gestionadas exclusivamente por Keycloak (nunca en PostgreSQL)';

