package com.example.scholarship.controller;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.NoticeVO;
import com.example.scholarship.entity.User;
import com.example.scholarship.interceptor.JwtInterceptor;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.ExportService;
import com.example.scholarship.service.NoticeService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NoticeController.class)
@Import(JwtInterceptor.class)
class NoticeControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private NoticeService noticeService;
    @MockBean
    private ExportService exportService;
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
    void listReturnsNotices() throws Exception {
        NoticeVO vo = new NoticeVO();
        vo.setId(9L);
        when(noticeService.list(null)).thenReturn(List.of(vo));

        mockMvc.perform(get("/api/notices").header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(9));
    }

    @Test
    void createValidationFailureReturns400() throws Exception {
        mockMvc.perform(post("/api/notices")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.msg").value("projectId 不能为空"));
    }

    @Test
    void createSuccessReturnsNotice() throws Exception {
        NoticeVO vo = new NoticeVO();
        vo.setId(9L);
        vo.setStatus(0);
        when(noticeService.create(any())).thenReturn(vo);

        mockMvc.perform(post("/api/notices")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(9));
    }

    @Test
    void closeReturnsUpdatedCount() throws Exception {
        when(noticeService.close(9L)).thenReturn(2);

        mockMvc.perform(put("/api/notices/9/close").header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updated").value(2));
    }

    @Test
    void exportSuccessAndForbiddenPaths() throws Exception {
        doNothing().when(exportService).exportNotice(eq(9L), any());
        mockMvc.perform(get("/api/notices/9/export").header("Authorization", "Bearer token"))
                .andExpect(status().isOk());
        verify(exportService).exportNotice(eq(9L), any());

        doThrow(new BizException(403, "无权执行该操作"))
                .when(exportService).exportNotice(eq(10L), any());
        mockMvc.perform(get("/api/notices/10/export").header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void exportWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/notices/9/export"))
                .andExpect(status().isUnauthorized());
    }
}
