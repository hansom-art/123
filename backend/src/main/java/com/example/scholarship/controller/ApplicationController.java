package com.example.scholarship.controller;

import com.example.scholarship.common.PageResult;
import com.example.scholarship.common.Result;
import com.example.scholarship.dto.ApplicationApproveRequest;
import com.example.scholarship.dto.ApplicationRejectRequest;
import com.example.scholarship.dto.ApplicationSubmitRequest;
import com.example.scholarship.dto.ApplicationUpdateRequest;
import com.example.scholarship.dto.ApplicationVO;
import com.example.scholarship.dto.BatchReviewRequest;
import com.example.scholarship.dto.BatchReviewVO;
import com.example.scholarship.service.ApplicationService;
import com.example.scholarship.service.ExportService;
import com.example.scholarship.service.FileService;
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

/**
 * 申请接口（12 个）
 * POST /api/applications                 学生提交申请
 * PUT  /api/applications/{id}            修改申请（仅状态 0 或 5）
 * PUT  /api/applications/{id}/withdraw   撤回申请（仅状态 0）
 * GET  /api/applications/mine            我的申请
 * GET  /api/applications                 分页查询（管理员全部 / 辅导员本系）
 * GET  /api/applications/{id}            申请详情
 * PUT  /api/applications/{id}/start-review 辅导员开始审核（0→2）
 * POST /api/applications/{id}/auto-review 辅导员重跑机器预审（仅奖学金）
 * PUT  /api/applications/{id}/approve    辅导员审核通过（2→4；建档项目录入 A/B/C）
 * PUT  /api/applications/{id}/reject     辅导员驳回（2→5，意见必填）
 * POST /api/applications/batch-review    辅导员批量通过/驳回（逐条独立事务；仅奖学金）
 * GET  /api/applications/export          按项目导出 Excel（管理员，脱敏）
 * GET  /api/applications/{id}/materials/{index} 下载证明材料（鉴权）
 */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final ExportService exportService;
    private final FileService fileService;

    public ApplicationController(ApplicationService applicationService, ExportService exportService,
                                 FileService fileService) {
        this.applicationService = applicationService;
        this.exportService = exportService;
        this.fileService = fileService;
    }

    @PostMapping
    public Result<ApplicationVO> submit(@Valid @RequestBody ApplicationSubmitRequest request) {
        return Result.success(applicationService.submit(request));
    }

    @PutMapping("/{id}")
    public Result<ApplicationVO> update(@PathVariable Long id,
                                        @Valid @RequestBody ApplicationUpdateRequest request) {
        return Result.success(applicationService.update(id, request));
    }

    @PutMapping("/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id) {
        applicationService.withdraw(id);
        return Result.success();
    }

    @PutMapping("/{id}/start-review")
    public Result<ApplicationVO> reviewStart(@PathVariable Long id) {
        return Result.success(applicationService.startReview(id));
    }

    @PostMapping("/{id}/auto-review")
    public Result<ApplicationVO> autoReview(@PathVariable Long id) {
        return Result.success(applicationService.autoReview(id));
    }

    @PutMapping("/{id}/approve")
    public Result<ApplicationVO> approve(@PathVariable Long id,
                                         @Valid @RequestBody(required = false) ApplicationApproveRequest request) {
        Integer finalLevel = request == null ? null : request.getFinalLevel();
        return Result.success(applicationService.approve(id, finalLevel));
    }

    @PutMapping("/{id}/reject")
    public Result<ApplicationVO> reject(@PathVariable Long id,
                                        @Valid @RequestBody ApplicationRejectRequest request) {
        return Result.success(applicationService.reject(id, request.getReason()));
    }

    @PostMapping("/batch-review")
    public Result<BatchReviewVO> batchReview(@Valid @RequestBody BatchReviewRequest request) {
        return Result.success(applicationService.batchReview(request));
    }

    @GetMapping("/mine")
    public Result<List<ApplicationVO>> mine(@RequestParam(required = false) Long projectId) {
        return Result.success(applicationService.mine(projectId));
    }

    @GetMapping
    public Result<PageResult<ApplicationVO>> page(@RequestParam(required = false) Long projectId,
                                                  @RequestParam(required = false) Integer status,
                                                  @RequestParam(required = false) String className,
                                                  @RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size) {
        return Result.success(applicationService.page(projectId, status, className, page, size));
    }

    @GetMapping("/export")
    public void export(@RequestParam Long projectId,
                       @RequestParam(required = false) Integer status,
                       @RequestParam(required = false) String className,
                       HttpServletResponse response) {
        exportService.export(projectId, status, className, response);
    }

    @GetMapping("/{id}")
    public Result<ApplicationVO> detail(@PathVariable Long id) {
        return Result.success(applicationService.detail(id));
    }

    @GetMapping("/{id}/materials/{index}")
    public void material(@PathVariable Long id, @PathVariable int index, HttpServletResponse response) {
        ApplicationVO application = applicationService.detail(id);
        fileService.download(application, index, response);
    }

    @GetMapping("/{id}/materials/zip")
    public void materialZip(@PathVariable Long id, HttpServletResponse response) {
        ApplicationVO application = applicationService.detail(id);
        fileService.zipMaterials(application, response);
    }
}
