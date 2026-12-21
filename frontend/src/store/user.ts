import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { UserInfo } from '@/api/auth'
import { getMe } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const user = ref<UserInfo | null>(null)
  const token = ref(localStorage.getItem('token') || '')

  function setToken(t: string) {
    token.value = t
    localStorage.setItem('token', t)
  }

  function setUser(u: UserInfo) {
    user.value = u
    localStorage.setItem('user', JSON.stringify(u))
  }

  async function fetchUser() {
    if (!token.value) return
    const u = await getMe()
    setUser(u as UserInfo)
  }

  function logout() {
    user.value = null
    token.value = ''
    localStorage.removeItem('token')
    localStorage.removeItem('user')
  }

  function hasRole(role: string) {
    return user.value?.roles?.includes(role) ?? false
  }

  return { user, token, setToken, setUser, fetchUser, logout, hasRole }
})
