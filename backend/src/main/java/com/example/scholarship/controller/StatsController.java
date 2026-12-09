package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.StatsVO;
import com.example.scholarship.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 统计看板接口（套餐 B，1 个）
 * GET /api/stats/dashboard  管理员全院 / 辅导员本系
 */
@RestController
@RequestMapping("/api/stats")
@Tag(name = "统计看板", description = "申请、名额、认定分布的只读汇总（管理员全院 / 辅导员本系）")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "统计看板", description = "projectId 为空表示跨项目汇总；辅导员只返回本系数据")
    public Result<StatsVO> dashboard(@RequestParam(required = false) Long projectId) {
        return Result.success(statsService.dashboard(projectId));
    }
}
