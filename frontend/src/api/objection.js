import request from './request'

/** 学生提交申诉（仅公示期内、本人公示中的申请） */
export function submitObjection(data) {
  return request.post('/api/objections', data)
}

/** 管理端查询申诉 */
export function listObjections(params) {
  return request.get('/api/objections', { params })
}

/** 处理申诉：1 维持原判 / 2 改判 */
export function handleObjection(id, data) {
  return request.put(`/api/objections/${id}/handle`, data)
}
