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

/**
 * 项目选项列表（仅管理员，CR-2026-016）
 * @param {number} [optionType] 1 项目类别 / 2 金额档位，省略查全部
 */
export function listProjectOptions(optionType) {
  return request.get('/api/project-options', { params: { optionType } })
}

/** 新增项目选项（仅管理员）：{ optionType, label, amount? } */
export function createProjectOption(data) {
  return request.post('/api/project-options', data)
}

/** 修改项目选项（仅管理员）：{ label, amount? } */
export function updateProjectOption(id, data) {
  return request.put(`/api/project-options/${id}`, data)
}

/** 删除项目选项（仅管理员，逻辑删除） */
export function deleteProjectOption(id) {
  return request.delete(`/api/project-options/${id}`)
}
