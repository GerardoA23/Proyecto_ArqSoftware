/**
 * Configuración del cliente HTTP
 */

import type { RequestConfig } from '@/types/http.types'
import axios, { type AxiosError, type AxiosInstance, type AxiosRequestConfig, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { API_CONFIG, PUBLIC_ENDPOINTS } from '@/config/api.config'
import { getRetryDelay, isRetriableError, parseAxiosError, shouldLogout } from '@/utils/http-error'

const client: AxiosInstance = axios.create({
  baseURL: API_CONFIG.baseURL,
  timeout: API_CONFIG.timeout,
  headers: API_CONFIG.headers,
})

client.interceptors.request.use(
  async (config: InternalAxiosRequestConfig) => {
    const requestConfig = config as RequestConfig

    if (!requestConfig.skipAuth) {
      const isPublicEndpoint = PUBLIC_ENDPOINTS.some(endpoint =>
        config.url?.includes(endpoint),
      )

      if (!isPublicEndpoint) {
        const { useAuthStore } = await import('@/stores/auth.store')
        const authStore = useAuthStore()

        if (authStore.isAuthenticated) {
          await authStore.updateToken()

          if (authStore.token) {
            config.headers.Authorization = `Bearer ${authStore.token}`
          }
        }
      }
    }

    config.headers['X-Request-ID'] = generateRequestId()

    config.headers['X-Request-Time'] = Date.now().toString()

    return config
  },
  error => {
    throw error
  },
)

/**
 * Respuesta interceptor para manejo de errores globales
 */
client.interceptors.response.use(
  (response: AxiosResponse) => {
    return response
  },
  async (error: AxiosError) => {
    const originalRequest = error.config as RequestConfig

    if (!originalRequest) {
      throw error
    }

    if (shouldLogout(error)) {
      localStorage.removeItem('auth_token')
      localStorage.removeItem('token_expiration')

      if (!window.location.pathname.includes('/login')) {
        window.location.href = '/login'
      }

      throw error
    }

    if (isRetriableError(error) && !originalRequest.skipErrorHandling) {
      const retryCount = originalRequest._retry || 0
      const maxRetries = API_CONFIG.retry.retries

      if (retryCount < maxRetries) {
        originalRequest._retry = retryCount + 1

        const delay = getRetryDelay(retryCount, API_CONFIG.retry.retryDelay)
        await new Promise(resolve => setTimeout(resolve, delay))
        return client(originalRequest)
      }
    }

    const parsedError = parseAxiosError(error)
    throw parsedError
  },
)

/**
 * Genera un ID único para cada petición
 */
function generateRequestId (): string {
  return `${Date.now()}-${Math.random().toString(36).slice(2, 9)}`
}

/**
 * Exportar instancia configurada
 */
export default client

/**
 * Helpers para peticiones comunes
 */
export const http = {
  /**
   * GET request
   */
  get: <T = any>(url: string, config?: AxiosRequestConfig) =>
    client.get<T>(url, config),

  /**
   * POST request
   */
  post: <T = any>(url: string, data?: any, config?: AxiosRequestConfig) =>
    client.post<T>(url, data, config),

  /**
   * PUT request
   */
  put: <T = any>(url: string, data?: any, config?: AxiosRequestConfig) =>
    client.put<T>(url, data, config),

  /**
   * PATCH request
   */
  patch: <T = any>(url: string, data?: any, config?: AxiosRequestConfig) =>
    client.patch<T>(url, data, config),

  /**
   * DELETE request
   */
  delete: <T = any>(url: string, config?: AxiosRequestConfig) =>
    client.delete<T>(url, config),

  /**
   * Upload file (multipart/form-data)
   */
  upload: <T = any>(url: string, formData: FormData, config?: AxiosRequestConfig) =>
    client.post<T>(url, formData, {
      ...config,
      headers: {
        'Content-Type': 'multipart/form-data',
        ...config?.headers,
      },
    }),

  /**
   * Download file
   */
  download: (url: string, config?: AxiosRequestConfig) =>
    client.get(url, {
      ...config,
      responseType: 'blob',
    }),
}
