import request from './request'

/** 发起公示（管理员）：项目内全部已通过申请 → 公示中，结束日期按 5 个工作日计算 */
export function createNotice(data) {
  return request.post('/api/notices', data)
}

/** 公示列表与明细（脱敏） */
export function listNotices(params) {
  return request.get('/api/notices', { params })
}

/** 结束公示（管理员）：公示中 → 已通过 */
export function closeNotice(id) {
  return request.put(`/api/notices/${id}/close`)
}

/** 导出公示批次名单 Excel（管理员）；返回完整响应，data 为 Blob */
export function exportNotice(id) {
  return request.get(`/api/notices/${id}/export`, {
    responseType: 'blob'
  })
}
