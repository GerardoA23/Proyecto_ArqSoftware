/**
 * HTTP Types
 *
 * Tipos para manejo de peticiones HTTP
 */

import type { AxiosError, AxiosRequestConfig } from 'axios'

export interface HttpError {
  message: string
  statusCode: number
  code?: string
  errors?: Record<string, string[]>
  timestamp?: string
  path?: string
}

export interface RetryConfig {
  retries: number
  retryDelay: number
  retryCondition?: (error: AxiosError) => boolean
}

export interface RequestConfig extends AxiosRequestConfig {
  _retry?: number
  skipAuth?: boolean
  skipErrorHandling?: boolean
}

export enum HttpErrorCode {
  NETWORK_ERROR = 'NETWORK_ERROR',
  TIMEOUT = 'TIMEOUT',
  UNAUTHORIZED = 'UNAUTHORIZED',
  FORBIDDEN = 'FORBIDDEN',
  NOT_FOUND = 'NOT_FOUND',
  SERVER_ERROR = 'SERVER_ERROR',
  VALIDATION_ERROR = 'VALIDATION_ERROR',
  UNKNOWN_ERROR = 'UNKNOWN_ERROR',
}

export interface HttpErrorResponse {
  success: false
  message: string
  code: string
  errors?: Record<string, string[]>
  timestamp: string
  path: string
}
