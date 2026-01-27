/**
 * Servicio para autenticación de usuarios
 */

import type { ApiResponse } from '@/types/api.types'
import type { LoginCredentials, LoginResponse, RegisterData, RegisterResponse, User } from '@/types/auth.types'
import { API_CONFIG } from '@/config/api.config'
import { http } from './client'

export const authService = {
  /**
   * Iniciar sesión
   */
  async login (credentials: LoginCredentials): Promise<any> {
    const loginData = {
      username: credentials.username || credentials.email,
      password: credentials.password,
    }

    const response = await http.post<any>(
      API_CONFIG.endpoints.auth.login,
      loginData,
      { skipAuth: true } as any,
    )

    return {
      access_token: response.data.accessToken || response.data.access_token,
      token_type: response.data.tokenType || response.data.token_type || 'Bearer',
      refresh_token: response.data.refreshToken || response.data.refresh_token,
    }
  },

  /**
   * Registrar nuevo usuario
   */
  async register (data: RegisterData): Promise<RegisterResponse> {
    const registerPayload = {
      username: data.username.trim(),
      email: data.email.trim(),
      password: data.password,
      firstName: data.firstName.trim(),
      lastName: data.lastName.trim(),
    }

    const response = await http.post<ApiResponse<RegisterResponse>>(
      API_CONFIG.endpoints.auth.register,
      registerPayload,
      { skipAuth: true } as any,
    )
    return response.data.data
  },

  async logout (): Promise<void> {
    await http.post(API_CONFIG.endpoints.auth.logout)
  },

  async refreshToken (): Promise<LoginResponse> {
    const response = await http.post<ApiResponse<LoginResponse>>(
      API_CONFIG.endpoints.auth.refresh,
    )
    return response.data.data
  },

  async verifyToken (): Promise<boolean> {
    try {
      await http.get(API_CONFIG.endpoints.auth.verify)
      return true
    } catch {
      return false
    }
  },

  async getProfile (): Promise<User> {
    const response = await http.get<ApiResponse<User>>(
      API_CONFIG.endpoints.auth.profile,
    )
    return response.data.data
  },
}
