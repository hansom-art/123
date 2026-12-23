package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.scholarship.common.BizException;
import com.example.scholarship.dto.CaptchaVO;
import com.example.scholarship.dto.ChangePasswordRequest;
import com.example.scholarship.dto.LoginRequest;
import com.example.scholarship.dto.LoginResponse;
import com.example.scholarship.entity.Department;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.CaptchaService;
import com.example.scholarship.service.LoginRateLimitService;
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

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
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
    @Mock
    private CaptchaService captchaService;
    @Mock
    private LoginRateLimitService loginRateLimitService;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, Department.class);
        service = new AuthServiceImpl(userMapper, jwtUtil, passwordEncoder, orgService, operationLogService,
                captchaService, loginRateLimitService);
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
        LoginResponse response = service.login(request, "127.0.0.1");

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

        assertThatThrownBy(() -> service.login(request, "127.0.0.1"))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }

    @Test
    void loginRejectsWhenAccountIsLocked() {
        User user = user();
        user.setLockedUntil(LocalDateTime.now().plusMinutes(8));
        when(userMapper.selectOne(any())).thenReturn(user);
        LoginRequest request = new LoginRequest();
        request.setUsername("2224012101");
        request.setPassword("123456");

        assertThatThrownBy(() -> service.login(request, "127.0.0.1"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("账号已锁定")
                .extracting("code").isEqualTo(423);
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void fifthFailureLocksAccountForFifteenMinutes() {
        User user = user();
        user.setFailedAttempts(4);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("bad", "oldHash")).thenReturn(false);
        when(captchaService.validate("cid", "ABCD")).thenReturn(true);
        LoginRequest request = new LoginRequest();
        request.setUsername("2224012101");
        request.setPassword("bad");
        request.setCaptchaId("cid");
        request.setCaptchaCode("ABCD");

        assertThatThrownBy(() -> service.login(request, "127.0.0.1"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("账号已锁定 15 分钟")
                .extracting("code").isEqualTo(423);
        verify(userMapper).update(any(), any());
    }

    @Test
    void thirdFailureRequiresCaptchaOnNextLogin() {
        User user = user();
        user.setFailedAttempts(3);
        when(userMapper.selectOne(any())).thenReturn(user);
        LoginRequest request = new LoginRequest();
        request.setUsername("2224012101");
        request.setPassword("123456");

        assertThatThrownBy(() -> service.login(request, "127.0.0.1"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("请输入验证码");

        when(captchaService.validate("cid", "abcd")).thenReturn(false);
        request.setCaptchaId("cid");
        request.setCaptchaCode("abcd");
        assertThatThrownBy(() -> service.login(request, "127.0.0.1"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("验证码错误或已失效");

        when(captchaService.validate("cid2", "wxyz")).thenReturn(true);
        request.setCaptchaId("cid2");
        request.setCaptchaCode("wxyz");
        when(passwordEncoder.matches("123456", "oldHash")).thenReturn(true);
        when(jwtUtil.generateToken(1L, "2224012101", "李小明", 0, 2)).thenReturn("token-2");

        LoginResponse response = service.login(request, "127.0.0.1");

        assertThat(response.getToken()).isEqualTo("token-2");
        verify(userMapper).update(any(), any());
    }

    @Test
    void successfulLoginResetsFailedAttemptsAndExpiredLock() {
        User user = user();
        user.setFailedAttempts(5);
        user.setLockedUntil(LocalDateTime.now().minusMinutes(1));
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("123456", "oldHash")).thenReturn(true);
        when(jwtUtil.generateToken(1L, "2224012101", "李小明", 0, 2)).thenReturn("token-3");
        LoginRequest request = new LoginRequest();
        request.setUsername("2224012101");
        request.setPassword("123456");

        LoginResponse response = service.login(request, "127.0.0.1");

        assertThat(response.getToken()).isEqualTo("token-3");
        verify(captchaService, never()).validate(any(), any());
        verify(userMapper).update(any(), any());
    }

    @Test
    void getCaptchaDelegatesToCaptchaService() {
        CaptchaVO vo = new CaptchaVO("cid", "data:image/svg+xml;base64,AA==");
        when(captchaService.generate()).thenReturn(vo);

        assertThat(service.getCaptcha("127.0.0.1")).isSameAs(vo);
    }

    @Test
    void loginRejectsWhenIpRateLimited() {
        doThrow(new BizException(429, "登录请求过于频繁，请 1 分钟后再试"))
                .when(loginRateLimitService).checkLoginIp("10.0.0.1");
        LoginRequest request = new LoginRequest();
        request.setUsername("admin01");
        request.setPassword("123456");

        assertThatThrownBy(() -> service.login(request, "10.0.0.1"))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(429);
        verify(userMapper, never()).selectOne(any());
        verify(loginRateLimitService, never()).checkLoginAccount(anyString());
    }

    @Test
    void getCaptchaChecksIpRateLimit() {
        CaptchaVO vo = new CaptchaVO("cid", "data:image/svg+xml;base64,AA==");
        when(captchaService.generate()).thenReturn(vo);

        assertThat(service.getCaptcha("10.0.0.2")).isSameAs(vo);
        verify(loginRateLimitService).checkCaptchaIp("10.0.0.2");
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
        assertThat(user.getFailedAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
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
