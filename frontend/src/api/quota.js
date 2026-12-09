import request from './request'

/**
 * 按系手工下达名额
 * @param {{ projectId: number, items: Array<{ departmentId: number, quotaNum: number }> }} data
 */
export function batchQuota(data) {
  return request.post('/api/quotas/batch', data)
}

/** 查询某项目的各系名额与已用 */
export function listQuotas(projectId) {
  return request.get('/api/quotas', { params: { projectId } })
}
