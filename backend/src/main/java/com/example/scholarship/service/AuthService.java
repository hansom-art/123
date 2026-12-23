package com.example.scholarship.service;

import com.example.scholarship.dto.CaptchaVO;
import com.example.scholarship.dto.ChangePasswordRequest;
import com.example.scholarship.dto.LoginRequest;
import com.example.scholarship.dto.LoginResponse;
import com.example.scholarship.dto.UserInfo;

/**
 * 认证业务接口（AGENTS §4：service + service.impl）
 */
public interface AuthService {

    /** 登录：校验账号密码并签发 token；clientIp 用于 IP 维度限流 */
    LoginResponse login(LoginRequest request, String clientIp);

    /** 按 id 查询当前登录用户 */
    UserInfo getCurrentUser(Long userId);

    /** 本人修改密码：校验原密码与密码规则，成功后清强制改密标记并递增密码版本 */
    void changePassword(Long userId, ChangePasswordRequest request);

    /** 生成登录图形验证码（CR-2026-014）；clientIp 用于验证码 IP 限流 */
    CaptchaVO getCaptcha(String clientIp);
}
