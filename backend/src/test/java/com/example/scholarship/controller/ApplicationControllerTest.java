package com.example.scholarship.controller;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.PageResult;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ApplicationVO;
import com.example.scholarship.dto.BatchReviewVO;
import com.example.scholarship.entity.User;
import com.example.scholarship.interceptor.JwtInterceptor;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.ApplicationService;
import com.example.scholarship.service.ExportService;
import com.example.scholarship.service.FileService;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ApplicationController.class)
@Import(JwtInterceptor.class)
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ApplicationService applicationService;
    @MockBean
    private ExportService exportService;
    @MockBean
    private FileService fileService;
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
        admin.setUsername("admin01");
        admin.setRealName("管理员");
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
    void submitSuccessReturnsApplication() throws Exception {
        ApplicationVO vo = new ApplicationVO();
        vo.setId(100L);
        vo.setStatus(0);
        when(applicationService.submit(any())).thenReturn(vo);

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":1,\"reason\":\"申请理由\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value(100));
        verify(applicationService).submit(any());
    }

    @Test
    void submitValidationFailureReturns400() throws Exception {
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.msg").value("projectId 不能为空"));
        verify(applicationService, never()).submit(any());
    }

    @Test
    void submitWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":1}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void approveAndRejectPathsReturnUpdatedApplication() throws Exception {
        ApplicationVO approved = new ApplicationVO();
        approved.setId(100L);
        approved.setStatus(4);
        when(applicationService.approve(100L, null)).thenReturn(approved);
        when(applicationService.reject(100L, "材料不完整")).thenReturn(approved);

        mockMvc.perform(put("/api/applications/100/approve")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value(4));
        mockMvc.perform(put("/api/applications/100/reject")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"材料不完整\"}"))
                .andExpect(status().isOk());
        verify(applicationService).approve(100L, null);
        verify(applicationService).reject(100L, "材料不完整");
    }

    @Test
    void batchReviewReturnsPartialResult() throws Exception {
        BatchReviewVO result = new BatchReviewVO(1,
                List.of(new BatchReviewVO.Fail(101L, "当前状态不能审核通过")));
        when(applicationService.batchReview(any())).thenReturn(result);

        mockMvc.perform(post("/api/applications/batch-review")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[100,101],\"action\":\"approve\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.successCount").value(1))
                .andExpect(jsonPath("$.data.failed[0].id").value(101));
    }

    @Test
    void pageReturnsWrapper() throws Exception {
        PageResult<ApplicationVO> page = PageResult.of(2, 1, 10, List.of());
        when(applicationService.page(eq(1L), eq(2), eq(null), eq(1L), eq(10L))).thenReturn(page);

        mockMvc.perform(get("/api/applications?projectId=1&status=2&page=1&size=10")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));
    }

    @Test
    void forbiddenErrorReturns403() throws Exception {
        when(applicationService.detail(99L)).thenThrow(new BizException(403, "无权查看该申请"));

        mockMvc.perform(get("/api/applications/99").header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.msg").value("无权查看该申请"));
    }

    @Test
    void exportCallsExportService() throws Exception {
        doNothing().when(exportService).export(eq(1L), eq(3), eq("计算机24-1"), any());

        mockMvc.perform(get("/api/applications/export?projectId=1&status=3&className=计算机24-1")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk());
        verify(exportService).export(eq(1L), eq(3), eq("计算机24-1"), any());
    }

    @Test
    void exportForbiddenWhenServiceRejects() throws Exception {
        doThrow(new BizException(403, "无权执行该操作"))
                .when(exportService).export(any(), any(), any(), any());

        mockMvc.perform(get("/api/applications/export?projectId=1")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void materialZipCallsFileService() throws Exception {
        ApplicationVO vo = new ApplicationVO();
        vo.setId(100L);
        when(applicationService.detail(100L)).thenReturn(vo);
        doNothing().when(fileService).zipMaterials(eq(vo), any());

        mockMvc.perform(get("/api/applications/100/materials/zip")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk());
        verify(fileService).zipMaterials(eq(vo), any());
    }
}
