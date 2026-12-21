import axios from 'axios'

const request = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  (res) => {
    const d = res.data
    if (d && d.code !== undefined && d.code !== 200) {
      return Promise.reject(new Error(d.message || '请求失败'))
    }
    return res.data?.data !== undefined ? res.data.data : res.data
  },
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      window.location.href = '/#/login'
    }
    return Promise.reject(err.response?.data?.message || err.message || '网络错误')
  }
)

export default request
