package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.ProjectOptionSaveRequest;
import com.example.scholarship.dto.ProjectOptionVO;
import com.example.scholarship.service.ProjectOptionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * 项目选项接口（4 个，仅管理员，CR-2026-016）
 * GET    /api/project-options        选项列表（optionType：1 项目类别 / 2 金额档位，可省略查全部）
 * POST   /api/project-options        新增选项
 * PUT    /api/project-options/{id}   修改选项
 * DELETE /api/project-options/{id}   删除选项（逻辑删除）
 */
@RestController
@RequestMapping("/api/project-options")
public class ProjectOptionController {

    private final ProjectOptionService projectOptionService;

    public ProjectOptionController(ProjectOptionService projectOptionService) {
        this.projectOptionService = projectOptionService;
    }

    @GetMapping
    public Result<List<ProjectOptionVO>> list(@RequestParam(required = false) Integer optionType) {
        return Result.success(projectOptionService.list(optionType));
    }

    @PostMapping
    public Result<ProjectOptionVO> create(@Valid @RequestBody ProjectOptionSaveRequest request) {
        return Result.success(projectOptionService.create(request));
    }

    @PutMapping("/{id}")
    public Result<ProjectOptionVO> update(@PathVariable Long id,
                                          @Valid @RequestBody ProjectOptionSaveRequest request) {
        return Result.success(projectOptionService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        projectOptionService.delete(id);
        return Result.success(null);
    }
}
