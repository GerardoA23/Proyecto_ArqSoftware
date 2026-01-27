<template>
  <HomeView />
</template>

<script lang="ts" setup>
  import { onMounted } from 'vue'
  import { useRouter } from 'vue-router'
  import { useAuth } from '@/composables/useAuth'
  import HomeView from '@/views/HomeView.vue'

  const router = useRouter()
  const { isAuthenticated } = useAuth()

  onMounted(() => {
    // Redirigir automáticamente si está autenticado
    if (isAuthenticated.value) {
      router.push('/dashboard')
    }
  })

  definePage({
    meta: {
      requiresAuth: false,
      layout: 'default',
    },
  })
</script>
