/**
 * Environment Variables Configuration
 */

export const env = {
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api',

  wsUrl: import.meta.env.VITE_WS_URL || 'ws://localhost:8081/ws',

  appTitle: import.meta.env.VITE_APP_TITLE || 'Sistema de Gestión de Archivos',
  maxFileSize: Number.parseInt(import.meta.env.VITE_MAX_FILE_SIZE || '104857600') || 104_857_600, // 100MB

  // Keycloak
  keycloakUrl: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:18080',
  keycloakRealm: import.meta.env.VITE_KEYCLOAK_REALM || 'espearqsoftware-realm',
  keycloakClientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'espearqsoftware-client',
}
