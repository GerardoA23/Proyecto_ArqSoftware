<template>
  <FileDetailView />
</template>

<script lang="ts" setup>
  import FileDetailView from '@/views/FileDetailView.vue'

  definePage({
    meta: {
      requiresAuth: true,
      layout: 'default',
    },
  })
</script>
