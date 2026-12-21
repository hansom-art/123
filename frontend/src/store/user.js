import { defineStore } from 'pinia'
import { loginApi, meApi } from '@/api/auth'
import { ROLE_TEXT } from '@/utils/dict'

const TOKEN_KEY = 'token'
const USER_KEY = 'userInfo'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    userInfo: readUser()
  }),

  getters: {
    realName: (state) => (state.userInfo ? state.userInfo.realName : ''),
    role: (state) => (state.userInfo ? state.userInfo.role : null),
    className: (state) => (state.userInfo ? state.userInfo.className : ''),
    /** 首次登录或密码被重置后需要强制改密 */
    mustChangePassword: (state) => !!(state.userInfo && state.userInfo.mustChangePassword),
    /** 辅导员所属系 */
    departmentId: (state) => (state.userInfo ? state.userInfo.departmentId ?? null : null),
    departmentName: (state) => (state.userInfo ? state.userInfo.departmentName ?? '' : ''),
    roleText: (state) => {
      if (!state.userInfo) return ''
      return ROLE_TEXT[state.userInfo.role] || '未知角色'
    }
  },

  actions: {
    /** 登录：成功后把 token 存 localStorage */
    async login(form) {
      const data = await loginApi(form)
      this.token = data.token
      this.userInfo = {
        realName: data.realName,
        role: data.role,
        mustChangePassword: !!data.mustChangePassword
      }
      localStorage.setItem(TOKEN_KEY, data.token)
      localStorage.setItem(USER_KEY, JSON.stringify(this.userInfo))
      // 登录响应只有 token/姓名/角色，立即拉一次 /me 补全班级与系信息
      await this.fetchCurrentUser()
      return data
    },

    /** 进入页面时拉一次当前用户，验证 token 是否还有效 */
    async fetchCurrentUser() {
      const data = await meApi()
      this.userInfo = {
        id: data.id,
        username: data.username,
        realName: data.realName,
        role: data.role,
        studentNo: data.studentNo,
        className: data.className,
        departmentId: data.departmentId ?? null,
        departmentName: data.departmentName ?? '',
        mustChangePassword: !!data.mustChangePassword
      }
      localStorage.setItem(USER_KEY, JSON.stringify(this.userInfo))
      return this.userInfo
    },

    /** 退出登录 */
    logout() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    }
  }
})
