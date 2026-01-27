<template>
  <v-container class="fill-height">
    <v-row align="center" justify="center">
      <v-col cols="12" md="6" sm="10">
        <v-card class="elevation-12 rounded-lg">
          <!-- Header -->
          <v-card-title class="text-h4 font-weight-bold text-center pa-8 bg-primary">
            <div class="d-flex flex-column align-center">
              <v-icon color="white" size="60">
                mdi-account-plus-outline
              </v-icon>
              <span class="text-white mt-2">Únete a Nosotros</span>
            </div>
          </v-card-title>

          <v-card-text class="pa-8">
            <div class="text-center mb-6">
              <h2 class="text-h5 mb-2">
                Crear Cuenta
              </h2>
              <p class="text-body-2 text-grey">
                Completa el formulario para comenzar
              </p>
            </div>

            <v-form ref="formRef" @submit.prevent="handleRegister">
              <!-- First Name Field -->
              <v-text-field
                v-model="formData.firstName"
                autocomplete="given-name"
                :error-messages="fieldErrors.firstName"
                hint="Tu nombre"
                label="Nombre"
                persistent-hint
                prepend-inner-icon="mdi-account-outline"
                required
                :rules="[rules.required, rules.minName]"
                variant="outlined"
                @input="clearFieldError('firstName')"
              />

              <!-- Last Name Field -->
              <v-text-field
                v-model="formData.lastName"
                autocomplete="family-name"
                class="mt-4"
                :error-messages="fieldErrors.lastName"
                hint="Tu apellido"
                label="Apellido"
                persistent-hint
                prepend-inner-icon="mdi-account-outline"
                required
                :rules="[rules.required, rules.minName]"
                variant="outlined"
                @input="clearFieldError('lastName')"
              />

              <!-- Username Field -->
              <v-text-field
                v-model="formData.username"
                autocomplete="username"
                class="mt-4"
                :error-messages="fieldErrors.username"
                hint="Nombre de usuario único (mínimo 3 caracteres)"
                label="Nombre de Usuario"
                persistent-hint
                prepend-inner-icon="mdi-account-circle-outline"
                required
                :rules="[rules.required, rules.minUsername]"
                variant="outlined"
                @input="clearFieldError('username')"
              />

              <!-- Email Field -->
              <v-text-field
                v-model="formData.email"
                autocomplete="email"
                class="mt-4"
                :error-messages="fieldErrors.email"
                hint="Usaremos este email para tu cuenta"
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
                v-model="formData.password"
                :append-inner-icon="showPassword ? 'mdi-eye-off' : 'mdi-eye'"
                autocomplete="new-password"
                class="mt-4"
                :error-messages="fieldErrors.password"
                hint="Mínimo 8 caracteres, mayúscula, minúscula, número y símbolo"
                label="Contraseña"
                persistent-hint
                prepend-inner-icon="mdi-lock-outline"
                required
                :rules="[rules.required, rules.minLength, rules.strongPassword]"
                :type="showPassword ? 'text' : 'password'"
                variant="outlined"
                @click:append-inner="showPassword = !showPassword"
                @input="clearFieldError('password')"
              />

              <!-- Password Strength Indicator -->
              <div v-if="formData.password" class="mt-2 mb-4">
                <div class="d-flex align-center">
                  <span class="text-caption mr-2">Fortaleza:</span>
                  <v-progress-linear
                    :color="passwordStrength.color"
                    height="6"
                    :model-value="passwordStrength.value"
                    rounded
                  />
                  <span class="text-caption ml-2" :style="{ color: passwordStrength.color }">
                    {{ passwordStrength.text }}
                  </span>
                </div>
              </div>

              <!-- Confirm Password Field -->
              <v-text-field
                v-model="formData.confirmPassword"
                :append-inner-icon="showConfirmPassword ? 'mdi-eye-off' : 'mdi-eye'"
                autocomplete="new-password"
                class="mt-4"
                :error-messages="fieldErrors.confirmPassword"
                hint="Debe coincidir con la contraseña anterior"
                label="Confirmar Contraseña"
                persistent-hint
                prepend-inner-icon="mdi-lock-check-outline"
                required
                :rules="[rules.required, rules.passwordMatch]"
                :type="showConfirmPassword ? 'text' : 'password'"
                variant="outlined"
                @click:append-inner="showConfirmPassword = !showConfirmPassword"
                @input="clearFieldError('confirmPassword')"
              />

              <!-- Terms and Conditions -->
              <v-checkbox
                v-model="acceptTerms"
                class="mt-4"
                density="compact"
                hide-details
              >
                <template #label>
                  <span class="text-body-2">
                    Acepto los
                    <a class="text-primary" href="#" @click.prevent>Términos y Condiciones</a>
                    y la
                    <a class="text-primary" href="#" @click.prevent>Política de Privacidad</a>
                  </span>
                </template>
              </v-checkbox>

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
                  mdi-account-plus
                </v-icon>
                Crear Cuenta
              </v-btn>

              <!-- Password Requirements Info -->
              <v-card class="mt-4" elevation="0" variant="tonal">
                <v-card-text class="pa-3">
                  <div class="text-caption text-grey-darken-1">
                    <strong>Requisitos de contraseña:</strong>
                    <ul class="ml-4 mt-1">
                      <li :class="{ 'text-success': hasMinLength }">
                        <v-icon :color="hasMinLength ? 'success' : 'grey'" size="x-small">
                          {{ hasMinLength ? 'mdi-check-circle' : 'mdi-circle-outline' }}
                        </v-icon>
                        Mínimo 8 caracteres
                      </li>
                      <li :class="{ 'text-success': hasUpperCase }">
                        <v-icon :color="hasUpperCase ? 'success' : 'grey'" size="x-small">
                          {{ hasUpperCase ? 'mdi-check-circle' : 'mdi-circle-outline' }}
                        </v-icon>
                        Una letra mayúscula
                      </li>
                      <li :class="{ 'text-success': hasLowerCase }">
                        <v-icon :color="hasLowerCase ? 'success' : 'grey'" size="x-small">
                          {{ hasLowerCase ? 'mdi-check-circle' : 'mdi-circle-outline' }}
                        </v-icon>
                        Una letra minúscula
                      </li>
                      <li :class="{ 'text-success': hasNumber }">
                        <v-icon :color="hasNumber ? 'success' : 'grey'" size="x-small">
                          {{ hasNumber ? 'mdi-check-circle' : 'mdi-circle-outline' }}
                        </v-icon>
                        Un número
                      </li>
                      <li :class="{ 'text-success': hasSymbol }">
                        <v-icon :color="hasSymbol ? 'success' : 'grey'" size="x-small">
                          {{ hasSymbol ? 'mdi-check-circle' : 'mdi-circle-outline' }}
                        </v-icon>
                        Un símbolo (!@#$%^&*...)
                      </li>
                    </ul>
                  </div>
                </v-card-text>
              </v-card>
            </v-form>

            <!-- Divider -->
            <v-divider class="my-6" />

            <!-- Login Link -->
            <div class="text-center">
              <span class="text-body-2">¿Ya tienes una cuenta?</span>
              <v-btn
                class="ml-2"
                color="primary"
                size="small"
                to="/login"
                variant="text"
              >
                Iniciar Sesión
              </v-btn>
            </div>
          </v-card-text>
        </v-card>

        <!-- Additional Info -->
        <v-card class="mt-4 text-center" elevation="0" variant="text">
          <v-card-text class="text-caption text-grey">
            <v-icon class="mr-1" size="small">
              mdi-shield-check-outline
            </v-icon>
            Al registrarte, tus datos estarán protegidos y encriptados
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>
  </v-container>
</template>

<script lang="ts" setup>
  import type { RegisterData } from '@/types/auth.types'
  import { computed, ref } from 'vue'
  import { useRouter } from 'vue-router'
  import { useAuth } from '@/composables/useAuth'
  import { useNotifications } from '@/composables/useNotifications'

  const router = useRouter()
  const { register, loading, error } = useAuth()
  const { success, error: showError } = useNotifications()

  const formRef = ref()
  const showPassword = ref(false)
  const showConfirmPassword = ref(false)
  const acceptTerms = ref(false)

  const formData = ref<RegisterData>({
    username: '',
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    confirmPassword: '',
  })

  // Errores de validación por campo
  const fieldErrors = ref<Record<string, string[]>>({
    username: [],
    firstName: [],
    lastName: [],
    email: [],
    password: [],
    confirmPassword: [],
  })

  // Password requirements checks
  const hasMinLength = computed(() => formData.value.password.length >= 8)
  const hasUpperCase = computed(() => /[A-Z]/.test(formData.value.password))
  const hasLowerCase = computed(() => /[a-z]/.test(formData.value.password))
  const hasNumber = computed(() => /\d/.test(formData.value.password))
  const hasSymbol = computed(() => /[!@#$%^&*(),.?":{}|<>_\-+=[\]\\/'`~;]/.test(formData.value.password))

  // Password strength calculator
  const passwordStrength = computed(() => {
    const password = formData.value.password
    if (!password) return { value: 0, color: 'grey', text: '' }

    let strength = 0
    if (hasMinLength.value) strength += 20
    if (hasUpperCase.value) strength += 20
    if (hasLowerCase.value) strength += 20
    if (hasNumber.value) strength += 20
    if (hasSymbol.value) strength += 20

    if (strength <= 40) return { value: strength, color: 'error', text: 'Débil' }
    if (strength <= 60) return { value: strength, color: 'warning', text: 'Regular' }
    if (strength <= 80) return { value: strength, color: 'info', text: 'Buena' }
    return { value: strength, color: 'success', text: 'Fuerte' }
  })

  // Reglas de validación
  const rules = {
    required: (value: string) => !!value || 'Este campo es requerido',
    minName: (value: string) => {
      if (!value) return true
      return value.length >= 3 || 'El nombre debe tener al menos 3 caracteres'
    },
    minUsername: (value: string) => {
      if (!value) return true
      if (value.length < 3) return 'El nombre de usuario debe tener al menos 3 caracteres'
      if (value.length > 100) return 'El nombre de usuario no puede tener más de 100 caracteres'
      // Solo letras, números, guiones y guiones bajos
      const pattern = /^[a-zA-Z0-9_-]+$/
      return pattern.test(value) || 'El nombre de usuario solo puede contener letras, números, guiones y guiones bajos'
    },
    email: (value: string) => {
      if (!value) return true
      const pattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
      return pattern.test(value) || 'Email inválido'
    },
    minLength: (value: string) => {
      if (!value) return true
      return value.length >= 8 || 'Mínimo 8 caracteres'
    },
    strongPassword: (value: string) => {
      if (!value) return true
      const hasUpper = /[A-Z]/.test(value)
      const hasLower = /[a-z]/.test(value)
      const hasNumber = /\d/.test(value)
      const hasSymbol = /[!@#$%^&*(),.?":{}|<>_\-+=[\]\\/'`~;]/.test(value)
      return (hasUpper && hasLower && hasNumber && hasSymbol) || 'Debe contener mayúscula, minúscula, número y símbolo'
    },
    passwordMatch: (value: string) => {
      if (!value) return true
      return value === formData.value.password || 'Las contraseñas no coinciden'
    },
  }

  // Check if form is valid
  const isFormValid = computed(() => {
    return (
      formData.value.username
      && formData.value.firstName
      && formData.value.lastName
      && formData.value.email
      && formData.value.password
      && formData.value.confirmPassword
      && acceptTerms.value
    )
  })

  function clearFieldError (field: keyof typeof fieldErrors.value) {
    fieldErrors.value[field] = []
  }

  async function handleRegister () {
    // Limpiar errores
    fieldErrors.value = {
      username: [],
      firstName: [],
      lastName: [],
      email: [],
      password: [],
      confirmPassword: [],
    }

    // Validar formulario
    const { valid } = await formRef.value.validate()

    if (!valid) {
      return
    }

    if (!acceptTerms.value) {
      // No se puede asignar directamente a error.value porque es read-only del composable
      // El error se mostrará a través del catch si el backend lo retorna
      return
    }

    try {
      const result = await register(formData.value)

      // Si el registro fue exitoso, mostrar mensaje de éxito y redirigir al login
      if (result?.success) {
        success(
          `¡Registro exitoso! Tu cuenta ha sido creada. Por favor inicia sesión con tus credenciales.`,
          'Registro Completado',
        )

        // Redirigir al login después de un breve delay para que se vea el mensaje
        setTimeout(() => {
          router.push({
            path: '/login',
            query: {
              registered: 'true',
              email: formData.value.email,
            },
          })
        }, 1500)
      }
    } catch (error_: any) {
      // Extraer mensaje de error del backend
      let errorMessage = 'Error al registrar usuario'

      // Intentar extraer el mensaje de diferentes formatos posibles
      if (error_?.message) {
        errorMessage = error_.message
      } else if (error_?.response?.data?.message) {
        errorMessage = error_.response.data.message
      } else if (error_?.response?.data?.error) {
        errorMessage = error_.response.data.error
      } else if (typeof error_ === 'string') {
        errorMessage = error_
      }

      // Mostrar mensaje de error al usuario
      showError(errorMessage, 'Error en el Registro')

      // Manejar errores de validación del backend (errores por campo)
      if (error_?.errors || error_?.response?.data?.errors) {
        const errors = error_.errors || error_.response?.data?.errors
        for (const [field, messages] of Object.entries(errors)) {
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

ul {
  list-style: none;
  padding: 0;
}

ul li {
  margin-bottom: 4px;
  display: flex;
  align-items: center;
  gap: 4px;
}
</style>
