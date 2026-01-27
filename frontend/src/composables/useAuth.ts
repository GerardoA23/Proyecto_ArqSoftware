/**
 * useAuth Composable con Keycloak
 */

import type { KeycloakLoginOptions } from '@/types/keycloak.types'
import { storeToRefs } from 'pinia'
import { useAuthStore } from '@/stores/auth.store'

export function useAuth () {
  const authStore = useAuthStore()

  // Refs del store
  const {
    isAuthenticated,
    user,
    token,
    loading,
    error,
    initialized,
    userFullName,
    userEmail,
    userRoles,
    sessionInfo,
  } = storeToRefs(authStore)

  // Métodos del store
  const {
    initialize,
    login,
    loginWithCredentials,
    logout,
    logoutDirect,
    register,
    updateToken,
    loadUserProfile,
    checkRole,
    getAccountUrl,
    hasRole,
    hasAnyRole,
    hasAllRoles,
  } = authStore

  /**
   * Verificar si el usuario tiene un rol específico
   */
  function hasPermission (role: string, resource?: string): boolean {
    return checkRole(role, resource)
  }

  /**
   * Verificar si el usuario tiene todos los roles especificados
   */
  function hasPermissions (roles: string[]): boolean {
    return hasAllRoles(roles)
  }

  /**
   * Verificar si el usuario tiene al menos uno de los roles
   */
  function hasAnyPermission (roles: string[]): boolean {
    return hasAnyRole(roles)
  }

  /**
   * Requiere autenticación (redirige si no está autenticado)
   */
  async function requireAuth (options: KeycloakLoginOptions = {}) {
    if (!initialized.value) {
      await initialize()
    }

    if (!isAuthenticated.value) {
      await login(options)
    }
  }

  /**
   * Ir a la página de perfil de Keycloak
   */
  function goToProfile () {
    window.open(getAccountUrl(), '_blank')
  }

  /**
   * Obtener tiempo restante hasta expiración del token (en segundos)
   */
  function getTimeToExpire (): number {
    return sessionInfo.value.timeToExpire
  }

  /**
   * Verificar si el token está por expirar (menos de 60 segundos)
   */
  function isTokenExpiringSoon (threshold = 60): boolean {
    return getTimeToExpire() < threshold
  }

  /**
   * Login con redirección personalizada
   */
  async function loginWithRedirect (redirectPath?: string) {
    await login({
      redirectUri: redirectPath ? window.location.origin + redirectPath : window.location.origin,
    })
  }

  /**
   * Logout con redirección personalizada
   */
  async function logoutWithRedirect (redirectPath?: string) {
    await logout({
      redirectUri: redirectPath ? window.location.origin + redirectPath : window.location.origin,
    })
  }

  return {
    // Estado
    isAuthenticated,
    user,
    token,
    loading,
    error,
    initialized,

    // Información del usuario
    userFullName,
    userEmail,
    userRoles,
    sessionInfo,

    // Métodos de autenticación
    initialize,
    login,
    loginWithCredentials,
    logout,
    logoutDirect,
    register,
    updateToken,
    loadUserProfile,
    requireAuth,

    // Métodos de autorización
    hasRole,
    hasAnyRole,
    hasAllRoles,
    checkRole,
    hasPermission,
    hasPermissions,
    hasAnyPermission,

    // Utilidades
    goToProfile,
    getAccountUrl,
    getTimeToExpire,
    isTokenExpiringSoon,
    loginWithRedirect,
    logoutWithRedirect,
  }
}
