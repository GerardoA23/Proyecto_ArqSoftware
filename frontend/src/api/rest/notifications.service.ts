import client from './client'

export interface FileNotification {
  id: string
  fileId: string
  filename: string
  contentType: string
  size: number
  sharedBy: string
  sharedByEmail: string
  message: string
  read: boolean
  sharedAt: string
  readAt?: string
}

class NotificationsService {
  private readonly BASE_URL = '/notifications'

  /**
   * Obtener todas las notificaciones
   */
  async getAllNotifications (): Promise<FileNotification[]> {
    const response = await client.get<FileNotification[]>(this.BASE_URL)
    return response.data
  }

  /**
   * Obtener notificaciones no leídas para el usuario actual
   */
  async getUnreadNotifications (): Promise<FileNotification[]> {
    const response = await client.get<FileNotification[]>(`${this.BASE_URL}/unread`)
    return response.data
  }

  /**
   * Obtener el conteo de notificaciones no leídas
   */
  async getUnreadCount (): Promise<number> {
    const response = await client.get<{ count: number }>(`${this.BASE_URL}/unread/count`)
    return response.data.count
  }

  /**
   * Marcar una notificación como leída
   */
  async markAsRead (notificationId: string): Promise<void> {
    await client.put(`${this.BASE_URL}/${notificationId}/read`)
  }

  /**
   * Marcar todas las notificaciones como leídas
   */
  async markAllAsRead (): Promise<void> {
    await client.put(`${this.BASE_URL}/read-all`)
  }
}

export const notificationsService = new NotificationsService()
