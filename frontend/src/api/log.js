import request from './request'

/** 操作日志分页查询（仅管理员） */
export function pageLogs(params) {
  return request.get('/api/logs', { params })
}
