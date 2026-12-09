package com.example.scholarship.interceptor;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录拦截器：校验 Authorization: Bearer <token>，通过后把用户信息放入 UserContext。
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 预检请求直接放行（CorsFilter 已处理）
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String header = request.getHeader(HEADER);
        if (!StringUtils.hasText(header) || !header.startsWith(PREFIX)) {
            throw new BizException(401, "未登录，请先登录");
        }

        String token = header.substring(PREFIX.length()).trim();
        try {
            Claims claims = jwtUtil.parseToken(token);
            Object roleClaim = claims.get("role");
            Integer role = roleClaim == null ? null : ((Number) roleClaim).intValue();
            UserContext.set(new UserContext.LoginUser(
                    Long.valueOf(claims.getSubject()),
                    claims.get("username", String.class),
                    claims.get("realName", String.class),
                    role
            ));
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            throw new BizException(401, "登录已失效，请重新登录");
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 防止线程复用导致用户信息串号
        UserContext.clear();
    }
}
