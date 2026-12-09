package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.dto.ImportResultVO;
import com.example.scholarship.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户导入接口（2 个，2026-11-30 新增）
 * GET  /api/users/import-template  下载学生名单模板（仅管理员）
 * POST /api/users/import           导入学生名单（仅管理员；账号=学号，默认密码 123456）
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "用户导入")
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
}
