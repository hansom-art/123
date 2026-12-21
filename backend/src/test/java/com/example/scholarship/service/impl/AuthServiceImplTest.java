package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.scholarship.common.BizException;
import com.example.scholarship.dto.ChangePasswordRequest;
import com.example.scholarship.dto.LoginRequest;
import com.example.scholarship.dto.LoginResponse;
import com.example.scholarship.entity.Department;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.OrgService;
import com.example.scholarship.util.JwtUtil;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceImplTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private BCryptPasswordEncoder passwordEncoder;
    @Mock
    private OrgService orgService;
    @Mock
    private OperationLogService operationLogService;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, Department.class);
        service = new AuthServiceImpl(userMapper, jwtUtil, passwordEncoder, orgService, operationLogService);
    }

    @Test
    void loginReturnsMustChangeFlagAndPwdVersion() {
        User user = user();
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("123456", "oldHash")).thenReturn(true);
        when(jwtUtil.generateToken(1L, "2224012101", "李小明", 0, 2)).thenReturn("token-1");

        LoginRequest request = new LoginRequest();
        request.setUsername("2224012101");
        request.setPassword("123456");
        LoginResponse response = service.login(request);

        assertThat(response.getToken()).isEqualTo("token-1");
        assertThat(response.getMustChangePassword()).isTrue();
        assertThat(response.getRole()).isEqualTo(0);
    }

    @Test
    void loginRejectsDisabledAccount() {
        User user = user();
        user.setStatus(1);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("123456", "oldHash")).thenReturn(true);
        LoginRequest request = new LoginRequest();
        request.setUsername("2224012101");
        request.setPassword("123456");

        assertThatThrownBy(() -> service.login(request))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }

    @Test
    void changePasswordRejectsWrongOldPassword() {
        User user = user();
        when(userMapper.selectById(1L)).thenReturn(user);
        when(passwordEncoder.matches("wrong", "oldHash")).thenReturn(false);

        assertThatThrownBy(() -> service.changePassword(1L, request("wrong", "Abc12345")))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("原密码不正确");
    }

    @Test
    void changePasswordRejectsSameAsOld() {
        User user = user();
        when(userMapper.selectById(1L)).thenReturn(user);
        when(passwordEncoder.matches("Abc12345", "oldHash")).thenReturn(true);

        assertThatThrownBy(() -> service.changePassword(1L, request("Abc12345", "Abc12345")))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不能与原密码相同");
    }

    @Test
    void changePasswordRejectsWeakNewPassword() {
        User user = user();
        when(userMapper.selectById(1L)).thenReturn(user);
        when(passwordEncoder.matches("123456", "oldHash")).thenReturn(true);

        assertThatThrownBy(() -> service.changePassword(1L, request("123456", "12345678")))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("字母和数字");
    }

    @Test
    void changePasswordUpdatesUserAndWritesLog() {
        User user = user();
        when(userMapper.selectById(1L)).thenReturn(user);
        when(passwordEncoder.matches("123456", "oldHash")).thenReturn(true);
        when(passwordEncoder.encode("Abc12345")).thenReturn("newHash");

        service.changePassword(1L, request("123456", "Abc12345"));

        assertThat(user.getPassword()).isEqualTo("newHash");
        assertThat(user.getMustChangePassword()).isEqualTo(0);
        assertThat(user.getPwdVersion()).isEqualTo(3);
        verify(userMapper).updateById(user);
        verify(operationLogService).record("修改密码", "USER", 1L, null, null, null);
    }

    @Test
    void currentUserIncludesMustChangeFlag() {
        User user = user();
        when(userMapper.selectById(1L)).thenReturn(user);

        var info = service.getCurrentUser(1L);

        assertThat(info.getMustChangePassword()).isTrue();
        assertThat(info.getUsername()).isEqualTo("2224012101");
    }

    private static ChangePasswordRequest request(String oldPassword, String newPassword) {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword(oldPassword);
        request.setNewPassword(newPassword);
        return request;
    }

    private static User user() {
        User user = new User();
        user.setId(1L);
        user.setUsername("2224012101");
        user.setPassword("oldHash");
        user.setRealName("李小明");
        user.setRole(0);
        user.setStudentNo("2224012101");
        user.setStatus(0);
        user.setMustChangePassword(1);
        user.setPwdVersion(2);
        return user;
    }
}
