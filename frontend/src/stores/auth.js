import { computed, reactive } from 'vue'
import http, { TOKEN_KEY, USER_KEY } from '@/api/http'

function readStoredUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

const state = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: readStoredUser(),
  loaded: false
})

if (typeof window !== 'undefined') {
  window.addEventListener('auth-expired', () => {
    state.token = ''
    state.user = null
    state.loaded = false
  })
}

function applySession(token, user) {
  state.token = token
  state.user = user
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function useAuth() {
  const isAuthenticated = computed(() => Boolean(state.token))
  const role = computed(() => state.user?.role || '')
  const displayName = computed(() => state.user?.fullName || state.user?.username || 'Account')

  async function login(form) {
    const data = await http.post('/auth/login', form)
    applySession(data.token, data.user)
    state.loaded = true
    return data.user
  }

  async function refreshUser() {
    if (!state.token) return null
    const user = await http.get('/auth/me')
    state.user = user
    state.loaded = true
    localStorage.setItem(USER_KEY, JSON.stringify(user))
    return user
  }

  function logout() {
    state.token = ''
    state.user = null
    state.loaded = false
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return {
    state,
    isAuthenticated,
    role,
    displayName,
    login,
    refreshUser,
    logout
  }
}
