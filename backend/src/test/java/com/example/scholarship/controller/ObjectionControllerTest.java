package com.example.scholarship.controller;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ObjectionVO;
import com.example.scholarship.entity.User;
import com.example.scholarship.interceptor.JwtInterceptor;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.ObjectionService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ObjectionController.class)
@Import(JwtInterceptor.class)
class ObjectionControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private ObjectionService objectionService;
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
    void createSuccessReturnsObjection() throws Exception {
        ObjectionVO vo = new ObjectionVO();
        vo.setId(9L);
        vo.setStatus(0);
        when(objectionService.create(any())).thenReturn(vo);

        mockMvc.perform(post("/api/objections")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":100,\"content\":\"成绩计算有误\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(9));
    }

    @Test
    void createValidationFailureReturns400() throws Exception {
        mockMvc.perform(post("/api/objections")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"缺少申请编号\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.msg").value("applicationId 不能为空"));
    }

    @Test
    void handleSuccessReturnsHandledObjection() throws Exception {
        ObjectionVO vo = new ObjectionVO();
        vo.setId(9L);
        vo.setStatus(2);
        when(objectionService.handle(eq(9L), any())).thenReturn(vo);

        mockMvc.perform(put("/api/objections/9/handle")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"result\":2,\"opinion\":\"改判\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(2));
    }

    @Test
    void handleForbiddenReturns403() throws Exception {
        when(objectionService.handle(eq(9L), any())).thenThrow(new BizException(403, "只能处理本系学生的申诉"));

        mockMvc.perform(put("/api/objections/9/handle")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"result\":1,\"opinion\":\"维持原判\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.msg").value("只能处理本系学生的申诉"));
    }

    @Test
    void listWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/objections"))
                .andExpect(status().isUnauthorized());
    }
}
