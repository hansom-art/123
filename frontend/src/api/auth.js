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

/**
 * 本人修改密码
 * @param {{ oldPassword: string, newPassword: string }} data
 */
export function changePasswordApi(data) {
  return request.put('/api/auth/password', data)
}

/**
 * 获取登录图形验证码
 * @returns {Promise<{ captchaId: string, image: string }>} image 为 base64 data URL（SVG）
 */
export function getCaptchaApi() {
  return request.get('/api/auth/captcha')
}
