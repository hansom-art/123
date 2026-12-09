import request from './request'

/**
 * 登录
 * @param {{ username: string, password: string }} data
 * @returns {Promise<{ token: string, realName: string, role: number }>}
 */
export function loginApi(data) {
  return request.post('/api/auth/login', data)
}

/**
 * 获取当前登录用户信息
 * @returns {Promise<{ id: number, username: string, realName: string, role: number }>}
 */
export function meApi() {
  return request.get('/api/auth/me')
}
