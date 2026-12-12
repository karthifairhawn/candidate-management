import { createRouter, createWebHistory } from 'vue-router'
import { useAuth } from '../composables/useAuth'
import { isTokenExpired } from '../services/api'

const routes = [
  {
    path: '/login',
    name: 'login',
    meta: { guestOnly: true },
  },
  {
    path: '/signup',
    name: 'signup',
    meta: { guestOnly: true },
  },
  {
    path: '/',
    redirect: '/overview',
  },
  {
    path: '/overview',
    name: 'overview',
    meta: { requiresAuth: true, view: 'home', homeTab: 'overview' },
  },
  {
    path: '/candidates',
    name: 'candidates',
    meta: { requiresAuth: true, view: 'home', homeTab: 'candidates' },
  },
  {
    path: '/candidates/:id',
    name: 'candidate-detail',
    meta: { requiresAuth: true, view: 'home', homeTab: 'candidate-detail' },
  },
  {
    path: '/automation',
    name: 'automation',
    meta: { requiresAuth: true, view: 'home', homeTab: 'automation' },
  },
  {
    path: '/analytics',
    name: 'analytics',
    meta: { requiresAuth: true, view: 'home', homeTab: 'analytics' },
  },
  {
    path: '/settings',
    redirect: '/settings/users',
  },
  {
    path: '/settings/users',
    name: 'settings-users',
    meta: { requiresAuth: true, view: 'settings', settingsTab: 'users' },
  },
  {
    path: '/settings/organisation',
    name: 'settings-organisation',
    meta: { requiresAuth: true, view: 'settings', settingsTab: 'organisation' },
  },
  {
    path: '/settings/stages',
    name: 'settings-stages',
    meta: { requiresAuth: true, view: 'settings', settingsTab: 'stages' },
  },
  {
    path: '/profile',
    name: 'profile',
    meta: { requiresAuth: true, view: 'profile' },
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/overview',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const { state, isAuthenticated, logout } = useAuth()

  if (state.token && isTokenExpired(state.token)) {
    logout()
  }

  if (to.meta.requiresAuth && !isAuthenticated.value) {
    return { name: 'login' }
  }
  if (to.meta.guestOnly && isAuthenticated.value) {
    return { name: 'overview' }
  }
  return true
})

export default router
