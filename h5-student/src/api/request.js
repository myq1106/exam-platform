// 统一请求封装：基于 uni.request 的 Promise 封装，处理 Result 包装与 token
// 开发环境通过 /api 前缀代理到后端（见 manifest.json h5.devServer.proxy）

const BASE_URL = '/api'

function request(options) {
  return new Promise((resolve, reject) => {
    const token = uni.getStorageSync('token')
    uni.request({
      url: BASE_URL + options.url,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: 'Bearer ' + token } : {}),
        ...(options.header || {})
      },
      success: (res) => {
        const body = res.data
        // HTTP 401：未认证 / token 失效（JwtAuthenticationEntryPoint）
        if (res.statusCode === 401) {
          uni.removeStorageSync('token')
          uni.removeStorageSync('user')
          uni.reLaunch({ url: '/pages/login/login' })
          reject(new Error((body && body.message) || '登录已过期，请重新登录'))
          return
        }
        // 业务成功
        if (res.statusCode === 200 && body && body.code === 200) {
          resolve(body.data)
          return
        }
        // 其他业务错误（含登录失败 code=401 但 HTTP 200，如用户名/密码错误）
        reject(new Error((body && body.message) || `请求失败(${res.statusCode})`))
      },
      fail: (err) => {
        reject(new Error(err.errMsg || '网络异常，请稍后重试'))
      }
    })
  })
}

export const get = (url, params) => request({ url, method: 'GET', data: params })
export const post = (url, data) => request({ url, method: 'POST', data })
export const put = (url, data) => request({ url, method: 'PUT', data })
export const del = (url) => request({ url, method: 'DELETE' })

export default request
