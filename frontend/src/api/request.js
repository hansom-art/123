import axios from 'axios'

// 后端地址：开发/生产用 VITE_API_BASE_URL 覆盖，本地默认 8080
// 手机真机访问时 window.location.hostname 是电脑局域网 IP，若仍沿用 localhost:8080 会指向手机自己，需自动切换到当前主机名
function resolveBaseURL() {
  const configured = (import.meta.env.VITE_API_BASE_URL || '').trim()
  const fallback = configured || 'http://localhost:8080'
  if (typeof window === 'undefined') return fallback
  const hostname = window.location.hostname
  const isLoopback = hostname === 'localhost' || hostname === '127.0.0.1'
  const isLocalDefault = !configured ||
    configured === 'http://localhost:8080' ||
    configured === 'http://127.0.0.1:8080'
  if (!isLoopback && isLocalDefault) {
    return `${window.location.protocol}//${hostname}:8080`
  }
  return fallback
}

const request = axios.create({
  baseURL: resolveBaseURL(),
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json;charset=utf-8'
  }
})

// 请求拦截器：自动带上 token
request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：统一拆包 + 401 自动跳登录
request.interceptors.response.use(
  (response) => {
    // 文件下载：保留完整响应（data 为 Blob，需要 headers）
    if (response.config && response.config.responseType === 'blob') {
      return response
    }
    const res = response.data
    // 后端约定：code === 0 才是成功
    if (res && res.code !== 0) {
      return Promise.reject(new Error(res.msg || '请求失败'))
    }
    // 直接把 data 返回给业务代码
    return res ? res.data : null
  },
  (error) => {
    // 网络异常（后端未启动 / 断网）：不暴露底层英文 message
    if (!error.response) {
      return Promise.reject(new Error('网络异常，请检查后端服务是否启动'))
    }

    const status = error.response.status

    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      if (window.location.pathname !== '/login') {
        window.location.replace('/login')
      }
      return Promise.reject(new Error('登录已失效，请重新登录'))
    }

    if (status >= 500) {
      return Promise.reject(new Error('服务暂时不可用，请稍后重试'))
    }

    const data = error.response.data
    // 下载接口出错时后端返回的是 JSON，但前端按 Blob 接收，这里解析出提示
    if (data instanceof Blob) {
      return data.text().then((text) => {
        let msg = '下载失败，请稍后重试'
        try {
          const json = JSON.parse(text)
          if (json && json.msg) msg = json.msg
        } catch (e) {
          // 非 JSON，沿用默认提示
        }
        return Promise.reject(new Error(msg))
      })
    }

    const rawMsg = data && typeof data.msg === 'string' ? data.msg : ''
    if (status === 403 && rawMsg === '首次登录请先修改初始密码') {
      // 强制改密期间残留的业务请求静默处理，避免打断改密弹窗
      const silentError = new Error(rawMsg)
      silentError.silent = true
      return Promise.reject(silentError)
    }
    const msg = rawMsg || (status === 404 ? '请求的资源不存在' : '请求失败，请稍后重试')
    return Promise.reject(new Error(msg))
  }
)

export default request
