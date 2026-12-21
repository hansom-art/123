package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.dto.ChangePasswordRequest;
import com.example.scholarship.dto.LoginRequest;
import com.example.scholarship.dto.LoginResponse;
import com.example.scholarship.dto.UserInfo;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.AuthService;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.OrgService;
import com.example.scholarship.util.JwtUtil;
import com.example.scholarship.util.PasswordPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 登录相关业务：校验账号密码、按 id 查当前用户、本人修改密码。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder;
    private final OrgService orgService;
    private final OperationLogService operationLogService;

    public AuthServiceImpl(UserMapper userMapper, JwtUtil jwtUtil, BCryptPasswordEncoder passwordEncoder,
                           OrgService orgService, OperationLogService operationLogService) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
        this.orgService = orgService;
        this.operationLogService = operationLogService;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        User user = userMapper.selectOne(
                Wrappers.<User>lambdaQuery().eq(User::getUsername, request.getUsername())
        );

        // 用户不存在与密码错误返回同一提示，避免暴露账号是否存在
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BizException(400, "用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 1) {
            throw new BizException(403, "账号已停用，请联系管理员");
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
