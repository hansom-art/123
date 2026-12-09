package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.ClassVO;
import com.example.scholarship.dto.DepartmentVO;
import com.example.scholarship.dto.OrgSaveRequest;
import com.example.scholarship.service.OrgService;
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
 * 组织架构接口（8 个）：系 → 班 两层，专业只体现在班级名里
 * GET    /api/org/departments        系列表（登录可读）
 * POST   /api/org/departments        新增系（管理员）
 * PUT    /api/org/departments/{id}   改名（管理员）
 * DELETE /api/org/departments/{id}   删除空系（管理员：无班级/名额/辅导员）
 * GET    /api/org/classes            班级列表（登录可读，可按 departmentId 过滤）
 * POST   /api/org/classes            新增班级（管理员）
 * PUT    /api/org/classes/{id}       修改班级名称/归属系（管理员）
 * DELETE /api/org/classes/{id}       删除空班级（管理员：班内无学生）
 */
@RestController
@RequestMapping("/api/org")
public class OrgController {

    private final OrgService orgService;

    public OrgController(OrgService orgService) {
        this.orgService = orgService;
    }

    @GetMapping("/departments")
    public Result<List<DepartmentVO>> departments() {
        return Result.success(orgService.departments());
    }

    @PostMapping("/departments")
    public Result<DepartmentVO> createDepartment(@Valid @RequestBody OrgSaveRequest request) {
        return Result.success(orgService.createDepartment(request));
    }

    @PutMapping("/departments/{id}")
    public Result<DepartmentVO> renameDepartment(@PathVariable Long id,
                                                 @Valid @RequestBody OrgSaveRequest request) {
        return Result.success(orgService.renameDepartment(id, request));
    }

    @DeleteMapping("/departments/{id}")
    public Result<Void> deleteDepartment(@PathVariable Long id) {
        orgService.deleteDepartment(id);
        return Result.success(null);
    }

    @GetMapping("/classes")
    public Result<List<ClassVO>> classes(@RequestParam(required = false) Long departmentId) {
        return Result.success(orgService.classes(departmentId));
    }

    @PostMapping("/classes")
    public Result<ClassVO> createClass(@Valid @RequestBody OrgSaveRequest request) {
        return Result.success(orgService.createClass(request));
    }

    @PutMapping("/classes/{id}")
    public Result<ClassVO> updateClass(@PathVariable Long id,
                                       @Valid @RequestBody OrgSaveRequest request) {
        return Result.success(orgService.updateClass(id, request));
    }

    @DeleteMapping("/classes/{id}")
    public Result<Void> deleteClass(@PathVariable Long id) {
        orgService.deleteClass(id);
        return Result.success(null);
    }
}
