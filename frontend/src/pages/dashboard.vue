<template>
  <DashboardView />
</template>

<script lang="ts" setup>
  import DashboardView from '@/views/DashboardView.vue'

  definePage({
    meta: {
      requiresAuth: true,
      layout: 'default',
    },
  })
</script>
