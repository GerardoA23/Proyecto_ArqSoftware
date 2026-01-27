<template>
  <v-container class="fill-height" fluid>
    <v-row align="center" justify="center">
      <v-col cols="12" md="6" sm="8">
        <v-card class="text-center pa-8" elevation="4">
          <v-progress-circular
            v-if="loading"
            color="primary"
            indeterminate
            size="64"
          />

          <v-icon v-else-if="error" color="error" size="64">
            mdi-alert-circle
          </v-icon>

          <v-icon v-else color="success" size="64">
            mdi-check-circle
          </v-icon>

          <div class="text-h5 mt-6">
            {{ statusMessage }}
          </div>

          <div v-if="error" class="text-body-2 text-grey mt-2">
            {{ error }}
          </div>

          <v-btn
            v-if="error"
            class="mt-6"
            color="primary"
            prepend-icon="mdi-home"
            @click="goHome"
          >
            Ir al Inicio
          </v-btn>
        </v-card>
      </v-col>
    </v-row>
  </v-container>
</template>

<script lang="ts" setup>
  import { onMounted, ref } from 'vue'
  import { useRouter } from 'vue-router'
  import { useAuthStore } from '@/stores/auth.store'

  const router = useRouter()
  const authStore = useAuthStore()

  const loading = ref(true)
  const error = ref<string | null>(null)
  const statusMessage = ref('Procesando autenticación...')

  onMounted(async () => {
    try {
      // Esperar a que Keycloak procese el callback
      await new Promise(resolve => setTimeout(resolve, 1000))

      if (authStore.isAuthenticated) {
        statusMessage.value = '¡Autenticación exitosa!'

        // Redirigir a la página de destino o dashboard
        setTimeout(() => {
          router.push('/')
        }, 1000)
      } else {
        throw new Error('No se pudo completar la autenticación')
      }
    } catch (error_: any) {
      console.error('Error in auth callback:', error_)
      error.value = error_.message || 'Error al procesar la autenticación'
      statusMessage.value = 'Error de Autenticación'
    } finally {
      loading.value = false
    }
  })

  function goHome () {
    router.push('/')
  }
</script>
