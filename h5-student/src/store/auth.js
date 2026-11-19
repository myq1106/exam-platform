import { reactive } from 'vue'

// 轻量登录态（免引入 pinia，token/user 持久化到本地存储）
const auth = reactive({
  token: uni.getStorageSync('token') || '',
  user: uni.getStorageSync('user') || null,
  get isLogin() {
    return !!this.token
  },
  get isStudent() {
    return (this.user && this.user.roles ? this.user.roles : []).includes('STUDENT')
  },
  setLogin(token, user) {
    this.token = token
    this.user = user
    uni.setStorageSync('token', token)
    uni.setStorageSync('user', user)
  },
  logout() {
    this.token = ''
    this.user = null
    uni.removeStorageSync('token')
    uni.removeStorageSync('user')
  }
})

export function useAuth() {
  return auth
}
