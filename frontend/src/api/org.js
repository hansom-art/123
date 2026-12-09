import request from './request'

/** 系列表（登录可读） */
export function listDepartments() {
  return request.get('/api/org/departments')
}

/** 新增系（管理员） */
export function createDepartment(data) {
  return request.post('/api/org/departments', data)
}

/** 系改名（管理员） */
export function renameDepartment(id, data) {
  return request.put(`/api/org/departments/${id}`, data)
}

/** 删除空系（管理员：无班级、无名额、无辅导员） */
export function deleteDepartment(id) {
  return request.delete(`/api/org/departments/${id}`)
}

/** 班级列表（登录可读，可按系过滤） */
export function listClasses(params) {
  return request.get('/api/org/classes', { params })
}

/** 新增班级（管理员） */
export function createClass(data) {
  return request.post('/api/org/classes', data)
}

/** 修改班级名称/归属系（管理员） */
export function updateClass(id, data) {
  return request.put(`/api/org/classes/${id}`, data)
}

/** 删除空班级（管理员：班内无学生） */
export function deleteClass(id) {
  return request.delete(`/api/org/classes/${id}`)
}
