/**
 * Keycloak Types
 * Tipos extendidos para Keycloak
 */

import type { KeycloakProfile, KeycloakTokenParsed } from 'keycloak-js'

/**
 * Token decodificado de Keycloak con claims personalizados
 */
export interface KeycloakToken extends KeycloakTokenParsed {
  // Claims estándar
  sub: string
  email?: string
  email_verified?: boolean
  name?: string
  preferred_username?: string
  given_name?: string
  family_name?: string

  // Claims de autorización
  realm_access?: {
    roles: string[]
  }
  resource_access?: {
    [key: string]: {
      roles: string[]
    }
  }

  // Claims personalizados (ajustar según tu configuración)
  organization?: string
  department?: string
  [key: string]: any
}

/**
 * Usuario extendido con información de Keycloak
 */
export interface KeycloakUser {
  id: string
  username: string
  email?: string
  emailVerified?: boolean
  firstName?: string
  lastName?: string
  fullName?: string
  roles: string[]
  realmRoles: string[]
  clientRoles: Record<string, string[]>
  attributes?: Record<string, any>
}

/**
 * Estado de autenticación con Keycloak
 */
export interface KeycloakAuthState {
  isAuthenticated: boolean
  user: KeycloakUser | null
  token: string | null
  refreshToken: string | null
  idToken: string | null
  tokenParsed: KeycloakToken | null
  loading: boolean
  error: string | null
}

/**
 * Opciones de login
 */
export interface KeycloakLoginOptions {
  redirectUri?: string
  prompt?: 'none' | 'login' | 'consent'
  maxAge?: number
  loginHint?: string
  scope?: string
  idpHint?: string
  action?: 'register'
  locale?: string
  [key: string]: any
}

/**
 * Opciones de logout
 */
export interface KeycloakLogoutOptions {
  redirectUri?: string
}

/**
 * Información de sesión
 */
export interface SessionInfo {
  active: boolean
  expiresAt: number
  refreshExpiresAt: number
  timeToExpire: number
  timeToRefreshExpire: number
}
