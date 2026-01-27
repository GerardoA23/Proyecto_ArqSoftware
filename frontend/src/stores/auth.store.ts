/**
 * Authentication Store con Keycloak
 */

import type { RegisterData } from '@/types/auth.types'
import type {
  KeycloakLoginOptions,
  KeycloakLogoutOptions,
  KeycloakToken,
  KeycloakUser,
  SessionInfo,
} from '@/types/keycloak.types'
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { authService } from '@/api/rest/auth.service'
import { keycloak, keycloakInitOptions, TOKEN_CONFIG } from '@/config/keycloak.config'

export const useAuthStore = defineStore('auth', () => {
  // Estado
  const isAuthenticated = ref(false)
  const user = ref<KeycloakUser | null>(null)
  const token = ref<string | null>(null)
  const refreshToken = ref<string | null>(null)
  const idToken = ref<string | null>(null)
  const tokenParsed = ref<KeycloakToken | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)
  const initialized = ref(false)
  const initializing = ref(false)

  // Timer para check de tokens
  let tokenCheckInterval: number | null = null
  let initPromise: Promise<void> | null = null

  // Getters
  const userFullName = computed(() => {
    if (!user.value) {
      return ''
    }
    return user.value.fullName || `${user.value.firstName || ''} ${user.value.lastName || ''}`.trim()
  })

  const userEmail = computed(() => user.value?.email || '')

  const userRoles = computed(() => user.value?.roles || [])

  const hasRole = computed(() => {
    return (role: string) => {
      return userRoles.value.includes(role)
    }
  })

  const hasAnyRole = computed(() => {
    return (roles: string[]) => {
      return roles.some(role => userRoles.value.includes(role))
    }
  })

  const hasAllRoles = computed(() => {
    return (roles: string[]) => {
      return roles.every(role => userRoles.value.includes(role))
    }
  })

  const sessionInfo = computed((): SessionInfo => {
    const now = Math.floor(Date.now() / 1000)
    const exp = tokenParsed.value?.exp || 0
    const refreshExp = (tokenParsed.value as any)?.refresh_exp || 0

    return {
      active: isAuthenticated.value,
      expiresAt: exp,
      refreshExpiresAt: refreshExp,
      timeToExpire: Math.max(0, exp - now),
      timeToRefreshExpire: Math.max(0, refreshExp - now),
    }
  })

  // Actions

  /**
   * Inicializa Keycloak
   */
  async function initialize () {
    if (initialized.value) {
      return
    }

    // Si ya está inicializando, esperar a que termine
    if (initializing.value && initPromise) {
      return initPromise
    }

    // Marcar como inicializando
    initializing.value = true
    loading.value = true
    error.value = null

    // Crear promesa de inicialización
    initPromise = (async () => {
      try {
        if (typeof window !== 'undefined') {
          const storedToken = localStorage.getItem('auth_token')
          const storedUser = localStorage.getItem('auth_user')

          if (storedToken && storedUser) {
            // Restaurar sesión desde localStorage
            token.value = storedToken
            user.value = JSON.parse(storedUser)

            // Parsear el token para obtener información adicional
            tokenParsed.value = parseJwt(storedToken)

            // Verificar que el token no haya expirado
            if (tokenParsed.value?.exp && tokenParsed.value.exp * 1000 > Date.now()) {
              isAuthenticated.value = true
              initialized.value = true
              return
            } else {
              clearAuthState()
            }
          }
        }

        // Si no hay sesión directa, intentar inicializar Keycloak
        const authenticated = await keycloak.init(keycloakInitOptions)

        if (authenticated) {
          await updateAuthState()
        }

        // Configurar listeners
        setupKeycloakListeners()

        // Iniciar verificación periódica de tokens
        startTokenCheck()

        initialized.value = true
      } catch (error_: any) {
        console.error('Error initializing Keycloak:', error_)
        error.value = error_.message || 'Error al inicializar autenticación'
      } finally {
        loading.value = false
        initializing.value = false
      }
    })()

    return initPromise
  }

  /**
   * Login con Keycloak
   */
  async function login (options: KeycloakLoginOptions = {}) {
    loading.value = true
    error.value = null

    try {
      await keycloak.login({
        redirectUri: window.location.origin,
        ...options,
      })
    } catch (error_: any) {
      console.error('Error during login:', error_)
      error.value = error_.message || 'Error al iniciar sesión'
      throw error_
    } finally {
      loading.value = false
    }
  }

  async function loginWithCredentials (credentials: { email?: string, username?: string, password: string }, redirectPath?: string) {
    loading.value = true
    error.value = null

    try {
      // Llamar al endpoint de login del backend
      const response = await authService.login({
        username: credentials.username,
        email: credentials.email,
        password: credentials.password,
      })

      // El backend devuelve un JWT simple (no tokens de Keycloak)
      if (response.access_token) {
        // Parsear el token
        const tokenData = parseJwt(response.access_token)

        // Actualizar estado (sin usar Keycloak)
        isAuthenticated.value = true
        token.value = response.access_token
        refreshToken.value = response.refresh_token || null
        idToken.value = response.id_token || null
        tokenParsed.value = tokenData

        // Crear usuario desde el token
        const clientRoles: Record<string, string[]> = {}
        if (tokenData.resource_access) {
          for (const [clientId, access] of Object.entries(tokenData.resource_access)) {
            if (access && (access as any).roles) {
              clientRoles[clientId] = (access as any).roles
            }
          }
        }

        user.value = {
          id: tokenData.sub || '',
          username: tokenData.preferred_username || credentials.username || credentials.email || '',
          email: tokenData.email || credentials.email || '',
          firstName: tokenData.given_name || '',
          lastName: tokenData.family_name || '',
          fullName: tokenData.name || '',
          emailVerified: tokenData.email_verified || false,
          roles: tokenData.realm_access?.roles || [],
          realmRoles: tokenData.realm_access?.roles || [],
          clientRoles,
        }

        // Marcar como inicializado
        initialized.value = true

        // Guardar en localStorage para persistencia
        if (typeof window !== 'undefined') {
          localStorage.setItem('auth_token', token.value as string)
          localStorage.setItem('auth_user', JSON.stringify(user.value))
        }
      }

      return { success: true, redirectPath: redirectPath || '/dashboard' }
    } catch (error_: any) {
      console.error('Error during login with credentials:', error_)
      error.value = error_.message || 'Usuario o contraseña incorrectos'
      throw error_
    } finally {
      loading.value = false
    }
  }

  /**
   * Helper para parsear JWT token
   */
  function parseJwt (token: string): any {
    try {
      const base64Url = token.split('.')[1]
      if (!base64Url) {
        return {}
      }
      const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/')
      const jsonPayload = decodeURIComponent(
        atob(base64)
          .split('')
          .map(c => `%${(`00${c.codePointAt(0)?.toString(16)}`).slice(-2)}`)
          .join(''),
      )
      return JSON.parse(jsonPayload)
    } catch (error_) {
      return {}
    }
  }

  /**
   * Logout de Keycloak
   */
  async function logout (options: KeycloakLogoutOptions = {}) {
    loading.value = true
    error.value = null

    try {
      // Detener verificación de tokens
      stopTokenCheck()

      // Limpiar estado
      clearAuthState()

      // Si Keycloak está autenticado, hacer logout completo
      if (keycloak.authenticated) {
        await keycloak.logout({
          redirectUri: window.location.origin + '/login',
          ...options,
        })
      } else {
        // Si no está autenticado, simplemente redirigir
        window.location.href = '/login'
      }
    } catch (error_: any) {
      error.value = error_.message || 'Error al cerrar sesión'
      // Redirigir al login de todas formas
      window.location.href = '/login'
    } finally {
      loading.value = false
    }
  }

  /**
   * Logout simple
   */
  async function logoutDirect () {
    loading.value = true
    error.value = null

    try {
      // Detener verificación de tokens
      stopTokenCheck()

      // Limpiar estado (esto también limpia Keycloak)
      clearAuthState()

      // Redirigir al login del frontend
      window.location.href = '/login'
    } catch (error_: any) {
      error.value = error_.message || 'Error al cerrar sesión'
      window.location.href = '/login'
    } finally {
      loading.value = false
    }
  }

  /**
   * Registrar nuevo usuario usando el endpoint del backend
   */
  async function register (data: RegisterData, redirectPath?: string) {
    loading.value = true
    error.value = null

    try {
      // Registrar usuario en el backend (que crea el usuario en Keycloak)
      await authService.register(data)

      return { success: true, email: data.email }
    } catch (error_: any) {
      error.value = error_.message || 'Error al registrar usuario'
      throw error_
    } finally {
      loading.value = false
    }
  }

  /**
   * Actualizar token si está por expirar
   */
  async function updateToken (minValidity: number = TOKEN_CONFIG.minValidity): Promise<boolean> {
    // Si Keycloak no está autenticado, no hay nada que actualizar
    if (!keycloak.authenticated) {
      return false
    }

    try {
      const refreshed = await keycloak.updateToken(minValidity)

      if (refreshed) {
        await updateAuthState()
      }

      return refreshed
    } catch (error_) {
      // Si falla el refresh, hacer logout
      await logout()
      return false
    }
  }

  /**
   * Cargar perfil del usuario
   */
  async function loadUserProfile () {
    try {
      const profile = await keycloak.loadUserProfile()
      updateUserFromProfile(profile)
    } catch (error_) {
      // Silently fail
    }
  }

  /**
   * Verificar si tiene un rol específico (realm o client)
   */
  function checkRole (role: string, resource?: string): boolean {
    if (resource) {
      // Rol de cliente
      return keycloak.hasResourceRole(role, resource)
    }
    // Rol de realm
    return keycloak.hasRealmRole(role)
  }

  /**
   * Obtener URL de la cuenta de Keycloak
   */
  function getAccountUrl (): string {
    return keycloak.createAccountUrl()
  }

  /**
   * Actualizar estado de autenticación
   */
  async function updateAuthState () {
    if (!keycloak.authenticated) {
      clearAuthState()
      return
    }

    isAuthenticated.value = true
    token.value = keycloak.token || null
    refreshToken.value = keycloak.refreshToken || null
    idToken.value = keycloak.idToken || null
    tokenParsed.value = keycloak.tokenParsed as KeycloakToken || null

    // Cargar perfil si no está cargado
    if (!user.value && tokenParsed.value) {
      await loadUserProfile()
    }

    // Si no se pudo cargar el perfil, crear usuario desde token
    if (!user.value && tokenParsed.value) {
      updateUserFromToken(tokenParsed.value)
    }
  }

  /**
   * Actualizar usuario desde el perfil de Keycloak
   */
  function updateUserFromProfile (profile: any) {
    if (!tokenParsed.value) {
      return
    }

    user.value = {
      id: tokenParsed.value.sub,
      username: profile.username || tokenParsed.value.preferred_username || '',
      email: profile.email || tokenParsed.value.email,
      emailVerified: profile.emailVerified || tokenParsed.value.email_verified,
      firstName: profile.firstName || tokenParsed.value.given_name,
      lastName: profile.lastName || tokenParsed.value.family_name,
      fullName: `${profile.firstName || ''} ${profile.lastName || ''}`.trim(),
      roles: extractAllRoles(),
      realmRoles: tokenParsed.value.realm_access?.roles || [],
      clientRoles: extractClientRoles(),
      attributes: profile.attributes || {},
    }
  }

  /**
   * Actualizar usuario desde el token
   */
  function updateUserFromToken (token: KeycloakToken) {
    user.value = {
      id: token.sub,
      username: token.preferred_username || '',
      email: token.email,
      emailVerified: token.email_verified,
      firstName: token.given_name,
      lastName: token.family_name,
      fullName: token.name || `${token.given_name || ''} ${token.family_name || ''}`.trim(),
      roles: extractAllRoles(),
      realmRoles: token.realm_access?.roles || [],
      clientRoles: extractClientRoles(),
    }
  }

  /**
   * Extraer todos los roles (realm + client)
   */
  function extractAllRoles (): string[] {
    const roles = new Set<string>()

    // Roles de realm
    const realmRoles = tokenParsed.value?.realm_access?.roles || []
    for (const role of realmRoles) {
      roles.add(role)
    }

    // Roles de cliente
    const resourceAccess = tokenParsed.value?.resource_access || {}
    for (const [, access] of Object.entries(resourceAccess)) {
      if (access && access.roles) {
        for (const role of access.roles) {
          roles.add(role)
        }
      }
    }

    return Array.from(roles)
  }

  /**
   * Extraer roles por cliente
   */
  function extractClientRoles (): Record<string, string[]> {
    const resourceAccess = tokenParsed.value?.resource_access || {}
    const clientRoles: Record<string, string[]> = {}

    for (const [clientId, access] of Object.entries(resourceAccess)) {
      if (access && access.roles) {
        clientRoles[clientId] = access.roles
      }
    }

    return clientRoles
  }

  /**
   * Limpiar estado de autenticación
   */
  function clearAuthState () {
    isAuthenticated.value = false
    user.value = null
    token.value = null
    refreshToken.value = null
    idToken.value = null
    tokenParsed.value = null

    // Limpiar localStorage
    if (typeof window !== 'undefined') {
      localStorage.removeItem('auth_token')
      localStorage.removeItem('auth_user')
    }
  }

  /**
   * Configurar listeners de Keycloak
   */
  function setupKeycloakListeners () {
    keycloak.onAuthSuccess = () => {
      updateAuthState()
    }

    keycloak.onAuthError = () => {
      console.error('Authentication failed')
      clearAuthState()
    }

    keycloak.onAuthRefreshSuccess = () => {
      updateAuthState()
    }

    keycloak.onAuthRefreshError = () => {
      console.error('Failed to refresh token')
      logout()
    }

    keycloak.onAuthLogout = () => {
      clearAuthState()
    }

    keycloak.onTokenExpired = () => {
      updateToken()
    }
  }

  /**
   * Iniciar verificación periódica de tokens
   */
  function startTokenCheck () {
    if (tokenCheckInterval) {
      return
    }

    tokenCheckInterval = window.setInterval(() => {
      if (isAuthenticated.value) {
        updateToken()
      }
    }, TOKEN_CONFIG.checkInterval)
  }

  /**
   * Detener verificación de tokens
   */
  function stopTokenCheck () {
    if (tokenCheckInterval) {
      clearInterval(tokenCheckInterval)
      tokenCheckInterval = null
    }
  }

  return {
    // Estado
    isAuthenticated,
    user,
    token,
    refreshToken,
    idToken,
    tokenParsed,
    loading,
    error,
    initialized,
    initializing,

    // Getters
    userFullName,
    userEmail,
    userRoles,
    hasRole,
    hasAnyRole,
    hasAllRoles,
    sessionInfo,

    // Actions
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
  }
})
