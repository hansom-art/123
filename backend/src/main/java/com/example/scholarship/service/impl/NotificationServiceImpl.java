package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.PageResult;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.NotificationVO;
import com.example.scholarship.entity.Notification;
import com.example.scholarship.mapper.NotificationMapper;
import com.example.scholarship.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 站内消息实现：每条通知仅属于一个用户。
 * 关键规则（2026-12-23 修复「幽灵通知」）：
 * 1) 若当前存在事务同步，通知延迟到 afterCommit 才写入，外层事务回滚时不会发出；
 * 2) 写入使用 REQUIRES_NEW 独立事务 + 单条 SQL 批量插入；
 * 3) 发送失败只记录日志，不影响主业务事务。
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);
    private static final long DEFAULT_PAGE_SIZE = 10;
    private static final long MAX_PAGE_SIZE = 50;

    private final NotificationMapper notificationMapper;
    private final TransactionTemplate requiresNewTx;

    public NotificationServiceImpl(NotificationMapper notificationMapper,
                                   PlatformTransactionManager transactionManager) {
        this.notificationMapper = notificationMapper;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public void send(Long userId, String type, String title, String content, String bizType, Long bizId) {
        if (userId == null) {
            return;
        }
        sendBatch(List.of(build(userId, type, title, content, bizType, bizId)), "userId=" + userId);
    }

    @Override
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
        if (unique.isEmpty()) {
            return;
        }
        List<Notification> list = unique.stream()
                .map(userId -> build(userId, type, title, content, bizType, bizId))
                .toList();
        sendBatch(list, "users=" + unique + " type=" + type);
    }

    private Notification build(Long userId, String type, String title, String content,
                               String bizType, Long bizId) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setBizType(bizType);
        notification.setBizId(bizId);
        notification.setReadFlag(0);
        return notification;
    }

    private void sendBatch(List<Notification> list, String desc) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Runnable action = () -> {
            try {
                requiresNewTx.executeWithoutResult(status -> notificationMapper.insertBatch(list));
            } catch (Exception e) {
                log.warn("站内通知发送失败 {} type={}: {}", desc, list.get(0).getType(), e.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // 外层事务回滚时 afterCommit 不会执行，避免发出与库内状态不一致的「幽灵通知」
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    @Override
    public PageResult<NotificationVO> listMine(boolean onlyUnread, long page, long size) {
        Long me = requireUserId();
        long safePage = page < 1 ? 1 : page;
        long safeSize = size < 1 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        Long totalCount = notificationMapper.selectCount(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getUserId, me)
                .eq(onlyUnread, Notification::getReadFlag, 0));
        long total = totalCount == null ? 0L : totalCount;
        long offset = (safePage - 1) * safeSize;
        List<Notification> list = total == 0 ? List.of() : notificationMapper.selectList(
                Wrappers.<Notification>lambdaQuery()
                        .eq(Notification::getUserId, me)
                        .eq(onlyUnread, Notification::getReadFlag, 0)
                        .orderByDesc(Notification::getCreatedAt)
                        .orderByDesc(Notification::getId)
                        .last("LIMIT " + offset + "," + safeSize));
        List<NotificationVO> records = list == null ? List.of() : list.stream().map(this::toVO).toList();
        return PageResult.of(total, safePage, safeSize, records);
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
