<template>
  <v-container class="fill-height">
    <v-row align="center" justify="center">
      <v-col cols="12" md="5" sm="8">
        <v-card class="elevation-12 rounded-lg">
          <!-- Header -->
          <v-card-title class="text-h4 font-weight-bold text-center pa-8 bg-primary">
            <div class="d-flex flex-column align-center">
              <v-icon color="white" size="60">
                mdi-lock-outline
              </v-icon>
              <span class="text-white mt-2">Bienvenido</span>
            </div>
          </v-card-title>

          <v-card-text class="pa-8">
            <div class="text-center mb-6">
              <h2 class="text-h5 mb-2">
                Iniciar Sesión
              </h2>
              <p class="text-body-2 text-grey">
                Ingresa tus credenciales para continuar
              </p>
            </div>

            <v-form ref="formRef" @submit.prevent="handleLogin">
              <!-- Email Field -->
              <v-text-field
                v-model="credentials.email"
                autocomplete="email"
                :error-messages="fieldErrors.email"
                label="Correo Electrónico"
                persistent-hint
                prepend-inner-icon="mdi-email-outline"
                required
                :rules="[rules.required, rules.email]"
                type="email"
                variant="outlined"
                @input="clearFieldError('email')"
              />

              <!-- Password Field -->
              <v-text-field
                v-model="credentials.password"
                :append-inner-icon="showPassword ? 'mdi-eye-off' : 'mdi-eye'"
                autocomplete="current-password"
                class="mt-4"
                :error-messages="fieldErrors.password"
                label="Contraseña"
                persistent-hint
                prepend-inner-icon="mdi-lock-outline"
                required
                :rules="[rules.required]"
                :type="showPassword ? 'text' : 'password'"
                variant="outlined"
                @click:append-inner="showPassword = !showPassword"
                @input="clearFieldError('password')"
              />

              <!-- Remember me y Forgot password -->
              <div class="d-flex justify-space-between align-center mt-2">
                <v-checkbox
                  v-model="rememberMe"
                  density="compact"
                  hide-details
                  label="Recordarme"
                />
                <v-btn
                  class="text-caption"
                  color="primary"
                  size="small"
                  variant="text"
                >
                  ¿Olvidaste tu contraseña?
                </v-btn>
              </div>

              <!-- Error Alert -->
              <v-alert
                v-if="error"
                class="mt-4"
                closable
                density="compact"
                type="error"
                @click:close="error = null"
              >
                {{ error }}
              </v-alert>

              <!-- Submit Button -->
              <v-btn
                block
                class="mt-6 text-none"
                color="primary"
                :disabled="!isFormValid"
                :loading="loading"
                size="x-large"
                type="submit"
                variant="elevated"
              >
                <v-icon class="mr-2">
                  mdi-login
                </v-icon>
                Iniciar Sesión
              </v-btn>
            </v-form>

            <!-- Divider -->
            <v-divider class="my-6" />

            <!-- Register Link -->
            <div class="text-center">
              <span class="text-body-2">¿No tienes una cuenta?</span>
              <v-btn
                class="ml-2"
                color="primary"
                size="small"
                to="/register"
                variant="text"
              >
                Regístrate aquí
              </v-btn>
            </div>
          </v-card-text>
        </v-card>

        <!-- Additional Info -->
        <v-card class="mt-4 text-center" elevation="0" variant="text">
          <v-card-text class="text-caption text-grey">
            <v-icon class="mr-1" size="small">
              mdi-shield-lock-outline
            </v-icon>
            Tus datos están protegidos con encriptación de nivel empresarial
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>
  </v-container>
</template>

<script lang="ts" setup>
  import type { LoginCredentials } from '@/types/auth.types'
  import { computed, nextTick, ref } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import { useAuth } from '@/composables/useAuth'
  import { useNotifications } from '@/composables/useNotifications'
  import { useAuthStore } from '@/stores/auth.store'

  const route = useRoute()
  const router = useRouter()
  const authStore = useAuthStore()
  const { loginWithCredentials, loading, error: authError } = useAuth()
  const { success, error: showError } = useNotifications()

  const formRef = ref()
  const showPassword = ref(false)
  const rememberMe = ref(false)
  const error = ref<string | null>(null)

  const credentials = ref<LoginCredentials>({
    email: '',
    password: '',
  })

  const fieldErrors = ref<Record<string, string[]>>({
    email: [],
    password: [],
  })

  // Validation Rules
  const rules = {
    required: (value: string) => !!value || 'Este campo es requerido',
    email: (value: string) => {
      if (!value) return true
      const pattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
      return pattern.test(value) || 'Email inválido'
    },
  }

  // Check if form is valid
  const isFormValid = computed(() => {
    return credentials.value.email && credentials.value.password
  })

  function clearFieldError (field: keyof typeof fieldErrors.value) {
    fieldErrors.value[field] = []
  }

  async function handleLogin () {
    // Clear previous errors
    fieldErrors.value = {
      email: [],
      password: [],
    }
    error.value = null

    await nextTick()

    // Validate form
    if (!formRef.value) {
      if (!credentials.value.email || !credentials.value.password) {
        error.value = 'Por favor completa todos los campos'
        return
      }
    } else {
      const { valid } = await formRef.value.validate()
      if (!valid) {
        return
      }
    }

    try {
      // Get redirect from query or default to dashboard
      const redirectPath = (route.query.redirect as string) || '/dashboard'

      // Login con credenciales
      const result = await loginWithCredentials(credentials.value, redirectPath)

      if (result?.success) {
        // Mostrar mensaje de éxito
        success(
          `¡Bienvenido! Has iniciado sesión exitosamente.`,
          'Inicio de Sesión Exitoso',
        )

        await router.push(result.redirectPath || '/dashboard')
      }
    } catch (error_: any) {
      console.error('Error en login:', error_)

      // Mostrar error del store o mensaje genérico
      const errorMessage = authError.value || error_?.message || 'Usuario o contraseña incorrectos'
      error.value = errorMessage
      showError(errorMessage, 'Error de Inicio de Sesión')

      // Handle field-specific errors from backend
      if (error_?.errors) {
        for (const [field, messages] of Object.entries(error_.errors)) {
          if (field in fieldErrors.value) {
            fieldErrors.value[field as keyof typeof fieldErrors.value] = messages as string[]
          }
        }
      }
    }
  }
</script>

<style scoped>
.bg-primary {
  background: linear-gradient(135deg, rgb(var(--v-theme-primary)) 0%, rgb(var(--v-theme-primary-darken-1)) 100%);
}

.v-card {
  transition: transform 0.3s ease;
}

.v-card:hover {
  transform: translateY(-2px);
}
</style>
