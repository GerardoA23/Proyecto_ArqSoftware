<template>
  <UnauthorizedView />
</template>

<script lang="ts" setup>
  import UnauthorizedView from '@/views/UnauthorizedView.vue'

  definePage({
    meta: {
      requiresAuth: false,
      layout: 'default',
    },
  })
</script>
