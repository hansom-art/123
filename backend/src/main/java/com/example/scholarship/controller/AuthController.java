package com.example.scholarship.controller;

import com.example.scholarship.common.Result;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.CaptchaVO;
import com.example.scholarship.dto.ChangePasswordRequest;
import com.example.scholarship.dto.LoginRequest;
import com.example.scholarship.dto.LoginResponse;
import com.example.scholarship.dto.UserInfo;
import com.example.scholarship.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口（4 个）
 * POST /api/auth/login     登录（连续失败达到阈值后需携带验证码）
 * GET  /api/auth/captcha   登录图形验证码（公开）
 * GET  /api/auth/me        当前用户（需 Bearer token）
 * PUT  /api/auth/password  本人修改密码（需 Bearer token）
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

    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        return Result.success(authService.getCaptcha());
    }

    @GetMapping("/me")
    public Result<UserInfo> me() {
        return Result.success(authService.getCurrentUser(UserContext.getUserId()));
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(UserContext.getUserId(), request);
        return Result.success(null);
    }
}
