package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.QuotaBatchRequest;
import com.example.scholarship.dto.QuotaVO;
import com.example.scholarship.service.QuotaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 名额接口（2 个，CR-2026-004 起改为手工下达）
 * POST /api/quotas/batch 按系手工下达名额（管理员，合计必须等于项目总名额）
 * GET  /api/quotas       按 projectId 查询各系名额与已用（管理员 / 辅导员）
 */
@RestController
@RequestMapping("/api/quotas")
public class QuotaController {

    private final QuotaService quotaService;

    public QuotaController(QuotaService quotaService) {
        this.quotaService = quotaService;
    }

    @PostMapping("/batch")
    public Result<List<QuotaVO>> batch(@Valid @RequestBody QuotaBatchRequest request) {
        return Result.success(quotaService.batch(request));
    }

    @GetMapping
    public Result<List<QuotaVO>> list(@RequestParam Long projectId) {
        return Result.success(quotaService.list(projectId));
    }
}
