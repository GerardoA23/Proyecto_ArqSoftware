/**
 * Keycloak Configuration
 */

import type { KeycloakConfig, KeycloakInitOptions } from 'keycloak-js'
import Keycloak from 'keycloak-js'
import { env } from './env'

/**
 * Configuración del cliente Keycloak
 */
export const keycloakConfig: KeycloakConfig = {
  url: env.keycloakUrl || 'http://localhost:8080',
  realm: env.keycloakRealm || 'myrealm',
  clientId: env.keycloakClientId || 'frontend-app',
}

/**
 * Opciones de inicialización
 */
export const keycloakInitOptions: KeycloakInitOptions = {
  onLoad: 'check-sso',
  silentCheckSsoRedirectUri: window.location.origin + '/silent-check-sso.html',
  pkceMethod: 'S256',
  flow: 'standard',
  checkLoginIframe: true,
  checkLoginIframeInterval: 5,
}

/**
 * Instancia singleton de Keycloak
 */
export const keycloak = new Keycloak(keycloakConfig)

/**
 * Configuración de tokens
 */
export const TOKEN_CONFIG = {
  // Tiempo mínimo de validez antes de refrescar (segundos)
  minValidity: 30,

  // Intervalo de verificación de tokens (milisegundos)
  checkInterval: 10_000, // 10 segundos

  // Nombres de storage
  storage: {
    token: 'kc_token',
    refreshToken: 'kc_refreshToken',
    idToken: 'kc_idToken',
  },
}

/**
 * URLs de Keycloak
 */
export const KEYCLOAK_URLS = {
  account: `${keycloakConfig.url}/realms/${keycloakConfig.realm}/account`,
  profile: `${keycloakConfig.url}/realms/${keycloakConfig.realm}/account/#/personal-info`,
  password: `${keycloakConfig.url}/realms/${keycloakConfig.realm}/account/#/security/signingin`,
}
