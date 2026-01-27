<template>
  <LoginView />
</template>

<script lang="ts" setup>
  import LoginView from '@/views/LoginView.vue'

  definePage({
    meta: {
      requiresAuth: false,
      layout: 'default',
    },
  })
</script>
