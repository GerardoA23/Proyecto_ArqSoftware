/**
 * Validation Utilities
 *
 * Utilidades para validación de formularios
 */

export const validationRules = {
  /**
   * Campo requerido
   */
  required: (message = 'Este campo es requerido') => {
    return (value: any) => !!value || message
  },

  /**
   * Email válido
   */
  email: (message = 'Email inválido') => {
    return (value: string) => {
      if (!value) {
        return true
      }
      const pattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
      return pattern.test(value) || message
    }
  },

  /**
   * Longitud mínima
   */
  minLength: (min: number, message?: string) => {
    return (value: string) => {
      if (!value) {
        return true
      }
      return value.length >= min || message || `Mínimo ${min} caracteres`
    }
  },

  /**
   * Longitud máxima
   */
  maxLength: (max: number, message?: string) => {
    return (value: string) => {
      if (!value) {
        return true
      }
      return value.length <= max || message || `Máximo ${max} caracteres`
    }
  },

  /**
   * Valor numérico
   */
  numeric: (message = 'Debe ser un número') => {
    return (value: string) => {
      if (!value) {
        return true
      }
      return !Number.isNaN(Number(value)) || message
    }
  },

  /**
   * Valor mínimo
   */
  min: (min: number, message?: string) => {
    return (value: number) => {
      if (!value) {
        return true
      }
      return value >= min || message || `Mínimo ${min}`
    }
  },

  /**
   * Valor máximo
   */
  max: (max: number, message?: string) => {
    return (value: number) => {
      if (!value) {
        return true
      }
      return value <= max || message || `Máximo ${max}`
    }
  },

  /**
   * Contraseña fuerte
   */
  strongPassword: (message = 'Contraseña debe tener al menos 8 caracteres, una mayúscula, una minúscula y un número') => {
    return (value: string) => {
      if (!value) {
        return true
      }
      const pattern = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/
      return pattern.test(value) || message
    }
  },

  /**
   * Coincidencia de contraseñas
   */
  passwordMatch: (password: string, message = 'Las contraseñas no coinciden') => {
    return (value: string) => {
      return value === password || message
    }
  },

  /**
   * URL válida
   */
  url: (message = 'URL inválida') => {
    return (value: string) => {
      if (!value) {
        return true
      }
      try {
        new URL(value)
        return true
      } catch {
        return message
      }
    }
  },

  /**
   * Teléfono válido (formato básico)
   */
  phone: (message = 'Teléfono inválido') => {
    return (value: string) => {
      if (!value) {
        return true
      }
      const pattern = /^[+]?[(]?[0-9]{1,4}[)]?[-\s.]?[(]?[0-9]{1,4}[)]?[-\s.]?[0-9]{1,9}$/
      return pattern.test(value) || message
    }
  },
}

/**
 * Validar email
 */
export function isValidEmail (email: string): boolean {
  const pattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  return pattern.test(email)
}

/**
 * Validar contraseña fuerte
 */
export function isStrongPassword (password: string): boolean {
  // Al menos 8 caracteres, una mayúscula, una minúscula y un número
  const pattern = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/
  return pattern.test(password)
}

/**
 * Validar URL
 */
export function isValidUrl (url: string): boolean {
  try {
    new URL(url)
    return true
  } catch {
    return false
  }
}
