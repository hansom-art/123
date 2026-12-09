import request from './request'

/**
 * 项目列表，可按 category / status 过滤
 * @param {{ category?: string, status?: number }} params
 */
export function listProjects(params) {
  return request.get('/api/projects', { params })
}

/** 新建项目（管理员） */
export function createProject(data) {
  return request.post('/api/projects', data)
}

/** 修改项目（管理员，仅未开始可改字段） */
export function updateProject(id, data) {
  return request.put(`/api/projects/${id}`, data)
}

/** 复制项目：沿用配置与各班人数，新项目从未开始起步 */
export function copyProject(id, data) {
  return request.post(`/api/projects/${id}/copy`, data)
}
