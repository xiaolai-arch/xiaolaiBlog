import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import axios from 'axios'
import { readStoredUser } from '@/utils/accountStorage'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref<any>(readStoredUser())

  const isLoggedIn = ref(!!token.value)
  const isAdmin = computed(() => user.value?.role === 'admin')

  function persist(t: string, u: any) {
    token.value = t
    user.value = u
    localStorage.setItem('token', t)
    localStorage.setItem('user', JSON.stringify(u))
    isLoggedIn.value = true
  }

  async function login(username: string, password: string) {
    const res = await axios.post('/api/v1/admin/auth/login', { username, password })
    if (res.data.code === 200) {
      persist(res.data.data.token, res.data.data.user)
      return true
    }
    return false
  }

  async function logout() {
    const currentToken = token.value
    const request = currentToken ? axios.post('/api/v1/admin/auth/logout', {}, {
      headers: { Authorization: `Bearer ${currentToken}` },
    }).catch(() => {}) : Promise.resolve()
    token.value = ''
    user.value = null
    isLoggedIn.value = false
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    await request
  }

  return { token, user, isLoggedIn, isAdmin, login, logout }
})
