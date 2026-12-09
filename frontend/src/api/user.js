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
