<template>
  <v-snackbar
    v-model="show"
    :color="statusColor"
    location="bottom right"
    :timeout="-1"
    variant="elevated"
  >
    <div class="d-flex align-center">
      <v-icon
        :class="{ 'rotating-icon': connecting || reconnecting }"
        :icon="statusIcon"
        start
      />
      <span class="ml-2">{{ statusText }}</span>
    </div>

    <template #actions>
      <v-btn
        icon="mdi-close"
        size="small"
        variant="text"
        @click="show = false"
      />
    </template>
  </v-snackbar>
</template>

<script lang="ts" setup>
  import { ref, watch } from 'vue'
  import { useWebSocketMonitor } from '@/composables/useWebSocketMonitor'

  const {
    connected,
    connecting,
    reconnecting,
    statusColor,
    statusText,
    statusIcon,
  } = useWebSocketMonitor()

  const show = ref(false)
  const dismissedStatus = ref<string | null>(null)

  // Mostrar cuando hay cambios de estado
  watch([connected, connecting, reconnecting], ([isConnected, isConnecting, isReconnecting]) => {
    let currentStatus = 'disconnected'
    if (isConnected) {
      currentStatus = 'connected'
    } else if (isConnecting) {
      currentStatus = 'connecting'
    } else if (isReconnecting) {
      currentStatus = 'reconnecting'
    }

    // No mostrar si el usuario lo descartó y el estado no cambió
    if (dismissedStatus.value === currentStatus) {
      return
    }

    // Mostrar solo para estados importantes
    if (isReconnecting || !isConnected) {
      show.value = true
      dismissedStatus.value = null
    } else if (isConnected) {
      // Mostrar brevemente cuando se conecta
      show.value = true
      setTimeout(() => {
        show.value = false
      }, 3000)
    }
  }, { immediate: false })

  watch(show, isShowing => {
    if (!isShowing) {
      // Guardar el estado cuando se descarta
      let status = 'disconnected'
      if (connected.value) {
        status = 'connected'
      } else if (connecting.value) {
        status = 'connecting'
      } else if (reconnecting.value) {
        status = 'reconnecting'
      }
      dismissedStatus.value = status
    }
  })
</script>

<style scoped>
@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

.rotating-icon {
  animation: rotate 2s linear infinite;
}
</style>
