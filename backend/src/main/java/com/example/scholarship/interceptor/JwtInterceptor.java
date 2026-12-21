package com.example.scholarship.interceptor;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.UserMapper;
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
    private final UserMapper userMapper;

    public JwtInterceptor(JwtUtil jwtUtil, UserMapper userMapper) {
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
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
            Long userId = Long.valueOf(claims.getSubject());
            User user = userMapper.selectById(userId);
            if (user == null) {
                throw new BizException(401, "用户不存在或已被删除");
            }
            if (user.getStatus() != null && user.getStatus() == 1) {
                throw new BizException(403, "账号已停用，请联系管理员");
            }
            // 密码版本比对：改密或管理员重置后，旧 token 立即失效
            Object pvClaim = claims.get("pv");
            Integer tokenPv = pvClaim == null ? null : ((Number) pvClaim).intValue();
            int currentPv = user.getPwdVersion() == null ? 0 : user.getPwdVersion();
            if (tokenPv == null ? currentPv != 0 : tokenPv != currentPv) {
                throw new BizException(401, "密码已变更，请重新登录");
            }
            // 首次登录未改密前只放行改密与 /me
            if (user.getMustChangePassword() != null && user.getMustChangePassword() == 1) {
                String uri = request.getRequestURI();
                boolean allowed = "/api/auth/password".equals(uri) || "/api/auth/me".equals(uri);
                if (!allowed) {
                    throw new BizException(403, "首次登录请先修改初始密码");
                }
            }
            UserContext.set(new UserContext.LoginUser(
                    userId,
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
