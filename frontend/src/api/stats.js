import request from './request'

/** 统计看板：projectId 为空表示跨项目汇总（辅导员只返回本系） */
export function getDashboard(params) {
  return request.get('/api/stats/dashboard', { params })
}
