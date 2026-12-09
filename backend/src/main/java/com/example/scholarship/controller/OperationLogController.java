package com.example.scholarship.controller;

import com.example.scholarship.common.PageResult;
import com.example.scholarship.common.Result;
import com.example.scholarship.dto.OperationLogVO;
import com.example.scholarship.service.OperationLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 操作日志接口（套餐 B，1 个）
 * GET /api/logs  分页查询（仅管理员，R9 留痕只读）
 */
@RestController
@RequestMapping("/api/logs")
@Tag(name = "操作日志", description = "R9 全链路留痕分页查询（仅管理员）")
public class OperationLogController {

    private final OperationLogService operationLogService;

    public OperationLogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping
    @Operation(summary = "分页查询操作日志", description = "按动作/对象类型/操作人/对象 id/日期区间筛选，时间倒序")
    public Result<PageResult<OperationLogVO>> page(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String operator,
            @RequestParam(required = false) Long targetId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(operationLogService.page(action, targetType, operator,
                targetId, startDate, endDate, page, size));
    }
}
