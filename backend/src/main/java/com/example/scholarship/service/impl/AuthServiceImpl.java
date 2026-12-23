package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.dto.CaptchaVO;
import com.example.scholarship.dto.ChangePasswordRequest;
import com.example.scholarship.dto.LoginRequest;
import com.example.scholarship.dto.LoginResponse;
import com.example.scholarship.dto.UserInfo;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.AuthService;
import com.example.scholarship.service.CaptchaService;
import com.example.scholarship.service.LoginRateLimitService;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.OrgService;
import com.example.scholarship.util.JwtUtil;
import com.example.scholarship.util.PasswordPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 登录相关业务：校验账号密码、按 id 查当前用户、本人修改密码。
 */
@Service
public class AuthServiceImpl implements AuthService {

    /** 连续失败达到该次数后，下一次登录必须输入图形验证码 */
    private static final int CAPTCHA_THRESHOLD = 3;
    /** 连续失败达到该次数后锁定账号 */
    private static final int MAX_FAILED_ATTEMPTS = 5;
    /** 锁定时长（分钟） */
    private static final int LOCK_MINUTES = 15;

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder;
    private final OrgService orgService;
    private final OperationLogService operationLogService;
    private final CaptchaService captchaService;
    private final LoginRateLimitService loginRateLimitService;

    public AuthServiceImpl(UserMapper userMapper, JwtUtil jwtUtil, BCryptPasswordEncoder passwordEncoder,
                           OrgService orgService, OperationLogService operationLogService,
                           CaptchaService captchaService, LoginRateLimitService loginRateLimitService) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
        this.orgService = orgService;
        this.operationLogService = operationLogService;
        this.captchaService = captchaService;
        this.loginRateLimitService = loginRateLimitService;
    }

    @Override
    public CaptchaVO getCaptcha(String clientIp) {
        loginRateLimitService.checkCaptchaIp(clientIp);
        return captchaService.generate();
    }

    @Override
    public LoginResponse login(LoginRequest request, String clientIp) {
        // 双维度限流：先 IP 再账号，超限返回 429；防止刷验证码 / 批量撞库 / 少量请求锁账号
        loginRateLimitService.checkLoginIp(clientIp);
        loginRateLimitService.checkLoginAccount(request.getUsername());

        User user = userMapper.selectOne(
                Wrappers.<User>lambdaQuery().eq(User::getUsername, request.getUsername())
        );

        // 用户不存在与密码错误返回同一提示，避免暴露账号是否存在
        if (user == null) {
            throw new BizException(400, "用户名或密码错误");
        }
        LocalDateTime now = LocalDateTime.now();

        // 1) 锁定期内一律拒绝（即使密码正确）
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            long seconds = Duration.between(now, user.getLockedUntil()).getSeconds();
            long minutes = Math.max(1, (seconds + 59) / 60);
            throw new BizException(423, "账号已锁定，请 " + minutes + " 分钟后再试");
        }

        // 锁定到期后重新开始计数
        int failedAttempts = user.getFailedAttempts() == null ? 0 : user.getFailedAttempts();
        if (user.getLockedUntil() != null) {
            failedAttempts = 0;
        }

        // 2) 连续失败达到阈值后要求图形验证码
        if (failedAttempts >= CAPTCHA_THRESHOLD) {
            if (!StringUtils.hasText(request.getCaptchaId()) || !StringUtils.hasText(request.getCaptchaCode())) {
                throw new BizException(400, "请输入验证码");
            }
            if (!captchaService.validate(request.getCaptchaId(), request.getCaptchaCode())) {
                throw new BizException(400, "验证码错误或已失效，请刷新验证码");
            }
        }

        // 3) 校验密码：失败累计次数，第 5 次锁定 15 分钟
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            int attempts = failedAttempts + 1;
            boolean locked = attempts >= MAX_FAILED_ATTEMPTS;
            LambdaUpdateWrapper<User> update = Wrappers.<User>lambdaUpdate()
                    .eq(User::getId, user.getId())
                    .set(User::getFailedAttempts, attempts)
                    .set(User::getLockedUntil, locked ? now.plusMinutes(LOCK_MINUTES) : null);
            userMapper.update(null, update);
            if (locked) {
                throw new BizException(423, "密码错误次数过多，账号已锁定 " + LOCK_MINUTES + " 分钟");
            }
            throw new BizException(400, "用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 1) {
            throw new BizException(403, "账号已停用，请联系管理员");
        }

        // 4) 登录成功：清零失败次数并解除锁定标记
        if (failedAttempts > 0 || user.getLockedUntil() != null) {
            userMapper.update(null, Wrappers.<User>lambdaUpdate()
                    .eq(User::getId, user.getId())
                    .set(User::getFailedAttempts, 0)
                    .set(User::getLockedUntil, null));
        }

        int pwdVersion = user.getPwdVersion() == null ? 0 : user.getPwdVersion();
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(),
                user.getRealName(), user.getRole(), pwdVersion);
        return new LoginResponse(token, user.getRealName(), user.getRole(), needChangePassword(user));
    }

    @Override
    public UserInfo getCurrentUser(Long userId) {
        User user = requireUser(userId);
        UserInfo info = new UserInfo(user.getId(), user.getUsername(), user.getRealName(), user.getRole(),
                user.getStudentNo(), user.getClassName());
        info.setDepartmentId(user.getDepartmentId());
        info.setDepartmentName(orgService.departmentName(user.getDepartmentId()));
        info.setMustChangePassword(needChangePassword(user));
        return info;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = requireUser(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BizException("新密码不能与原密码相同");
        }
        String reason = PasswordPolicy.validate(request.getNewPassword(),
                user.getUsername(), user.getStudentNo());
        if (reason != null) {
            throw new BizException(reason);
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePassword(0);
        user.setPwdVersion((user.getPwdVersion() == null ? 0 : user.getPwdVersion()) + 1);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userMapper.updateById(user);
        operationLogService.record("修改密码", "USER", user.getId(), null, null, null);
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在或已被删除");
        }
        if (user.getStatus() != null && user.getStatus() == 1) {
            throw new BizException(403, "账号已停用，请联系管理员");
        }
        return user;
    }

    private boolean needChangePassword(User user) {
        return user.getMustChangePassword() != null && user.getMustChangePassword() == 1;
    }
}
