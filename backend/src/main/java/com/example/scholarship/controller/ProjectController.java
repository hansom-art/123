package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.ProjectCopyRequest;
import com.example.scholarship.dto.ProjectSaveRequest;
import com.example.scholarship.dto.ProjectVO;
import com.example.scholarship.service.ProjectService;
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
 * 评审项目接口（4 个）
 * GET  /api/projects            项目列表（可按 category / status 过滤）
 * POST /api/projects            新建项目（管理员）
 * POST /api/projects/{id}/copy  复制项目（管理员）
 * PUT  /api/projects/{id}       修改项目（管理员，仅未开始可改字段）
 */
@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public Result<List<ProjectVO>> list(@RequestParam(required = false) String category,
                                        @RequestParam(required = false) Integer status) {
        return Result.success(projectService.list(category, status));
    }

    @PostMapping
    public Result<ProjectVO> create(@Valid @RequestBody ProjectSaveRequest request) {
        return Result.success(projectService.create(request));
    }

    @PostMapping("/{id}/copy")
    public Result<ProjectVO> copy(@PathVariable Long id,
                                  @Valid @RequestBody ProjectCopyRequest request) {
        return Result.success(projectService.copy(id, request));
    }

    @PutMapping("/{id}")
    public Result<ProjectVO> update(@PathVariable Long id,
                                    @Valid @RequestBody ProjectSaveRequest request) {
        return Result.success(projectService.update(id, request));
    }
}
