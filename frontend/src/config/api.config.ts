/**
 * API Configuration
 */

import { env } from './env'

export const API_CONFIG = {
  // Base URLs
  baseURL: env.apiBaseUrl,
  timeout: 30_000, // 30 segundos

  // Retry configuration
  retry: {
    retries: 3,
    retryDelay: 1000, // 1 segundo
    retryOn: [408, 429, 500, 502, 503, 504], // Códigos HTTP para reintentar
  },

  // Headers por defecto
  headers: {
    'Content-Type': 'application/json',
    'Accept': 'application/json',
  },

  // Endpoints
  endpoints: {
    auth: {
      login: '/auth/login',
      register: '/auth/register',
      logout: '/auth/logout',
      refresh: '/auth/refresh',
      verify: '/auth/verify',
      profile: '/auth/profile',
    },
    files: {
      list: '/files',
      upload: '/files/upload',
      download: '/files/download',
      delete: '/files',
      metadata: '/files/metadata',
    },
  },
}

// Endpoints que no requieren autenticación
export const PUBLIC_ENDPOINTS = [
  '/auth/login',
  '/auth/register',
  '/auth/forgot-password',
  '/auth/reset-password',
]

// Endpoints que deben usar retry
export const RETRY_ENDPOINTS = [
  '/files',
  '/notifications',
]
