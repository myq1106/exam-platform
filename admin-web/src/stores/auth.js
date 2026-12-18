import { defineStore } from 'pinia'
import { loginApi, loginByCodeApi } from '@/api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    user: JSON.parse(localStorage.getItem('user') || 'null')
  }),
  getters: {
    isLogin: (state) => !!state.token,
    isAdmin: (state) => (state.user?.roles || []).includes('ADMIN'),
    isTeacher: (state) => (state.user?.roles || []).includes('TEACHER'),
    isStudent: (state) => (state.user?.roles || []).includes('STUDENT')
  },
  actions: {
    applySession(data) {
      this.token = data.token
      this.user = data.user
      localStorage.setItem('token', data.token)
      localStorage.setItem('user', JSON.stringify(data.user))
    },
    setUser(user) {
      this.user = user
      localStorage.setItem('user', JSON.stringify(user))
    },
    async login(payload) {
      const data = await loginApi(payload)
      this.applySession(data)
      return data
    },
    async loginByCode(payload) {
      const data = await loginByCodeApi(payload)
      this.applySession(data)
      return data
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }
})
