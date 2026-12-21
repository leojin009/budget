import axios from 'axios'

const exportClient = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

exportClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

exportClient.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      window.location.href = '/#/login'
    }
    return Promise.reject(err)
  }
)

export function downloadExport(path: string, params: Record<string, any>, filename: string) {
  return exportClient.get(path, { params, responseType: 'blob' }).then((res) => {
    const contentType = res.headers['content-type'] || ''
    if (contentType.includes('application/json')) {
      return Promise.reject(new Error('导出失败'))
    }
    const url = URL.createObjectURL(res.data as Blob)
    const a = document.createElement('a')
    a.href = url
    a.download = filename
    a.click()
    URL.revokeObjectURL(url)
  })
}

/** GET 下载导入模板（xlsx） */
export function downloadImportTemplate(path: string, filename: string) {
  return exportClient.get(path, { responseType: 'blob' }).then((res) => {
    const contentType = res.headers['content-type'] || ''
    if (contentType.includes('application/json')) {
      return Promise.reject(new Error('下载失败'))
    }
    const url = URL.createObjectURL(res.data as Blob)
    const a = document.createElement('a')
    a.href = url
    a.download = filename
    a.click()
    URL.revokeObjectURL(url)
  })
}
