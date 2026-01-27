<template>
  <UploadView />
</template>

<script lang="ts" setup>
  import UploadView from '@/views/UploadView.vue'

  definePage({
    meta: {
      requiresAuth: true,
      layout: 'default',
    },
  })
</script>
