/**
 * Authentication Types
 *
 * Tipos y interfaces relacionados con autenticación
 */

export interface User {
  id: string
  email: string
  name: string
  roles: string[]
}

export interface LoginCredentials {
  email?: string
  username?: string
  password: string
}

export interface RegisterData {
  username: string
  email: string
  password: string
  confirmPassword: string
  firstName: string
  lastName: string
}

export interface RegisterResponse {
  token: string
  user: User
  expiresIn: number // segundos hasta expiración
}

export interface LoginResponse {
  token: string
  user: User
  expiresIn: number // segundos hasta expiración
}

export interface AuthState {
  user: User | null
  token: string | null
  isAuthenticated: boolean
  tokenExpiration: number | null // timestamp de expiración
}

export interface TokenPayload {
  sub: string // user id
  email: string
  name: string
  roles: string[]
  exp: number // timestamp de expiración
  iat: number // timestamp de emisión
}
