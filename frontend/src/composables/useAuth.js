import { reactive, computed } from 'vue'
import { apiRequest, getToken, setToken } from '../services/api'

const USER_KEY = 'cm_auth_user'
const ORG_KEY = 'cm_auth_org'

function loadJson(key) {
  try {
    const raw = localStorage.getItem(key)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

const state = reactive({
  token: getToken(),
  user: loadJson(USER_KEY),
  organisation: loadJson(ORG_KEY),
})

function persistSession(authResponse) {
  state.token = authResponse.token
  state.user = authResponse.user
  state.organisation = authResponse.organisation
  setToken(authResponse.token)
  localStorage.setItem(USER_KEY, JSON.stringify(authResponse.user))
  localStorage.setItem(ORG_KEY, JSON.stringify(authResponse.organisation))
}

function updateUserState(user) {
  state.user = user
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

function updateOrganisationState(organisation) {
  state.organisation = organisation
  localStorage.setItem(ORG_KEY, JSON.stringify(organisation))
}

export function useAuth() {
  const isAuthenticated = computed(() => Boolean(state.token && state.user && state.organisation))

  async function signup(payload) {
    const data = await apiRequest('/auth/signup', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
    persistSession(data)
    return data
  }

  async function login(payload) {
    const data = await apiRequest('/auth/login', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
    persistSession(data)
    return data
  }

  async function setInitialPassword(payload) {
    const data = await apiRequest('/auth/set-password', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
    persistSession(data)
    return data
  }

  function logout() {
    state.token = null
    state.user = null
    state.organisation = null
    setToken(null)
    localStorage.removeItem(USER_KEY)
    localStorage.removeItem(ORG_KEY)
  }

  return {
    state,
    isAuthenticated,
    signup,
    login,
    setInitialPassword,
    logout,
    updateUserState,
    updateOrganisationState,
  }
}
