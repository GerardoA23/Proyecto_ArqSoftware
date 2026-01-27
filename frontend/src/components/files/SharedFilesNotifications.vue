<template>
  <v-menu
    v-model="menu"
    :close-on-content-click="false"
    location="bottom end"
    offset="8"
  >
    <template #activator="{ props: menuProps }">
      <v-badge
        :content="unreadCount"
        :model-value="unreadCount > 0"
        color="error"
        overlap
      >
        <v-btn
          icon="mdi-share-variant"
          variant="text"
          v-bind="menuProps"
        />
      </v-badge>
    </template>

    <v-card min-width="400" max-width="500">
      <v-card-title class="d-flex align-center">
        <v-icon icon="mdi-share-variant" class="mr-2" />
        Archivos Compartidos
        <v-spacer />
        <v-btn
          v-if="notifications.length > 0"
          icon="mdi-check-all"
          variant="text"
          size="small"
          @click="markAllAsRead"
        >
          <v-icon>mdi-check-all</v-icon>
          <v-tooltip activator="parent">Marcar todo como leído</v-tooltip>
        </v-btn>
      </v-card-title>

      <v-divider />

      <v-list v-if="notifications.length > 0" max-height="400" style="overflow-y: auto">
        <v-list-item
          v-for="(notification, index) in notifications"
          :key="index"
          :class="{ 'bg-blue-lighten-5': !notification.read }"
          @click="viewSharedFile(notification)"
        >
          <template #prepend>
            <v-avatar color="primary" size="40">
              <v-icon>mdi-file-document</v-icon>
            </v-avatar>
          </template>

          <v-list-item-title class="font-weight-medium">
            {{ notification.filename }}
          </v-list-item-title>

          <v-list-item-subtitle>
            <div>Compartido por: {{ notification.sharedBy }}</div>
            <div class="text-caption text-grey">
              {{ formatDate(notification.sharedAt) }}
            </div>
          </v-list-item-subtitle>

          <template #append>
            <v-btn
              icon="mdi-plus-circle"
              variant="text"
              size="small"
              color="primary"
              @click.stop="addToMyFiles(notification)"
            >
              <v-icon>mdi-plus-circle</v-icon>
              <v-tooltip activator="parent">Agregar a mis archivos</v-tooltip>
            </v-btn>
          </template>
        </v-list-item>
      </v-list>

      <v-card-text v-else class="text-center py-8">
        <v-icon size="64" color="grey-lighten-1">mdi-share-variant-outline</v-icon>
        <div class="text-h6 mt-4 text-grey">No hay archivos compartidos</div>
        <div class="text-caption text-grey">
          Aquí aparecerán los archivos que otros usuarios compartan contigo
        </div>
      </v-card-text>
    </v-card>
  </v-menu>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import type { FileSharedNotification } from '@/api/websocket/files-ws.service'
import { filesWebSocketService } from '@/api/websocket/files-ws.service'
import { websocketService } from '@/services/websocket.service'
import { filesService } from '@/api/rest/files.service'
import { notificationsService, type FileNotification } from '@/api/rest/notifications.service'

interface NotificationItem extends FileSharedNotification {
  read: boolean
  notificationId?: string
}

// Estado
const menu = ref(false)
const notifications = ref<NotificationItem[]>([])

// Computed
const unreadCount = computed(() => {
  return notifications.value.filter(n => !n.read).length
})

// Methods
function formatDate(dateString: string): string {
  const date = new Date(dateString)
  const now = new Date()
  const diffMs = now.getTime() - date.getTime()
  const diffMins = Math.floor(diffMs / 60000)

  if (diffMins < 1) return 'Ahora'
  if (diffMins < 60) return `Hace ${diffMins} min`
  
  const diffHours = Math.floor(diffMins / 60)
  if (diffHours < 24) return `Hace ${diffHours}h`
  
  const diffDays = Math.floor(diffHours / 24)
  if (diffDays < 7) return `Hace ${diffDays}d`
  
  return date.toLocaleDateString()
}

function addNotification(notification: FileSharedNotification) {
  notifications.value.unshift({
    ...notification,
    read: false,
  })

  // Limitar a 50 notificaciones
  if (notifications.value.length > 50) {
    notifications.value = notifications.value.slice(0, 50)
  }
}

async function viewSharedFile(notification: NotificationItem) {
  if (!notification.read && notification.notificationId) {
    try {
      // Mark as read in backend
      await notificationsService.markAsRead(notification.notificationId)
    } catch (error) {
      // Silently fail
    }
  }
  
  notification.read = true
  menu.value = false
}

async function addToMyFiles(notification: FileSharedNotification) {
  try {
    // Call backend to copy the shared file to the user's files
    await filesService.addSharedFileToMyFiles(notification.fileId)
    
    // Mark notification as read (cast to NotificationItem to access read property)
    const notifItem = notification as NotificationItem
    if (!notifItem.read) {
      notifItem.read = true
      if (notifItem.notificationId) {
        await notificationsService.markAsRead(notifItem.notificationId)
      }
    }
    
    // Close menu
    menu.value = false
    
    // You could add a toast notification here
    // showSuccessToast('Archivo agregado a tus archivos')
  } catch (error: any) {
    // showErrorToast('Error al agregar el archivo')
  }
}

async function markAllAsRead() {
  try {
    // Mark all as read in backend
    await notificationsService.markAllAsRead()
    // Update local state
    notifications.value.forEach(n => n.read = true)
  } catch (error) {
    // Silently fail
  }
}

/**
 * Load persisted notifications from backend
 */
async function loadPersistedNotifications() {
  try {
    const persistedNotifications = await notificationsService.getUnreadNotifications()
    
    // Convert backend format to component format
    const convertedNotifications: NotificationItem[] = persistedNotifications.map(n => ({
      fileId: n.fileId,
      filename: n.filename,
      contentType: n.contentType,
      size: n.size,
      sharedBy: n.sharedBy,
      sharedByEmail: n.sharedByEmail,
      message: n.message,
      sharedAt: n.sharedAt,
      category: undefined,  // Changed from null to undefined
      read: n.read,
      notificationId: n.id
    }))
    
    // Add to notifications list (newest first)
    notifications.value = [...convertedNotifications, ...notifications.value]
    
  } catch (error) {
    // Silently fail
  }
}

// Lifecycle
let subscriptionId: string | null = null

onMounted(async () => {
  // 1. Load persisted notifications from database first
  await loadPersistedNotifications()
  
  // 2. Wait for WebSocket to be connected before subscribing
  let attempts = 0
  const maxAttempts = 50 // 5 seconds max wait
  
  while (!websocketService.isConnected() && attempts < maxAttempts) {
    await new Promise(resolve => setTimeout(resolve, 100))
    attempts++
  }
  
  if (websocketService.isConnected()) {
    subscriptionId = filesWebSocketService.subscribeToSharedFiles((notification) => {
      addNotification(notification)
    })
  }
})

onUnmounted(() => {
  filesWebSocketService.unsubscribeFromSharedFiles()
})
</script>

<style scoped>
.v-list-item {
  cursor: pointer;
}

.v-list-item:hover {
  background-color: rgba(0, 0, 0, 0.04);
}
</style>
