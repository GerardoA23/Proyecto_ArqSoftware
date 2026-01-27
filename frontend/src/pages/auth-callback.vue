<script setup lang="ts">
  import AuthCallbackView from '@/views/AuthCallbackView.vue'

  definePage({
    meta: {
      layout: 'default',
      requiresAuth: false,
    },
  })
</script>

<template>
  <AuthCallbackView />
</template>
