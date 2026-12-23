import request from './request'

/** 本人通知分页列表；onlyUnread=1 只返回未读，支持 page/size */
export function listNotifications(params) {
  return request.get('/api/notifications', { params })
}

/** 本人未读通知数，返回 { count } */
export function getUnreadCount() {
  return request.get('/api/notifications/unread-count')
}

/** 标记单条通知已读（仅本人） */
export function markNotificationRead(id) {
  return request.put(`/api/notifications/${id}/read`)
}

/** 全部标为已读，返回 { updated } */
export function markAllNotificationsRead() {
  return request.put('/api/notifications/read-all')
}
