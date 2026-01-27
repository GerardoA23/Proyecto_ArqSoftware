<template>
  <RegisterView />
</template>

<script lang="ts" setup>
  import RegisterView from '@/views/RegisterView.vue'

  definePage({
    meta: {
      requiresAuth: false,
      layout: 'default',
    },
  })
</script>
