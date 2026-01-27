/**
 * useNotifications Composable
 */

import type { WebSocketNotificationPayload } from '@/types/notification.types'
import type { WebSocketMessage } from '@/types/websocket.types'
import { storeToRefs } from 'pinia'
import { onBeforeUnmount, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { wsClient } from '@/api/websocket/client'
import { useNotificationStore } from '@/stores/notification.store'
import { MessageType } from '@/types/websocket.types'

export function useNotifications () {
  const notificationStore = useNotificationStore()
  const router = useRouter()

  // Refs del store
  const {
    notifications,
    currentNotification,
    unreadCount,
    hasNotifications,
    latestNotifications,
  } = storeToRefs(notificationStore)

  // Métodos del store
  const {
    show,
    hide,
    markAsRead,
    markAllAsRead,
    remove,
    clear,
    clearRead,
    success,
    info,
    warning,
    error,
  } = notificationStore

  /**
   * Maneja notificaciones desde WebSocket
   */
  function handleWebSocketNotification (message: WebSocketMessage) {
    if (message.type !== MessageType.NOTIFICATION) {
      return
    }

    const payload = message.data as WebSocketNotificationPayload

    // Crear notificación con acción si se proporciona
    const action = payload.action
      ? {
          label: payload.action.label,
          callback: () => {
            if (payload.action?.url) {
              router.push(payload.action.url)
            }
            if (payload.action?.event) {
              window.dispatchEvent(new CustomEvent(payload.action.event))
            }
          },
        }
      : undefined

    show({
      type: payload.type,
      title: payload.title,
      message: payload.message,
      icon: payload.icon,
      action,
    })
  }

  /**
   * Conecta al WebSocket para recibir notificaciones
   */
  function connectToNotifications () {
    wsClient.on('onMessage', handleWebSocketNotification)
  }

  // Auto-conectar y desconectar
  onMounted(() => {
    connectToNotifications()
  })

  return {
    // Estado
    notifications,
    currentNotification,
    unreadCount,
    hasNotifications,
    latestNotifications,

    // Métodos
    show,
    hide,
    markAsRead,
    markAllAsRead,
    remove,
    clear,
    clearRead,

    // Shortcuts
    success,
    info,
    warning,
    error,

    // WebSocket
    connectToNotifications,
  }
}
