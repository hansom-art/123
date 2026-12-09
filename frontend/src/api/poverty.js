import request from './request'

/** 学生查本人最近一条困难认定结果；没有认定时返回 null */
export function myPovertyCert() {
  return request.get('/api/poverty/mine')
}
