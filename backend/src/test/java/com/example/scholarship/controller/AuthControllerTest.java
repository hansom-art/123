package com.example.scholarship.controller;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.CaptchaVO;
import com.example.scholarship.dto.LoginResponse;
import com.example.scholarship.dto.UserInfo;
import com.example.scholarship.entity.User;
import com.example.scholarship.interceptor.JwtInterceptor;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.AuthService;
import com.example.scholarship.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@Import(JwtInterceptor.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private AuthService authService;
    @MockBean
    private JwtUtil jwtUtil;
    @MockBean
    private UserMapper userMapper;
    @MockBean
    private Claims claims;

    @BeforeEach
    void setUp() {
        when(jwtUtil.parseToken("token")).thenReturn(claims);
        when(claims.getSubject()).thenReturn("1");
        when(claims.get("role")).thenReturn(3);
        when(claims.get("username", String.class)).thenReturn("admin01");
        when(claims.get("realName", String.class)).thenReturn("管理员");
        when(claims.get("pv")).thenReturn(0);
        User admin = new User();
        admin.setId(1L);
        admin.setRole(Roles.ADMIN);
        admin.setStatus(0);
        admin.setPwdVersion(0);
        admin.setMustChangePassword(0);
        when(userMapper.selectById(1L)).thenReturn(admin);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void loginSuccessReturnsToken() throws Exception {
        when(authService.login(any(), any())).thenReturn(new LoginResponse("jwt-token", "管理员", 3, false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin01\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").value("jwt-token"));
    }

    @Test
    void loginRateLimitedReturns429() throws Exception {
        when(authService.login(any(), any()))
                .thenThrow(new BizException(429, "登录请求过于频繁，请 1 分钟后再试"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin01\",\"password\":\"123456\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(429))
                .andExpect(jsonPath("$.msg").value("登录请求过于频繁，请 1 分钟后再试"));
    }

    @Test
    void loginValidationFailureReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.msg").value("密码不能为空"));
    }

    @Test
    void captchaIsPublic() throws Exception {
        when(authService.getCaptcha(any())).thenReturn(new CaptchaVO("cid", "data:image/svg+xml;base64,AAA"));

        mockMvc.perform(get("/api/auth/captcha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.captchaId").value("cid"))
                .andExpect(jsonPath("$.data.image").value("data:image/svg+xml;base64,AAA"));
    }

    @Test
    void meWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meSuccessReturnsCurrentUser() throws Exception {
        UserInfo info = new UserInfo(1L, "admin01", "管理员", 3, null, null);
        when(authService.getCurrentUser(1L)).thenReturn(info);

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("admin01"));
    }

    @Test
    void changePasswordValidationFailureReturns400() throws Exception {
        mockMvc.perform(put("/api/auth/password")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.msg").value("请输入新密码"));
    }

    @Test
    void changePasswordSuccessReturns200() throws Exception {
        doNothing().when(authService).changePassword(eq(1L), any());

        mockMvc.perform(put("/api/auth/password")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"123456\",\"newPassword\":\"Abc12345\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        verify(authService).changePassword(eq(1L), any());
    }
}
