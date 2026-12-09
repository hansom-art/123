package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.LoginRequest;
import com.example.scholarship.dto.LoginResponse;
import com.example.scholarship.dto.UserInfo;
import com.example.scholarship.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口
 * POST /api/auth/login  登录
 * GET  /api/auth/me     当前用户（需 Bearer token）
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @GetMapping("/me")
    public Result<UserInfo> me() {
        return Result.success(authService.getCurrentUser(UserContext.getUserId()));
    }
}
