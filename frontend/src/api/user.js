import request from './request'

/** 下载学生名单导入模板（xlsx）；返回完整响应，data 为 Blob */
export function downloadStudentTemplate() {
  return request.get('/api/users/import-template', { responseType: 'blob' })
}

/** 导入学生名单；返回 { total, successCount, skippedCount, failedCount, skipped[], failed[] } */
export function importStudents(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/api/users/import', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

/** 管理员分页查询账号（role 默认 0 学生；role=2 查辅导员） */
export function pageStudents(params) {
  return request.get('/api/users', { params })
}

/** 学生转班 */
export function transferStudentClass(id, className) {
  return request.put(`/api/users/${id}/class`, { className })
}

/** 停用/启用学生：status 0 正常 1 停用 */
export function updateStudentStatus(id, status) {
  return request.put(`/api/users/${id}/status`, { status })
}

/** 删除无历史数据的学生 */
export function deleteStudent(id) {
  return request.delete(`/api/users/${id}`)
}

/** 重置学生/辅导员密码：newPassword 留空则重置为默认 123456（管理员/辅导员） */
export function resetUserPassword(id, newPassword) {
  return request.put(`/api/users/${id}/password`, { newPassword: newPassword || '' })
}

/** 按班级批量重置学生密码为默认 123456（管理员/辅导员） */
export function resetStudentsByClass(className) {
  return request.post('/api/users/password/reset-batch', { className })
}

/** 按班级批量停用/启用学生：status 0 正常 1 停用（仅管理员） */
export function batchUpdateStudentStatus(className, status) {
  return request.post('/api/users/status/batch', { className, status })
}

/** 解锁被登录失败锁定的账号（仅管理员） */
export function unlockUserAccount(id) {
  return request.put(`/api/users/${id}/unlock`)
}
