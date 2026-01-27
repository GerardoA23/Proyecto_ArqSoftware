/**
 * Notification Store
 */

import type {
  Notification,
  NotificationOptions,
  NotificationPosition,
  NotificationType,
} from '@/types/notification.types'
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { NotificationType as Type } from '@/types/notification.types'

export const useNotificationStore = defineStore('notification', () => {
  // Estado
  const notifications = ref<Notification[]>([])
  const maxNotifications = ref(5)
  const defaultDuration = ref(5000) // 5 segundos
  const currentNotification = ref<Notification | null>(null)

  // Getters
  const unreadCount = computed(() => {
    return notifications.value.filter(n => !n.read).length
  })

  const hasNotifications = computed(() => {
    return notifications.value.length > 0
  })

  const latestNotifications = computed(() => {
    return notifications.value.slice(0, maxNotifications.value)
  })

  // Actions

  /**
   * Muestra una notificación
   */
  function show (options: NotificationOptions): string {
    const notification: Notification = {
      id: generateId(),
      type: options.type || Type.INFO,
      title: options.title,
      message: options.message,
      duration: options.duration ?? defaultDuration.value,
      position: options.position,
      icon: options.icon || getDefaultIcon(options.type || Type.INFO),
      action: options.action,
      timestamp: Date.now(),
      read: false,
    }

    // Agregar a la lista
    notifications.value.unshift(notification)

    // Establecer como notificación actual
    currentNotification.value = notification

    // Auto-ocultar si tiene duración
    if (notification.duration && notification.duration > 0) {
      setTimeout(() => {
        hide(notification.id)
      }, notification.duration)
    }

    // Limpiar notificaciones antiguas si excede el máximo
    if (notifications.value.length > maxNotifications.value * 2) {
      notifications.value = notifications.value.slice(0, maxNotifications.value * 2)
    }

    return notification.id
  }

  /**
   * Oculta una notificación
   */
  function hide (id: string) {
    if (currentNotification.value?.id === id) {
      currentNotification.value = null
    }
  }

  /**
   * Marca una notificación como leída
   */
  function markAsRead (id: string) {
    const notification = notifications.value.find(n => n.id === id)
    if (notification) {
      notification.read = true
    }
  }

  /**
   * Marca todas las notificaciones como leídas
   */
  function markAllAsRead () {
    for (const n of notifications.value) {
      n.read = true
    }
  }

  /**
   * Elimina una notificación
   */
  function remove (id: string) {
    const index = notifications.value.findIndex(n => n.id === id)
    if (index !== -1) {
      notifications.value.splice(index, 1)
    }
    hide(id)
  }

  /**
   * Limpia todas las notificaciones
   */
  function clear () {
    notifications.value = []
    currentNotification.value = null
  }

  /**
   * Limpia notificaciones leídas
   */
  function clearRead () {
    notifications.value = notifications.value.filter(n => !n.read)
  }

  // Métodos de atajo para tipos específicos

  function success (message: string, title?: string, duration?: number): string {
    return show({
      type: Type.SUCCESS,
      message,
      title,
      duration,
    })
  }

  function info (message: string, title?: string, duration?: number): string {
    return show({
      type: Type.INFO,
      message,
      title,
      duration,
    })
  }

  function warning (message: string, title?: string, duration?: number): string {
    return show({
      type: Type.WARNING,
      message,
      title,
      duration,
    })
  }

  function error (message: string, title?: string, duration?: number): string {
    return show({
      type: Type.ERROR,
      message,
      title,
      duration: duration || 0,
    })
  }

  // Utilidades

  function generateId (): string {
    return `notif_${Date.now()}_${Math.random().toString(36).slice(2, 9)}`
  }

  function getDefaultIcon (type: NotificationType): string {
    switch (type) {
      case Type.SUCCESS: {
        return 'mdi-check-circle'
      }
      case Type.INFO: {
        return 'mdi-information'
      }
      case Type.WARNING: {
        return 'mdi-alert'
      }
      case Type.ERROR: {
        return 'mdi-alert-circle'
      }
      default: {
        return 'mdi-bell'
      }
    }
  }

  return {
    // Estado
    notifications,
    currentNotification,
    maxNotifications,
    defaultDuration,

    // Getters
    unreadCount,
    hasNotifications,
    latestNotifications,

    // Actions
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
  }
})
