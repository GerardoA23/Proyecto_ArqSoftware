/**
 * JWT Utilities
 *
 * Utilidades para manejo de tokens JWT
 */

import type { TokenPayload } from '@/types/auth.types'

/**
 * Decodifica un token JWT sin verificar la firma
 */
export function decodeToken (token: string): TokenPayload | null {
  try {
    const base64Url = token.split('.')[1]
    const base64 = base64Url?.replace(/-/g, '+').replace(/_/g, '/')
    const jsonPayload = decodeURIComponent(
      atob(base64 || '')
        .split('')
        .map(c => '%' + ('00' + c.codePointAt(0)?.toString(16) || '00').slice(-2))
        .join(''),
    )
    return JSON.parse(jsonPayload)
  } catch {
    return null
  }
}

/**
 * Verifica si un token ha expirado
 */
export function isTokenExpired (token: string): boolean {
  const payload = decodeToken(token)
  if (!payload || !payload.exp) {
    return true
  }

  const now = Math.floor(Date.now() / 1000)
  return payload.exp < now
}

/**
 * Obtiene el tiempo restante hasta la expiración en segundos
 */
export function getTokenTimeToExpire (token: string): number {
  const payload = decodeToken(token)
  if (!payload || !payload.exp) {
    return 0
  }

  const now = Math.floor(Date.now() / 1000)
  return Math.max(0, payload.exp - now)
}

/**
 * Extrae información del usuario del token
 */
export function getUserFromToken (token: string) {
  const payload = decodeToken(token)
  if (!payload) {
    return null
  }

  return {
    id: payload.sub,
    email: payload.email,
    name: payload.name,
    roles: payload.roles || [],
  }
}
