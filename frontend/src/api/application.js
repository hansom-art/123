import request from './request'

/** 学生提交申请 */
export function submitApplication(data) {
  return request.post('/api/applications', data)
}

/** 修改申请（仅状态 0 已提交 / 5 已驳回） */
export function updateApplication(id, data) {
  return request.put(`/api/applications/${id}`, data)
}

/** 撤回申请（仅状态 0） */
export function withdrawApplication(id) {
  return request.put(`/api/applications/${id}/withdraw`)
}

/** 我的申请列表 */
export function myApplications(params) {
  return request.get('/api/applications/mine', { params })
}

/**
 * 管理端分页查询
 * @param {{ projectId?: number, status?: number, className?: string, page?: number, size?: number }} params
 */
export function pageApplications(params) {
  return request.get('/api/applications', { params })
}

/** 申请详情 */
export function getApplication(id) {
  return request.get(`/api/applications/${id}`)
}

/** 辅导员开始审核（0→2） */
export function startReviewApplication(id) {
  return request.put(`/api/applications/${id}/start-review`)
}

/** 辅导员重跑机器预审（仅奖学金，结果仅提示） */
export function autoReviewApplication(id) {
  return request.post(`/api/applications/${id}/auto-review`)
}

/** 辅导员审核通过（2→4，占用本系名额）；建档项目必须传 finalLevel 1/2/3 */
export function approveApplication(id, finalLevel) {
  return request.put(`/api/applications/${id}/approve`, { finalLevel: finalLevel ?? null })
}

/** 辅导员批量审核：action=approve 通过 / reject 驳回（逐条独立事务，允许部分成功） */
export function batchReviewApplications(data) {
  return request.post('/api/applications/batch-review', data)
}

/** 辅导员驳回（2→5，意见必填） */
export function rejectApplication(id, data) {
  return request.put(`/api/applications/${id}/reject`, data)
}

/** 按当前筛选导出 Excel（管理员，脱敏）；params: { projectId, status, className }；返回完整响应，data 为 Blob */
export function exportApplications(params) {
  return request.get('/api/applications/export', {
    params,
    responseType: 'blob'
  })
}
