<template>
  <v-app>
    <router-view />

    <!-- Sistema global de notificaciones -->
    <NotificationManager />

    <!-- Indicador de estado WebSocket (opcional, solo muestra en reconexión) -->
    <WebSocketStatusIndicator />
  </v-app>
</template>

<script lang="ts" setup>
  import { onMounted, onUnmounted, watch } from 'vue'
  import NotificationManager from '@/components/common/NotificationManager.vue'
  import WebSocketStatusIndicator from '@/components/common/WebSocketStatusIndicator.vue'
  import { websocketService } from '@/services/websocket.service'
  import { useAuthStore } from '@/stores/auth.store'

  const authStore = useAuthStore()

  /**
   * Conectar WebSocket cuando el usuario esté autenticado
   */
  async function connectWebSocket () {
    if (authStore.isAuthenticated && authStore.token) {
      try {
        await websocketService.connect(authStore.token)
      } catch (error) {
        // Silently fail - WebSocket will retry
      }
    }
  }

  /**
   * Manejar visibilidad de la página
   */
  function handleVisibilityChange () {
    if (document.hidden) {
      // No desconectar, solo loggear
    } else {
      // Reconectar si está desconectado
      if (!websocketService.isConnected() && authStore.isAuthenticated) {
        connectWebSocket()
      }
    }
  }

  function handleBeforeUnload () {
    // No hacer nada especial, el navegador maneja el cierre
  }

  // Watch para cambios en autenticación
  watch(() => authStore.isAuthenticated, isAuthed => {
    if (isAuthed) {
      connectWebSocket()
    } else {
      websocketService.disconnect()
    }
  })

  // Lifecycle
  onMounted(() => {
    // Conectar si ya está autenticado
    connectWebSocket()

    // Escuchar eventos de visibilidad
    document.addEventListener('visibilitychange', handleVisibilityChange)
    window.addEventListener('beforeunload', handleBeforeUnload)

    // Reconectar al cargar si está autenticado
    if (authStore.isAuthenticated && !websocketService.isConnected()) {
      connectWebSocket()
    }
  })

  onUnmounted(() => {
    // Limpiar listeners
    document.removeEventListener('visibilitychange', handleVisibilityChange)
    window.removeEventListener('beforeunload', handleBeforeUnload)
  })
</script>
