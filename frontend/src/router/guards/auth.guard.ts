/**
 * Authentication Route Guard con Keycloak
 */

import type { NavigationGuardNext, RouteLocationNormalized } from 'vue-router'
import { useAuthStore } from '@/stores/auth.store'

export async function authGuard (
  to: RouteLocationNormalized,
  from: RouteLocationNormalized,
  next: NavigationGuardNext,
) {
  const authStore = useAuthStore()

  const requiresAuth = to.meta.requiresAuth ?? false
  const requiredRoles = (to.meta.roles as string[]) ?? []

  if (!requiresAuth) {
    next()
    return
  }

  // Si ya está autenticado, continuar
  if (authStore.isAuthenticated) {
    if (requiredRoles.length > 0) {
      const hasRequiredRole = requiredRoles.some(role => authStore.checkRole(role))

      if (!hasRequiredRole) {
        next({
          path: '/unauthorized',
          query: { message: 'No tienes permisos para acceder a esta página' },
        })
        return
      }
    }

    next()
    return
  }

  if (!authStore.initialized && !authStore.initializing) {
    try {
      await authStore.initialize()

      if (authStore.isAuthenticated) {
        // Verificar roles si son requeridos
        if (requiredRoles.length > 0) {
          const hasRequiredRole = requiredRoles.some(role => authStore.checkRole(role))

          if (!hasRequiredRole) {
            next({
              path: '/unauthorized',
              query: { message: 'No tienes permisos para acceder a esta página' },
            })
            return
          }
        }

        next()
        return
      }
    } catch (error) {
      console.error('Error initializing Keycloak:', error)
      // Si falla Keycloak, redirigir al login del frontend
      next({
        path: '/login',
        query: { redirect: to.fullPath },
      })
      return
    }
  }

  next({
    path: '/login',
    query: { redirect: to.fullPath },
  })
}
