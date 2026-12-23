package com.example.scholarship.service;

/**
 * 登录与验证码接口限流（内存固定窗口，不引入 Redis）。
 * 双维度：IP 维度防止批量暴力尝试 / 刷验证码；账号维度防止用少量请求把他人账号锁死。
 */
public interface LoginRateLimitService {

    /** IP 维度登录请求限流，超限抛 429 */
    void checkLoginIp(String clientIp);

    /** 账号维度登录请求限流（按用户名），超限抛 429 */
    void checkLoginAccount(String username);

    /** IP 维度验证码获取限流，超限抛 429 */
    void checkCaptchaIp(String clientIp);
}
