<template>
  <v-app-bar color="primary" elevation="2">
    <v-app-bar-nav-icon
      v-if="isAuthenticated"
      @click="drawer = !drawer"
    />

    <v-app-bar-title>
      Sistema de Gestión de Archivos
    </v-app-bar-title>

    <v-spacer />

    <template v-if="isAuthenticated">
      <v-btn
        class="mr-2"
        icon="mdi-view-dashboard"
        to="/dashboard"
        variant="text"
      />
      <v-btn
        class="mr-2"
        icon="mdi-file-document-multiple"
        to="/files"
        variant="text"
      />
      <v-btn
        class="mr-2"
        icon="mdi-cloud-upload"
        to="/upload"
        variant="text"
      />

      <!-- Badge de notificaciones -->
      <NotificationBadge />

      <!-- Notificaciones de archivos compartidos -->
      <SharedFilesNotifications />

      <v-menu>
        <template #activator="{ props }">
          <v-chip
            class="mr-2"
            prepend-icon="mdi-account"
            v-bind="props"
          >
            {{ displayName }}
          </v-chip>
        </template>
        <v-list>
          <v-list-item @click="handleLogout">
            <template #prepend>
              <v-icon>mdi-logout</v-icon>
            </template>
            <v-list-item-title>Cerrar Sesión</v-list-item-title>
          </v-list-item>
        </v-list>
      </v-menu>
    </template>

    <template v-else>
      <v-btn class="mr-2" to="/login" variant="text">
        Iniciar Sesión
      </v-btn>
      <v-btn color="white" to="/register" variant="outlined">
        Registrarse
      </v-btn>
    </template>
  </v-app-bar>

  <!-- Navigation Drawer -->
  <v-navigation-drawer
    v-if="isAuthenticated"
    v-model="drawer"
    temporary
  >
    <v-list>
      <v-list-item :subtitle="displayEmail" :title="displayName">
        <template #prepend>
          <v-avatar color="primary">
            <v-icon>mdi-account</v-icon>
          </v-avatar>
        </template>
      </v-list-item>
    </v-list>

    <v-divider />

    <v-list density="compact" nav>
      <v-list-item
        prepend-icon="mdi-view-dashboard"
        title="Dashboard"
        to="/dashboard"
        value="dashboard"
      />
      <v-list-item
        prepend-icon="mdi-file-document-multiple"
        title="Mis Archivos"
        to="/files"
        value="files"
      />
      <v-list-item
        prepend-icon="mdi-cloud-upload"
        title="Subir Archivos"
        to="/upload"
        value="upload"
      />
    </v-list>

    <template #append>
      <div class="pa-2">
        <v-btn block color="error" prepend-icon="mdi-logout" @click="handleLogout">
          Cerrar Sesión
        </v-btn>
      </div>
    </template>
  </v-navigation-drawer>
</template>

<script lang="ts" setup>
  import { computed, ref } from 'vue'
  import NotificationBadge from '@/components/common/NotificationBadge.vue'
  import SharedFilesNotifications from '@/components/files/SharedFilesNotifications.vue'
  import { useAuth } from '@/composables/useAuth'

  const { user, userFullName, userEmail, isAuthenticated, logoutDirect } = useAuth()
  const drawer = ref(false)

  async function handleLogout () {
    await logoutDirect()
  }

  const displayName = computed(() => {
    return userFullName.value || user.value?.username || 'Usuario'
  })

  const displayEmail = computed(() => {
    return userEmail.value || user.value?.email || ''
  })

</script>
