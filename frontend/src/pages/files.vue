<template>
  <FilesView />
</template>

<script lang="ts" setup>
  import FilesView from '@/views/FilesView.vue'

  definePage({
    meta: {
      requiresAuth: true,
      layout: 'default',
    },
  })
</script>
