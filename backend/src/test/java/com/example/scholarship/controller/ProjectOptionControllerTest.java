package com.example.scholarship.controller;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ProjectOptionVO;
import com.example.scholarship.entity.User;
import com.example.scholarship.interceptor.JwtInterceptor;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.ProjectOptionService;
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

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProjectOptionController.class)
@Import(JwtInterceptor.class)
class ProjectOptionControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private ProjectOptionService projectOptionService;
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
    void listSuccessReturnsOptions() throws Exception {
        ProjectOptionVO vo = new ProjectOptionVO();
        vo.setId(1L);
        vo.setOptionType(2);
        vo.setLabel("国家助学金一等");
        vo.setAmount(new BigDecimal("4500"));
        when(projectOptionService.list(2)).thenReturn(List.of(vo));

        mockMvc.perform(get("/api/project-options")
                        .param("optionType", "2")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].label").value("国家助学金一等"))
                .andExpect(jsonPath("$.data[0].amount").value(4500));
    }

    @Test
    void createSuccessReturnsOption() throws Exception {
        ProjectOptionVO vo = new ProjectOptionVO();
        vo.setId(9L);
        vo.setOptionType(1);
        vo.setLabel("校级奖学金");
        when(projectOptionService.create(any())).thenReturn(vo);

        mockMvc.perform(post("/api/project-options")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"optionType\":1,\"label\":\"校级奖学金\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(9))
                .andExpect(jsonPath("$.data.optionType").value(1));
    }

    @Test
    void createValidationFailureReturns400() throws Exception {
        mockMvc.perform(post("/api/project-options")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"optionType\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.msg").value("选项名称不能为空"));
    }

    @Test
    void updateSuccessReturnsOption() throws Exception {
        ProjectOptionVO vo = new ProjectOptionVO();
        vo.setId(5L);
        vo.setOptionType(2);
        vo.setLabel("国家助学金二等");
        vo.setAmount(new BigDecimal("3500"));
        when(projectOptionService.update(eq(5L), any())).thenReturn(vo);

        mockMvc.perform(put("/api/project-options/5")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\":\"国家助学金二等\",\"amount\":3500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value(3500));
    }

    @Test
    void deleteSuccessAndForbidden() throws Exception {
        mockMvc.perform(delete("/api/project-options/7")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        verify(projectOptionService).delete(7L);

        org.mockito.Mockito.doThrow(new BizException(403, "无权执行该操作"))
                .when(projectOptionService).delete(8L);
        mockMvc.perform(delete("/api/project-options/8")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.msg").value("无权执行该操作"));
    }

    @Test
    void listWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/project-options"))
                .andExpect(status().isUnauthorized());
    }
}
