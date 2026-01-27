<template>
  <v-app>
    <AppNavbar />

    <v-main>
      <v-container fluid class="pa-4">
        <router-view />
      </v-container>
    </v-main>
  </v-app>
</template>

<script lang="ts" setup>
  import AppNavbar from '@/components/layout/AppNavbar.vue'
</script>
