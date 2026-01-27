/**
 * HTTP Error Utilities
 *
 * Utilidades para manejo de errores HTTP
 */

import type { AxiosError } from 'axios'
import type { HttpError, HttpErrorResponse } from '@/types/http.types'
import { HttpErrorCode } from '@/types/http.types'

/**
 * Extrae información de error de una respuesta Axios
 */
export function parseAxiosError (error: AxiosError): HttpError {
  // Error de red (sin respuesta del servidor)
  if (!error.response) {
    if (error.code === 'ECONNABORTED') {
      return {
        message: 'La petición ha excedido el tiempo de espera',
        statusCode: 0,
        code: HttpErrorCode.TIMEOUT,
      }
    }

    return {
      message: 'Error de conexión con el servidor',
      statusCode: 0,
      code: HttpErrorCode.NETWORK_ERROR,
    }
  }

  const response = error.response
  const data = response.data as HttpErrorResponse

  // Mapear código de estado HTTP a tipo de error
  const statusCode = response.status
  let code: string = HttpErrorCode.UNKNOWN_ERROR

  switch (statusCode) {
    case 401: {
      code = HttpErrorCode.UNAUTHORIZED
      break
    }
    case 403: {
      code = HttpErrorCode.FORBIDDEN
      break
    }
    case 404: {
      code = HttpErrorCode.NOT_FOUND
      break
    }
    case 422: {
      code = HttpErrorCode.VALIDATION_ERROR
      break
    }
    case 500: {
      code = HttpErrorCode.SERVER_ERROR
      break
    }
    case 502: {
      code = HttpErrorCode.SERVER_ERROR
      break
    }
    case 503: {
      code = HttpErrorCode.SERVER_ERROR
      break
    }
    case 504: {
      code = HttpErrorCode.SERVER_ERROR
      break
    }
    default: {
      code = HttpErrorCode.SERVER_ERROR
      break
    }
  }

  return {
    message: data?.message || getDefaultErrorMessage(statusCode),
    statusCode,
    code: data?.code || code,
    errors: data?.errors,
    timestamp: data?.timestamp,
    path: data?.path,
  }
}

/**
 * Mensaje de error por defecto según código HTTP
 */
function getDefaultErrorMessage (statusCode: number): string {
  const messages: Record<number, string> = {
    400: 'Petición inválida',
    401: 'No autorizado. Por favor, inicia sesión',
    403: 'No tienes permisos para realizar esta acción',
    404: 'Recurso no encontrado',
    408: 'Tiempo de espera agotado',
    422: 'Error de validación',
    429: 'Demasiadas peticiones. Intenta más tarde',
    500: 'Error interno del servidor',
    502: 'Gateway incorrecto',
    503: 'Servicio no disponible',
    504: 'Tiempo de espera del gateway agotado',
  }

  return messages[statusCode] || 'Ha ocurrido un error inesperado'
}

/**
 * Determina si un error es recuperable (reintentable)
 */
export function isRetriableError (error: AxiosError): boolean {
  if (!error.response) {
    return true
  }

  const status = error.response.status

  return [408, 429, 500, 502, 503, 504].includes(status)
}

/**
 * Calcula el delay para el próximo reintento (exponential backoff)
 */
export function getRetryDelay (retryCount: number, baseDelay: number = 1000): number {
  const exponentialDelay = baseDelay * Math.pow(2, retryCount)
  const jitter = Math.random() * 1000
  return Math.min(exponentialDelay + jitter, 10_000) // Máximo 10 segundos
}

/**
 * Formatea errores de validación
 */
export function formatValidationErrors (errors?: Record<string, string[]>): string {
  if (!errors) {
    return ''
  }

  return Object.entries(errors)
    .map(([field, messages]) => `${field}: ${messages.join(', ')}`)
    .join('\n')
}

/**
 * Determina si el error requiere logout
 */
export function shouldLogout (error: AxiosError): boolean {
  return error.response?.status === 401
}

/**
 * Crea un mensaje de error amigable para el usuario
 */
export function getUserFriendlyErrorMessage (error: HttpError): string {
  if (error.errors) {
    const validationErrors = formatValidationErrors(error.errors)
    return `${error.message}\n\n${validationErrors}`
  }

  return error.message
}
