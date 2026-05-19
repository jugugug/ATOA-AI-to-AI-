import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { User } from '@/types'
import { login as loginApi, register as registerApi, type LoginParams, type RegisterParams, type AuthData } from '@/api/auth'
import { get } from '@/utils/http'

const USER_STORAGE_KEY = 'atoa_user'

function loadStoredUser(): User | null {
  try {
    const raw = localStorage.getItem(USER_STORAGE_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const user = ref<User | null>(loadStoredUser())
  const accessToken = ref<string>(localStorage.getItem('access_token') || '')
  const refreshToken = ref<string>(localStorage.getItem('refresh_token') || '')

  const isLoggedIn = computed(() => !!accessToken.value && !!user.value)
  const isSeeker = computed(() => user.value?.role === 'SEEKER')
  const isRecruiter = computed(() => user.value?.role === 'RECRUITER')

  function setAuth(data: AuthData) {
    accessToken.value = data.accessToken
    refreshToken.value = data.refreshToken
    user.value = data.user
    localStorage.setItem('access_token', data.accessToken)
    localStorage.setItem('refresh_token', data.refreshToken)
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(data.user))
  }

  function clearAuth() {
    accessToken.value = ''
    refreshToken.value = ''
    user.value = null
    localStorage.removeItem('access_token')
    localStorage.removeItem('refresh_token')
    localStorage.removeItem(USER_STORAGE_KEY)
  }

  async function login(params: LoginParams) {
    const data = await loginApi(params)
    setAuth(data)
    return data
  }

  async function register(params: RegisterParams) {
    const data = await registerApi(params)
    setAuth(data)
    return data
  }

  async function fetchCurrentUser() {
    try {
      const userData = await get<User>('/auth/me')
      user.value = userData
      localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(userData))
    } catch {
      clearAuth()
    }
  }

  function logout() {
    clearAuth()
    window.location.href = '/login'
  }

  return {
    user,
    accessToken,
    refreshToken,
    isLoggedIn,
    isSeeker,
    isRecruiter,
    login,
    register,
    logout,
    setAuth,
    clearAuth,
    fetchCurrentUser,
  }
})
