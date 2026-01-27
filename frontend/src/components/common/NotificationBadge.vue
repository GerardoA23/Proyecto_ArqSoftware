<template>
  <v-menu :close-on-content-click="false" location="bottom end" width="400">
    <template #activator="{ props }">
      <v-btn icon variant="text" v-bind="props">
        <v-badge
          color="primary"
          :content="unreadCount"
          :model-value="unreadCount > 0"
          overlap
        >
          <v-icon>mdi-bell</v-icon>
        </v-badge>
      </v-btn>
    </template>

    <v-card>
      <v-card-title class="d-flex align-center justify-space-between">
        <span>Notificaciones</span>
        <div>
          <v-btn
            v-if="hasNotifications"
            icon="mdi-check-all"
            size="small"
            variant="text"
            @click="markAllAsRead"
          />
          <v-btn
            v-if="hasNotifications"
            icon="mdi-delete-sweep"
            size="small"
            variant="text"
            @click="clearRead"
          />
        </div>
      </v-card-title>
      <v-divider />

      <v-card-text v-if="!hasNotifications" class="text-center py-8">
        <v-icon color="grey" size="64">mdi-bell-off</v-icon>
        <p class="text-body-1 mt-4 text-grey">
          No hay notificaciones
        </p>
      </v-card-text>

      <v-list v-else class="pa-0" max-height="400" style="overflow-y: auto">
        <template v-for="(notification, index) in latestNotifications" :key="notification.id">
          <v-list-item
            :class="{ 'bg-grey-lighten-4': !notification.read }"
            @click="handleNotificationClick(notification)"
          >
            <template #prepend>
              <v-avatar :color="getTypeColor(notification.type)">
                <v-icon color="white">
                  {{ notification.icon }}
                </v-icon>
              </v-avatar>
            </template>

            <v-list-item-title class="font-weight-medium">
              {{ notification.title || getTypeLabel(notification.type) }}
            </v-list-item-title>
            <v-list-item-subtitle class="text-wrap">
              {{ notification.message }}
            </v-list-item-subtitle>
            <v-list-item-subtitle class="text-caption mt-1">
              {{ formatTime(notification.timestamp) }}
            </v-list-item-subtitle>

            <template #append>
              <v-btn
                icon="mdi-close"
                size="x-small"
                variant="text"
                @click.stop="remove(notification.id)"
              />
            </template>
          </v-list-item>
          <v-divider v-if="index < latestNotifications.length - 1" />
        </template>
      </v-list>

      <v-divider v-if="hasNotifications" />
      <v-card-actions v-if="hasNotifications">
        <v-btn block color="primary" variant="text" @click="clear">
          Limpiar Todas
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-menu>
</template>

<script lang="ts" setup>
  import type { Notification } from '@/types/notification.types'
  import { useNotifications } from '@/composables/useNotifications'
  import { NotificationType } from '@/types/notification.types'

  const {
    latestNotifications,
    unreadCount,
    hasNotifications,
    markAsRead,
    markAllAsRead,
    remove,
    clear,
    clearRead,
  } = useNotifications()

  function handleNotificationClick (notification: Notification) {
    markAsRead(notification.id)

    if (notification.action) {
      notification.action.callback()
    }
  }

  function getTypeColor (type: NotificationType): string {
    switch (type) {
      case NotificationType.SUCCESS: {
        return 'success'
      }
      case NotificationType.INFO: {
        return 'info'
      }
      case NotificationType.WARNING: {
        return 'warning'
      }
      case NotificationType.ERROR: {
        return 'error'
      }
      default: {
        return 'grey'
      }
    }
  }

  function getTypeLabel (type: NotificationType): string {
    switch (type) {
      case NotificationType.SUCCESS: {
        return 'Éxito'
      }
      case NotificationType.INFO: {
        return 'Información'
      }
      case NotificationType.WARNING: {
        return 'Advertencia'
      }
      case NotificationType.ERROR: {
        return 'Error'
      }
      default: {
        return 'Notificación'
      }
    }
  }

  function formatTime (timestamp: number): string {
    const now = Date.now()
    const diff = now - timestamp
    const seconds = Math.floor(diff / 1000)
    const minutes = Math.floor(seconds / 60)
    const hours = Math.floor(minutes / 60)
    const days = Math.floor(hours / 24)

    if (days > 0) {
      return `Hace ${days} día${days === 1 ? '' : 's'}`
    }
    if (hours > 0) {
      return `Hace ${hours} hora${hours === 1 ? '' : 's'}`
    }
    if (minutes > 0) {
      return `Hace ${minutes} minuto${minutes === 1 ? '' : 's'}`
    }
    return 'Ahora mismo'
  }

</script>
