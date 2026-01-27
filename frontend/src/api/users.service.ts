/**
 * Users Service
 */

import client from './rest/client'

export interface AvailableUser {
  username: string
  email: string
  firstName: string
  lastName: string
}

class UsersService {
  /**
   * Obtener la lista de usuarios disponibles para compartir archivos
   */
  async getAvailableUsers(): Promise<AvailableUser[]> {
    const response = await client.get<AvailableUser[]>('/users/available')
    return response.data
  }
}

export const usersService = new UsersService()
