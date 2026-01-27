<template>
  <div class="notification-manager">
    <!-- Snackbar para notificaciones -->
    <v-snackbar
      v-model="isVisible"
      :color="currentColor"
      :location="currentLocation"
      multi-line
      :timeout="currentTimeout"
      vertical
    >
      <div class="d-flex align-center">
        <v-icon v-if="currentNotification?.icon" class="mr-3" size="large">
          {{ currentNotification.icon }}
        </v-icon>
        <div class="flex-grow-1">
          <div v-if="currentNotification?.title" class="text-subtitle-1 font-weight-bold mb-1">
            {{ currentNotification.title }}
          </div>
          <div class="text-body-2">
            {{ currentNotification?.message }}
          </div>
        </div>
      </div>

      <template #actions>
        <!-- Acción personalizada -->
        <v-btn
          v-if="currentNotification?.action"
          color="white"
          variant="text"
          @click="handleAction"
        >
          {{ currentNotification.action.label }}
        </v-btn>

        <!-- Botón cerrar -->
        <v-btn
          icon="mdi-close"
          size="small"
          variant="text"
          @click="closeNotification"
        />
      </template>
    </v-snackbar>

    <!-- Badge de notificaciones (opcional, para mostrar en navbar) -->
    <slot
      :has-notifications="hasNotifications"
      :latest-notifications="latestNotifications"
      :unread-count="unreadCount"
    />
  </div>
</template>

<script lang="ts" setup>
  import { computed, watch } from 'vue'
  import { useNotifications } from '@/composables/useNotifications'
  import { NotificationType } from '@/types/notification.types'

  const {
    currentNotification,
    hasNotifications,
    latestNotifications,
    unreadCount,
    hide,
    markAsRead,
  } = useNotifications()

  // Visibilidad del snackbar
  const isVisible = computed({
    get: () => currentNotification.value !== null,
    set: value => {
      if (!value && currentNotification.value) {
        hide(currentNotification.value.id)
      }
    },
  })

  // Color según tipo
  const currentColor = computed(() => {
    if (!currentNotification.value) return 'info'

    switch (currentNotification.value.type) {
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
        return 'info'
      }
    }
  })

  // Ubicación
  const currentLocation = computed(() => {
    return currentNotification.value?.position || 'bottom'
  })

  // Timeout
  const currentTimeout = computed(() => {
    return currentNotification.value?.duration || 5000
  })

  // Manejar acción
  function handleAction () {
    if (currentNotification.value?.action) {
      currentNotification.value.action.callback()
      closeNotification()
    }
  }

  // Cerrar notificación
  function closeNotification () {
    if (currentNotification.value) {
      markAsRead(currentNotification.value.id)
      hide(currentNotification.value.id)
    }
  }

  // Marcar como leída cuando se muestra
  watch(currentNotification, newNotification => {
    if (newNotification) {
      // Marcar como leída después de 1 segundo de mostrada
      setTimeout(() => {
        if (newNotification) {
          markAsRead(newNotification.id)
        }
      }, 1000)
    }
  })
</script>

<style scoped>
  .notification-manager {
    /* Estilos adicionales si es necesario */
  }
</style>
