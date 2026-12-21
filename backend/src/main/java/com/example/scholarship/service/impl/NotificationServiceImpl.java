package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.NotificationVO;
import com.example.scholarship.entity.Notification;
import com.example.scholarship.mapper.NotificationMapper;
import com.example.scholarship.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 站内消息实现：每条通知仅属于一个用户；发送失败捕获异常、记录日志，不影响主业务事务。
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);
    private static final int LIST_LIMIT = 50;

    private final NotificationMapper notificationMapper;

    public NotificationServiceImpl(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void send(Long userId, String type, String title, String content, String bizType, Long bizId) {
        if (userId == null) {
            return;
        }
        try {
            Notification notification = new Notification();
            notification.setUserId(userId);
            notification.setType(type);
            notification.setTitle(title);
            notification.setContent(content);
            notification.setBizType(bizType);
            notification.setBizId(bizId);
            notification.setReadFlag(0);
            notificationMapper.insert(notification);
        } catch (Exception e) {
            log.warn("站内通知发送失败 userId={} type={}: {}", userId, type, e.getMessage());
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void sendToUsers(List<Long> userIds, String type, String title, String content,
                            String bizType, Long bizId) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        Set<Long> unique = new LinkedHashSet<>(); 
        for (Long userId : userIds) {
            if (userId != null) {
                unique.add(userId);
            }
        }
        for (Long userId : unique) {
            try {
                Notification notification = new Notification();
                notification.setUserId(userId);
                notification.setType(type);
                notification.setTitle(title);
                notification.setContent(content);
                notification.setBizType(bizType);
                notification.setBizId(bizId);
                notification.setReadFlag(0);
                notificationMapper.insert(notification);
            } catch (Exception e) {
                log.warn("站内通知发送失败 userId={} type={}: {}", userId, type, e.getMessage());
            }
        }
    }

    @Override
    public List<NotificationVO> listMine(boolean onlyUnread) {
        Long me = requireUserId();
        List<Notification> list = notificationMapper.selectList(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, me)
                .eq(onlyUnread, Notification::getReadFlag, 0)
                .orderByDesc(Notification::getCreatedAt)
                .orderByDesc(Notification::getId)
                .last("LIMIT " + LIST_LIMIT));
        return list == null ? List.of() : list.stream().map(this::toVO).toList();
    }

    @Override
    public long unreadCount() {
        Long me = requireUserId();
        Long count = notificationMapper.selectCount(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, me)
                .eq(Notification::getReadFlag, 0));
        return count == null ? 0L : count;
    }

    @Override
    public NotificationVO markRead(Long id) {
        Long me = requireUserId();
        Notification notification = id == null ? null : notificationMapper.selectById(id);
        if (notification == null) {
            throw new BizException("通知不存在");
        }
        if (!Objects.equals(notification.getUserId(), me)) {
            throw new BizException(403, "无权操作该通知");
        }
        if (notification.getReadFlag() == null || notification.getReadFlag() != 1) {
            notificationMapper.update(null, Wrappers.<Notification>lambdaUpdate()
                    .eq(Notification::getId, id)
                    .eq(Notification::getUserId, me)
                    .set(Notification::getReadFlag, 1));
        }
        Notification updated = notificationMapper.selectById(id);
        return toVO(updated == null ? notification : updated);
    }

    @Override
    public int markAllRead() {
        Long me = requireUserId();
        return notificationMapper.update(null, Wrappers.<Notification>lambdaUpdate()
                .eq(Notification::getUserId, me)
                .eq(Notification::getReadFlag, 0)
                .set(Notification::getReadFlag, 1));
    }

    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BizException(401, "未登录，请先登录");
        }
        return userId;
    }

    private NotificationVO toVO(Notification notification) {
        NotificationVO vo = new NotificationVO();
        vo.setId(notification.getId());
        vo.setType(notification.getType());
        vo.setTitle(notification.getTitle());
        vo.setContent(notification.getContent());
        vo.setBizType(notification.getBizType());
        vo.setBizId(notification.getBizId());
        vo.setReadFlag(notification.getReadFlag() == null ? 0 : notification.getReadFlag());
        vo.setCreatedAt(notification.getCreatedAt());
        return vo;
    }
}
