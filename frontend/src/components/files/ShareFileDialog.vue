<template>
  <v-dialog v-model="dialog" max-width="600px" persistent>
    <v-card>
      <v-card-title class="d-flex align-center">
        <v-icon icon="mdi-share-variant" class="mr-2" />
        Compartir Archivo
      </v-card-title>

      <v-card-subtitle v-if="file">
        {{ file.name }}
      </v-card-subtitle>

      <v-divider />

      <v-card-text>
        <v-alert v-if="error" type="error" closable @click:close="error = null" class="mb-4">
          {{ error }}
        </v-alert>

        <v-alert v-if="success" type="success" closable @click:close="success = null" class="mb-4">
          {{ success }}
        </v-alert>

        <!-- Lista de usuarios -->
        <div class="mb-4">
          <v-label>Seleccionar destinatarios</v-label>
          
          <v-text-field
            v-model="searchQuery"
            prepend-inner-icon="mdi-magnify"
            placeholder="Buscar usuario..."
            variant="outlined"
            density="compact"
            clearable
            class="mt-2"
          />

          <v-list
            v-if="filteredUsers.length > 0"
            max-height="300"
            style="overflow-y: auto; border: 1px solid #e0e0e0; border-radius: 4px"
          >
            <v-list-item
              v-for="user in filteredUsers"
              :key="user.username"
              @click="toggleUser(user.username)"
            >
              <template #prepend>
                <v-checkbox-btn
                  :model-value="selectedUsers.includes(user.username)"
                  @click.stop="toggleUser(user.username)"
                />
              </template>

              <v-list-item-title>{{ user.firstName }} {{ user.lastName }}</v-list-item-title>
              <v-list-item-subtitle>@{{ user.username }} - {{ user.email }}</v-list-item-subtitle>
            </v-list-item>
          </v-list>

          <v-alert v-else type="info" variant="tonal" class="mt-2">
            No hay usuarios disponibles
          </v-alert>
        </div>

        <!-- Usuarios seleccionados -->
        <div v-if="selectedUsers.length > 0" class="mt-2">
          <v-label>Destinatarios seleccionados ({{ selectedUsers.length }})</v-label>
          <v-chip-group class="mt-2">
            <v-chip
              v-for="username in selectedUsers"
              :key="username"
              closable
              @click:close="removeUser(username)"
            >
              {{ username }}
            </v-chip>
          </v-chip-group>
        </div>
      </v-card-text>

      <v-divider />

      <v-card-actions>
        <v-spacer />
        <v-btn
          variant="text"
          :disabled="loading"
          @click="closeDialog"
        >
          Cancelar
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          :loading="loading"
          :disabled="selectedUsers.length === 0"
          @click="shareFile"
        >
          <v-icon icon="mdi-send" class="mr-2" />
          Compartir
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { FileInfo } from '@/types/file.types'
import { usersService, type AvailableUser } from '@/api/users.service'
import { filesWebSocketService } from '@/api/websocket/files-ws.service'
import { websocketService } from '@/services/websocket.service'

const props = defineProps<{
  modelValue: boolean
  file: FileInfo | null
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  'shared': [recipientUsernames: string[]]
}>()

// Estado
const loading = ref(false)
const error = ref<string | null>(null)
const success = ref<string | null>(null)
const availableUsers = ref<AvailableUser[]>([])
const selectedUsers = ref<string[]>([])
const searchQuery = ref('')

// Computed
const dialog = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value),
})

const filteredUsers = computed(() => {
  if (!searchQuery.value) return availableUsers.value

  const query = searchQuery.value.toLowerCase()
  return availableUsers.value.filter(user =>
    user.username.toLowerCase().includes(query) ||
    user.email.toLowerCase().includes(query) ||
    user.firstName.toLowerCase().includes(query) ||
    user.lastName.toLowerCase().includes(query)
  )
})

// Methods
function toggleUser(username: string) {
  const index = selectedUsers.value.indexOf(username)
  if (index > -1) {
    selectedUsers.value.splice(index, 1)
  } else {
    selectedUsers.value.push(username)
  }
}

function removeUser(username: string) {
  const index = selectedUsers.value.indexOf(username)
  if (index > -1) {
    selectedUsers.value.splice(index, 1)
  }
}

async function loadUsers() {
  try {
    loading.value = true
    error.value = null
    availableUsers.value = await usersService.getAvailableUsers()
  } catch (err: any) {
    error.value = err.message || 'Error cargando usuarios'
  } finally {
    loading.value = false
  }
}

async function shareFile() {
  if (!props.file || selectedUsers.value.length === 0) return

  // Verificar que WebSocket esté conectado
  if (!websocketService.isConnected()) {
    error.value = 'WebSocket no conectado. Por favor, recarga la página.'
    return
  }

  try {
    loading.value = true
    error.value = null
    success.value = null

    const response = await filesWebSocketService.shareFile(
      props.file.id,
      selectedUsers.value
    )

    success.value = `Archivo "${response.filename}" compartido con ${response.sharedWith.length} usuario(s)`

    emit('shared', response.sharedWith)

    // Cerrar el diálogo después de un momento
    setTimeout(() => {
      closeDialog()
    }, 1500)
  } catch (err: any) {
    error.value = err.message || 'Error compartiendo archivo'
  } finally {
    loading.value = false
  }
}

function closeDialog() {
  dialog.value = false
  // Reset state
  selectedUsers.value = []
  searchQuery.value = ''
  error.value = null
  success.value = null
}

// Watchers
watch(dialog, (isOpen) => {
  if (isOpen) {
    loadUsers()
  }
})
</script>
