package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.NoticeCreateRequest;
import com.example.scholarship.dto.NoticeVO;
import com.example.scholarship.service.ExportService;
import com.example.scholarship.service.NoticeService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 公示接口（3 个）
 * POST /api/notices            生成公示批次，自动计算 5 个工作日结束日期（管理员）
 * GET  /api/notices            公示列表与明细（脱敏，登录用户可见）
 * PUT  /api/notices/{id}/close 结束公示（管理员，3→4）
 */
@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService noticeService;
    private final ExportService exportService;

    public NoticeController(NoticeService noticeService, ExportService exportService) {
        this.noticeService = noticeService;
        this.exportService = exportService;
    }

    @PostMapping
    public Result<NoticeVO> create(@Valid @RequestBody NoticeCreateRequest request) {
        return Result.success(noticeService.create(request));
    }

    @GetMapping
    public Result<List<NoticeVO>> list(@RequestParam(required = false) Long projectId) {
        // 惰性补偿：定时任务每天 01:00 跑一次，这里再兜一次，保证过期批次不会一直显示“公示中”
        noticeService.autoCloseExpired();
        return Result.success(noticeService.list(projectId));
    }

    @PutMapping("/{id}/close")
    public Result<Map<String, Integer>> close(@PathVariable Long id) {
        return Result.success(Map.of("updated", noticeService.close(id)));
    }

    @GetMapping("/{id}/export")
    public void export(@PathVariable Long id, HttpServletResponse response) {
        exportService.exportNotice(id, response);
    }
}
