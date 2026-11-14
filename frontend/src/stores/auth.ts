import { readonly, ref } from 'vue'
import { fetchMe, login as apiLogin, logout as apiLogout, type UserView } from '../api/auth'

const user = ref<UserView | null>(null)
const loaded = ref(false)

async function loadMe(force = false): Promise<UserView | null> {
  if (loaded.value && !force) {
    return user.value
  }
  try {
    user.value = await fetchMe()
  } catch {
    user.value = null
  } finally {
    loaded.value = true
  }
  return user.value
}

async function login(username: string, password: string): Promise<UserView> {
  const view = await apiLogin(username, password)
  user.value = view
  loaded.value = true
  return view
}

async function logout(): Promise<void> {
  try {
    await apiLogout()
  } finally {
    user.value = null
    loaded.value = true
  }
}

function clear(): void {
  user.value = null
  loaded.value = true
}

export function useAuth() {
  return {
    user: readonly(user),
    isAdmin: () => user.value?.role === 'ADMIN',
    loadMe,
    login,
    logout,
    clear,
  }
}
