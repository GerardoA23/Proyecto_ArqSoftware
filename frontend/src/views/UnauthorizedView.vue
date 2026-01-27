<template>
  <v-container class="fill-height">
    <v-row align="center" justify="center">
      <v-col class="text-center" cols="12" md="6">
        <v-icon color="error" size="120">
          mdi-lock-alert
        </v-icon>

        <h1 class="text-h3 font-weight-bold mt-6 mb-4">
          Acceso No Autorizado
        </h1>

        <p class="text-h6 text-grey mb-8">
          No tienes permisos para acceder a esta página
        </p>

        <v-card class="mx-auto mb-8" elevation="0" max-width="400">
          <v-card-text>
            <v-list density="compact">
              <v-list-item>
                <template #prepend>
                  <v-icon color="info">
                    mdi-information
                  </v-icon>
                </template>
                <v-list-item-title>
                  Verifica tus permisos
                </v-list-item-title>
              </v-list-item>

              <v-list-item>
                <template #prepend>
                  <v-icon color="info">
                    mdi-account-key
                  </v-icon>
                </template>
                <v-list-item-title>
                  Contacta al administrador si necesitas acceso
                </v-list-item-title>
              </v-list-item>
            </v-list>
          </v-card-text>
        </v-card>

        <div class="d-flex gap-4 justify-center">
          <v-btn color="primary" prepend-icon="mdi-home" size="large" to="/">
            Ir al Inicio
          </v-btn>

          <v-btn
            v-if="isAuthenticated"
            color="primary"
            prepend-icon="mdi-view-dashboard"
            size="large"
            to="/dashboard"
            variant="outlined"
          >
            Dashboard
          </v-btn>

          <v-btn
            v-else
            color="primary"
            prepend-icon="mdi-login"
            size="large"
            to="/login"
            variant="outlined"
          >
            Iniciar Sesión
          </v-btn>
        </div>
      </v-col>
    </v-row>
  </v-container>
</template>

<script lang="ts" setup>
  import { useAuth } from '@/composables/useAuth'

  const { isAuthenticated } = useAuth()
</script>
