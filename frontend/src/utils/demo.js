export const DEMO_PASSWORD = '123456'

export const DEMO_ACCOUNTS = [
  { role: '学生', username: '2224012101' },
  { role: '辅导员', username: 'teacher01' },
  { role: '管理员', username: 'admin01' }
]

const CHANGED_KEY = 'demo_password_changed'

function readChanged() {
  try {
    const list = JSON.parse(localStorage.getItem(CHANGED_KEY) || '[]')
    return Array.isArray(list) ? list : []
  } catch (e) {
    return []
  }
}

export function isDemoPasswordChanged(username) {
  return readChanged().includes(username)
}

/** 记录演示账号是否已不再使用默认密码；changed=false 时清除标记 */
export function setDemoPasswordChanged(username, changed) {
  if (!DEMO_ACCOUNTS.some((item) => item.username === username)) return
  const list = readChanged().filter((item) => item !== username)
  if (changed) {
    list.push(username)
  }
  if (list.length) {
    localStorage.setItem(CHANGED_KEY, JSON.stringify(list))
  } else {
    localStorage.removeItem(CHANGED_KEY)
  }
}
