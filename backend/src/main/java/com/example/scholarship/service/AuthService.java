package com.example.scholarship.service;

import com.example.scholarship.dto.LoginRequest;
import com.example.scholarship.dto.LoginResponse;
import com.example.scholarship.dto.UserInfo;

/**
 * 认证业务接口（AGENTS §4：service + service.impl）
 */
public interface AuthService {

    /** 登录：校验账号密码并签发 token */
    LoginResponse login(LoginRequest request);

    /** 按 id 查询当前登录用户 */
    UserInfo getCurrentUser(Long userId);
}
