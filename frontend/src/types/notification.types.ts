/**
 * Notification Types
 * Tipos para el sistema de notificaciones
 */

/**
 * Tipos de notificación
 */
export enum NotificationType {
  SUCCESS = 'success',
  INFO = 'info',
  WARNING = 'warning',
  ERROR = 'error',
}

/**
 * Posición de la notificación
 */
export enum NotificationPosition {
  TOP = 'top',
  BOTTOM = 'bottom',
  TOP_LEFT = 'top left',
  TOP_RIGHT = 'top right',
  BOTTOM_LEFT = 'bottom left',
  BOTTOM_RIGHT = 'bottom right',
}

/**
 * Interfaz de notificación
 */
export interface Notification {
  id: string
  type: NotificationType
  title?: string
  message: string
  duration?: number // Duración en ms (0 = permanente)
  position?: NotificationPosition
  icon?: string
  action?: NotificationAction
  timestamp: number
  read: boolean
}

/**
 * Acción de notificación
 */
export interface NotificationAction {
  label: string
  callback: () => void
}

/**
 * Opciones para crear notificación
 */
export interface NotificationOptions {
  title?: string
  message: string
  type?: NotificationType
  duration?: number
  position?: NotificationPosition
  icon?: string
  action?: NotificationAction
}

/**
 * Payload de notificación desde WebSocket
 */
export interface WebSocketNotificationPayload {
  type: NotificationType
  title?: string
  message: string
  icon?: string
  action?: {
    label: string
    url?: string
    event?: string
  }
}
