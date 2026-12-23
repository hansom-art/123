package com.example.scholarship.controller;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.PageResult;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.BatchResetResultVO;
import com.example.scholarship.dto.UserVO;
import com.example.scholarship.entity.User;
import com.example.scholarship.interceptor.JwtInterceptor;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.UserService;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserController.class)
@Import(JwtInterceptor.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private UserService userService;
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
    void pageAccountsReturnsPage() throws Exception {
        PageResult<UserVO> page = PageResult.of(1, 1, 10, List.of());
        when(userService.pageAccounts(null, null, null, null, 1L, 10L)).thenReturn(page);

        mockMvc.perform(get("/api/users?page=1&size=10").header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));
    }

    @Test
    void resetPasswordSuccess() throws Exception {
        UserVO vo = new UserVO();
        vo.setUsername("2224012103");
        when(userService.resetPassword(eq(4L), any())).thenReturn(vo);

        mockMvc.perform(put("/api/users/4/password")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("2224012103"));
    }

    @Test
    void batchResetSuccess() throws Exception {
        when(userService.resetPasswordBatch(any())).thenReturn(new BatchResetResultVO("计算机24-1", 2));

        mockMvc.perform(post("/api/users/password/reset-batch")
                        .header("Authorization", "Bearer token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"className\":\"计算机24-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(2));
    }

    @Test
    void unlockAccountSuccess() throws Exception {
        UserVO vo = new UserVO();
        vo.setUsername("2224012103");
        vo.setLocked(false);
        when(userService.unlockAccount(4L)).thenReturn(vo);

        mockMvc.perform(put("/api/users/4/unlock").header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locked").value(false));
        verify(userService).unlockAccount(4L);
    }

    @Test
    void importForbiddenReturns403() throws Exception {
        when(userService.importStudents(any())).thenThrow(new BizException(403, "无权执行该操作"));
        MockMultipartFile file = new MockMultipartFile("file", "a.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", new byte[]{1, 2});

        mockMvc.perform(multipart("/api/users/import").file(file)
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    void importTemplateWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/users/import-template"))
                .andExpect(status().isUnauthorized());
    }
}
