package com.example.scholarship.controller;

import com.example.scholarship.common.PageResult;
import com.example.scholarship.common.Result;
import com.example.scholarship.dto.BatchResetPasswordRequest;
import com.example.scholarship.dto.BatchResetResultVO;
import com.example.scholarship.dto.BatchStatusRequest;
import com.example.scholarship.dto.BatchStatusResultVO;
import com.example.scholarship.dto.ImportResultVO;
import com.example.scholarship.dto.ResetPasswordRequest;
import com.example.scholarship.dto.UserClassRequest;
import com.example.scholarship.dto.UserStatusRequest;
import com.example.scholarship.dto.UserVO;
import com.example.scholarship.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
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
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户接口（10 个）
 * GET    /api/users/import-template       下载学生名单模板（管理员）
 * POST   /api/users/import                导入学生名单（管理员）
 * GET    /api/users                       账号分页查询（管理员：学生/辅导员；辅导员：本系学生；可按 status 过滤）
 * PUT    /api/users/{id}/class            学生转班（管理员）
 * PUT    /api/users/{id}/status           停用/启用学生（管理员）
 * DELETE /api/users/{id}                  删除无历史数据的学生（管理员）
 * PUT    /api/users/{id}/password         重置密码（管理员学生/辅导员；辅导员本系学生）
 * PUT    /api/users/{id}/unlock           解锁账号（仅管理员）
 * POST   /api/users/password/reset-batch  按班级批量重置学生密码（管理员/辅导员）
 * POST   /api/users/status/batch          按班级批量停用/启用学生（仅管理员）
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "用户管理")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/import-template")
    @Operation(summary = "下载学生名单导入模板")
    public void importTemplate(HttpServletResponse response) {
        userService.writeImportTemplate(response);
    }

    @PostMapping("/import")
    @Operation(summary = "导入学生名单（Excel，允许部分成功）")
    public Result<ImportResultVO> importStudents(@RequestParam("file") MultipartFile file) {
        return Result.success(userService.importStudents(file));
    }

    @GetMapping
    @Operation(summary = "分页查询学生或辅导员账号（管理员）")
    public Result<PageResult<UserVO>> pageAccounts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String className,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer role,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(userService.pageAccounts(keyword, className, status, role, page, size));
    }

    @PutMapping("/{id}/class")
    @Operation(summary = "学生转班（管理员，只改当前班级归属）")
    public Result<UserVO> transferClass(@PathVariable Long id,
                                        @Valid @RequestBody UserClassRequest request) {
        return Result.success(userService.transferClass(id, request));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "停用/启用学生（管理员）")
    public Result<UserVO> updateStatus(@PathVariable Long id,
                                       @Valid @RequestBody UserStatusRequest request) {
        return Result.success(userService.updateStatus(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除无历史数据的学生（管理员）")
    public Result<Void> deleteStudent(@PathVariable Long id) {
        userService.deleteStudent(id);
        return Result.success(null);
    }

    @PutMapping("/{id}/password")
    @Operation(summary = "重置密码（管理员/辅导员，留空重置为 123456）")
    public Result<UserVO> resetPassword(@PathVariable Long id,
                                        @RequestBody(required = false) ResetPasswordRequest request) {
        return Result.success(userService.resetPassword(id, request));
    }

    @PutMapping("/{id}/unlock")
    @Operation(summary = "解锁账号（仅管理员，清零失败次数并解除锁定）")
    public Result<UserVO> unlockAccount(@PathVariable Long id) {
        return Result.success(userService.unlockAccount(id));
    }

    @PostMapping("/password/reset-batch")
    @Operation(summary = "按班级批量重置学生密码（管理员/辅导员，重置为 123456）")
    public Result<BatchResetResultVO> resetPasswordBatch(
            @Valid @RequestBody BatchResetPasswordRequest request) {
        return Result.success(userService.resetPasswordBatch(request));
    }

    @PostMapping("/status/batch")
    @Operation(summary = "按班级批量停用/启用学生（仅管理员）")
    public Result<BatchStatusResultVO> batchUpdateStatus(
            @Valid @RequestBody BatchStatusRequest request) {
        return Result.success(userService.batchUpdateStatus(request));
    }
}
