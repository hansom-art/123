package com.example.scholarship.service;

import com.example.scholarship.dto.NotificationVO;

import java.util.List;

public interface NotificationService {

    /** 发送给单个用户；失败只记录日志，不抛出异常 */
    void send(Long userId, String type, String title, String content, String bizType, Long bizId);

    /** 批量发送给多个用户；失败只记录日志，不抛出异常 */
    void sendToUsers(List<Long> userIds, String type, String title, String content, String bizType, Long bizId);

    /** 当前用户通知列表（最新 50 条），onlyUnread 为 true 时只返回未读 */
    List<NotificationVO> listMine(boolean onlyUnread);

    /** 当前用户未读数 */
    long unreadCount();

    /** 标记单条已读；只能操作本人通知，越权 403 */
    NotificationVO markRead(Long id);

    /** 当前用户全部标为已读，返回更新条数 */
    int markAllRead();
}
