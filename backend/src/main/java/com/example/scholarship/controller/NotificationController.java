package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.NotificationVO;
import com.example.scholarship.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 站内消息（4 个，CR-2026-010）
 * GET  /api/notifications?onlyUnread=0|1   本人最新 50 条
 * GET  /api/notifications/unread-count     本人未读数
 * PUT  /api/notifications/{id}/read        标记单条已读（仅本人）
 * PUT  /api/notifications/read-all         全部标为已读
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public Result<List<NotificationVO>> list(@RequestParam(required = false) Integer onlyUnread) {
        return Result.success(notificationService.listMine(onlyUnread != null && onlyUnread == 1));
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Long>> unreadCount() {
        return Result.success(Map.of("count", notificationService.unreadCount()));
    }

    @PutMapping("/{id}/read")
    public Result<NotificationVO> markRead(@PathVariable Long id) {
        return Result.success(notificationService.markRead(id));
    }

    @PutMapping("/read-all")
    public Result<Map<String, Integer>> markAllRead() {
        return Result.success(Map.of("updated", notificationService.markAllRead()));
    }
}
