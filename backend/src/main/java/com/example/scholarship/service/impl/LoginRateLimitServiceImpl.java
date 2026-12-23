package com.example.scholarship.service.impl;

import com.example.scholarship.common.BizException;
import com.example.scholarship.service.LoginRateLimitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 登录/验证码限流实现：60 秒固定窗口、内存计数，重启自动清空。
 * 阈值说明：
 * - 同一 IP 每分钟最多 12 次登录请求（防止批量撞库与批量刷验证码）；
 * - 同一账号每分钟最多 4 次登录请求（防止用 5 次请求快速锁定管理员/辅导员账号）；
 * - 同一 IP 每分钟最多 20 次验证码请求。
 */
@Service
public class LoginRateLimitServiceImpl implements LoginRateLimitService {

    private static final int LOGIN_IP_LIMIT = 12;
    private static final int LOGIN_ACCOUNT_LIMIT = 4;
    private static final int CAPTCHA_IP_LIMIT = 20;
    private static final long DEFAULT_WINDOW_MILLIS = 60_000L;
    private static final int CLEANUP_THRESHOLD = 5000;
    private static final int CLEANUP_EVERY_CALLS = 256;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong calls = new AtomicLong();
    private final long windowMillis;

    @Autowired
    public LoginRateLimitServiceImpl() {
        this(DEFAULT_WINDOW_MILLIS);
    }

    /** 供单元测试注入更短窗口 */
    public LoginRateLimitServiceImpl(long windowMillis) {
        this.windowMillis = Math.max(1L, windowMillis);
    }

    @Override
    public void checkLoginIp(String clientIp) {
        check("login-ip:" + normalizeIp(clientIp), LOGIN_IP_LIMIT, "登录请求过于频繁，请 1 分钟后再试");
    }

    @Override
    public void checkLoginAccount(String username) {
        String key = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        check("login-account:" + key, LOGIN_ACCOUNT_LIMIT, "该账号登录尝试过于频繁，请 1 分钟后再试");
    }

    @Override
    public void checkCaptchaIp(String clientIp) {
        check("captcha-ip:" + normalizeIp(clientIp), CAPTCHA_IP_LIMIT, "验证码获取过于频繁，请稍后再试");
    }

    private void check(String key, int limit, String message) {
        long now = System.currentTimeMillis();
        Window window = windows.computeIfAbsent(key, k -> new Window(now));
        synchronized (window) {
            if (now - window.start >= windowMillis) {
                window.start = now;
                window.count = 0;
            }
            window.count++;
            if (window.count > limit) {
                throw new BizException(429, message);
            }
        }
        if ((calls.incrementAndGet() % CLEANUP_EVERY_CALLS) == 0 || windows.size() > CLEANUP_THRESHOLD) {
            cleanup(now);
        }
    }

    private void cleanup(long now) {
        Iterator<Map.Entry<String, Window>> iterator = windows.entrySet().iterator();
        while (iterator.hasNext()) {
            Window window = iterator.next().getValue();
            synchronized (window) {
                if (now - window.start >= windowMillis * 2) {
                    iterator.remove();
                }
            }
        }
    }

    private String normalizeIp(String clientIp) {
        if (clientIp == null || clientIp.isBlank()) {
            return "unknown";
        }
        String ip = clientIp.trim();
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            return "127.0.0.1";
        }
        return ip;
    }

    private static final class Window {
        private long start;
        private int count;

        private Window(long start) {
            this.start = start;
        }
    }
}
