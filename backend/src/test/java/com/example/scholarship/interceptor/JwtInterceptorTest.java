package com.example.scholarship.interceptor;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JwtInterceptorTest {

    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private UserMapper userMapper;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private Claims claims;

    private JwtInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new JwtInterceptor(jwtUtil, userMapper);
        when(request.getMethod()).thenReturn("GET");
        when(request.getHeader("Authorization")).thenReturn("Bearer token");
        when(jwtUtil.parseToken("token")).thenReturn(claims);
        when(claims.getSubject()).thenReturn("1");
        when(claims.get("username")).thenReturn("admin01");
        when(claims.get("username", String.class)).thenReturn("admin01");
        when(claims.get("realName", String.class)).thenReturn("管理员");
        when(claims.get("role")).thenReturn(3);
        when(claims.get("pv")).thenReturn(0);
        when(request.getRequestURI()).thenReturn("/api/projects");
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void passesWhenTokenAndPasswordVersionMatch() {
        when(userMapper.selectById(1L)).thenReturn(user(3, 0, 0));

        boolean result = interceptor.preHandle(request, response, new Object());

        assertThat(result).isTrue();
        assertThat(UserContext.getUserId()).isEqualTo(1L);
        assertThat(UserContext.getRole()).isEqualTo(3);
    }

    @Test
    void rejectsTokenWhenPasswordChanged() {
        when(userMapper.selectById(1L)).thenReturn(user(3, 1, 0));

        assertThatThrownBy(() -> interceptor.preHandle(request, response, new Object()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("密码已变更")
                .extracting("code").isEqualTo(401);
    }

    @Test
    void blocksOtherApisWhenMustChangePassword() {
        when(userMapper.selectById(1L)).thenReturn(user(0, 0, 1));
        when(request.getRequestURI()).thenReturn("/api/applications/mine");

        assertThatThrownBy(() -> interceptor.preHandle(request, response, new Object()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("首次登录请先修改初始密码")
                .extracting("code").isEqualTo(403);
    }

    @Test
    void allowsPasswordAndMeWhenMustChangePassword() {
        when(userMapper.selectById(1L)).thenReturn(user(0, 0, 1));
        when(request.getRequestURI()).thenReturn("/api/auth/password");
        assertThat(interceptor.preHandle(request, response, new Object())).isTrue();

        when(request.getRequestURI()).thenReturn("/api/auth/me");
        assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
    }

    @Test
    void rejectsDisabledAccount() {
        when(userMapper.selectById(1L)).thenReturn(user(0, 0, 0, 1));

        assertThatThrownBy(() -> interceptor.preHandle(request, response, new Object()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("账号已停用")
                .extracting("code").isEqualTo(403);
    }

    @Test
    void rejectsMissingOrMalformedToken() {
        when(request.getHeader("Authorization")).thenReturn(null);
        assertThatThrownBy(() -> interceptor.preHandle(request, response, new Object()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("未登录")
                .extracting("code").isEqualTo(401);

        when(request.getHeader("Authorization")).thenReturn("Basic abc");
        assertThatThrownBy(() -> interceptor.preHandle(request, response, new Object()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("未登录")
                .extracting("code").isEqualTo(401);
    }

    @Test
    void rejectsExpiredOrInvalidToken() {
        when(jwtUtil.parseToken("token")).thenThrow(new io.jsonwebtoken.JwtException("expired"));

        assertThatThrownBy(() -> interceptor.preHandle(request, response, new Object()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("登录已失效")
                .extracting("code").isEqualTo(401);
    }

    @Test
    void optionsPreflightPassesWithoutToken() {
        when(request.getMethod()).thenReturn("OPTIONS");
        when(request.getHeader("Authorization")).thenReturn(null);

        assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
    }

    private static User user(int role, int pwdVersion, int mustChange) {
        return user(role, pwdVersion, mustChange, 0);
    }

    private static User user(int role, int pwdVersion, int mustChange, int status) {
        User user = new User();
        user.setId(1L);
        user.setUsername("admin01");
        user.setRealName("管理员");
        user.setRole(role);
        user.setStatus(status);
        user.setPwdVersion(pwdVersion);
        user.setMustChangePassword(mustChange);
        return user;
    }
}
