package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.BatchResetPasswordRequest;
import com.example.scholarship.dto.BatchStatusRequest;
import com.example.scholarship.dto.ResetPasswordRequest;
import com.example.scholarship.dto.UserClassRequest;
import com.example.scholarship.dto.UserStatusRequest;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.ClassInfo;
import com.example.scholarship.entity.Department;
import com.example.scholarship.entity.Objection;
import com.example.scholarship.entity.PovertyCert;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.ClassInfoMapper;
import com.example.scholarship.mapper.DepartmentMapper;
import com.example.scholarship.mapper.ObjectionMapper;
import com.example.scholarship.mapper.PovertyCertMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.OperationLogService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private ClassInfoMapper classInfoMapper;
    @Mock
    private ApplicationMapper applicationMapper;
    @Mock
    private ObjectionMapper objectionMapper;
    @Mock
    private PovertyCertMapper povertyCertMapper;
    @Mock
    private DepartmentMapper departmentMapper;
    @Mock
    private BCryptPasswordEncoder passwordEncoder;
    @Mock
    private OperationLogService operationLogService;
    @Mock
    private PlatformTransactionManager transactionManager;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, ClassInfo.class);
        TableInfoHelper.initTableInfo(assistant, Application.class);
        TableInfoHelper.initTableInfo(assistant, Objection.class);
        TableInfoHelper.initTableInfo(assistant, PovertyCert.class);
        TableInfoHelper.initTableInfo(assistant, Department.class);
        service = new UserServiceImpl(userMapper, classInfoMapper, applicationMapper, objectionMapper,
                povertyCertMapper, departmentMapper, passwordEncoder, operationLogService, transactionManager);
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void transferChangesClassAndWritesLog() {
        User user = student(4L, "2224012103", "计算机24-1");
        when(userMapper.selectById(4L)).thenReturn(user);
        when(classInfoMapper.selectCount(any())).thenReturn(1L);

        UserClassRequest request = new UserClassRequest();
        request.setClassName("计算机24-2");
        var result = service.transferClass(4L, request);

        assertThat(result.getClassName()).isEqualTo("计算机24-2");
        verify(userMapper).updateById(user);
        verify(operationLogService).record("学生转班", "USER", 4L, null, null,
                "计算机24-1 -> 计算机24-2");
    }

    @Test
    void transferRejectsUnknownClass() {
        when(userMapper.selectById(4L)).thenReturn(student(4L, "2224012103", "计算机24-1"));
        when(classInfoMapper.selectCount(any())).thenReturn(0L);

        UserClassRequest request = new UserClassRequest();
        request.setClassName("不存在班");
        assertThatThrownBy(() -> service.transferClass(4L, request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("目标班级不存在");
    }

    @Test
    void updateStatusDisablesStudent() {
        User user = student(4L, "2224012103", "计算机24-1");
        when(userMapper.selectById(4L)).thenReturn(user);

        UserStatusRequest request = new UserStatusRequest();
        request.setStatus(1);
        var result = service.updateStatus(4L, request);

        assertThat(result.getStatus()).isEqualTo(1);
        assertThat(result.getStatusText()).isEqualTo("停用");
        verify(operationLogService).record("停用学生", "USER", 4L, 0, 1, null);
    }

    @Test
    void deleteRejectsStudentWithHistory() {
        when(userMapper.selectById(4L)).thenReturn(student(4L, "2224012103", "计算机24-1"));
        when(applicationMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteStudent(4L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不能删除");
    }

    @Test
    void deleteRemovesStudentWithoutHistory() {
        when(userMapper.selectById(4L)).thenReturn(student(4L, "2224012103", "计算机24-1"));
        when(applicationMapper.selectCount(any())).thenReturn(0L);
        when(objectionMapper.selectCount(any())).thenReturn(0L);
        when(povertyCertMapper.selectCount(any())).thenReturn(0L);

        service.deleteStudent(4L);

        verify(userMapper).deletePhysical(4L);
        verify(operationLogService).record("删除学生", "USER", 4L, null, null, "2224012103");
    }

    @Test
    void pageAccountsReturnsStudentRecords() {
        Page<User> page = new Page<>(1, 10);
        page.setRecords(List.of(student(4L, "2224012103", "计算机24-1")));
        page.setTotal(1);
        when(userMapper.selectPage(any(), any())).thenReturn(page);

        var result = service.pageAccounts("2224", "计算机24-1", 0, 0, 1, 10);

        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().get(0).getStatusText()).isEqualTo("正常");
    }

    @Test
    void pageAccountsListsCounselorsWithDepartment() {
        User counselor = new User();
        counselor.setId(7L);
        counselor.setUsername("teacher01");
        counselor.setRealName("张老师");
        counselor.setRole(Roles.COUNSELOR);
        counselor.setDepartmentId(1L);
        counselor.setStatus(0);
        Page<User> page = new Page<>(1, 10);
        page.setRecords(List.of(counselor));
        page.setTotal(1);
        when(userMapper.selectPage(any(), any())).thenReturn(page);
        Department dept = new Department();
        dept.setId(1L);
        dept.setName("计算机系");
        when(departmentMapper.selectById(1L)).thenReturn(dept);

        var result = service.pageAccounts(null, null, null, 2, 1, 10);

        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().get(0).getUsername()).isEqualTo("teacher01");
        assertThat(result.getRecords().get(0).getDepartmentName()).isEqualTo("计算机系");
    }

    @Test
    void resetStudentPasswordToDefault() {
        User user = student(4L, "2224012103", "计算机24-1");
        user.setFailedAttempts(5);
        user.setLockedUntil(java.time.LocalDateTime.now().plusMinutes(10));
        when(userMapper.selectById(4L)).thenReturn(user);
        when(passwordEncoder.encode("123456")).thenReturn("defaultHash");

        var result = service.resetPassword(4L, new ResetPasswordRequest());

        assertThat(result.getUsername()).isEqualTo("2224012103");
        assertThat(user.getPassword()).isEqualTo("defaultHash");
        assertThat(user.getMustChangePassword()).isEqualTo(1);
        assertThat(user.getPwdVersion()).isEqualTo(1);
        assertThat(user.getFailedAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
        verify(userMapper).updateById(user);
        verify(operationLogService).record("重置密码", "USER", 4L, null, null, "重置为默认密码");
    }

    @Test
    void resetCounselorPasswordWithCustomPassword() {
        User counselor = new User();
        counselor.setId(7L);
        counselor.setUsername("teacher03");
        counselor.setRealName("王老师");
        counselor.setRole(Roles.COUNSELOR);
        counselor.setStatus(0);
        counselor.setPwdVersion(2);
        when(userMapper.selectById(7L)).thenReturn(counselor);
        when(passwordEncoder.encode("Abc12345")).thenReturn("customHash");
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setNewPassword("Abc12345");

        service.resetPassword(7L, request);

        assertThat(counselor.getPassword()).isEqualTo("customHash");
        assertThat(counselor.getMustChangePassword()).isEqualTo(1);
        assertThat(counselor.getPwdVersion()).isEqualTo(3);
        verify(userMapper).updateById(counselor);
        verify(operationLogService).record("重置密码", "USER", 7L, null, null, "重置为指定密码");
    }

    @Test
    void resetPasswordRejectsAdminAccount() {
        User admin = new User();
        admin.setId(1L);
        admin.setUsername("admin01");
        admin.setRole(Roles.ADMIN);
        when(userMapper.selectById(1L)).thenReturn(admin);

        assertThatThrownBy(() -> service.resetPassword(1L, new ResetPasswordRequest()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只能重置学生或辅导员");
    }

    @Test
    void resetPasswordRejectsWeakCustomPassword() {
        when(userMapper.selectById(4L)).thenReturn(student(4L, "2224012103", "计算机24-1"));
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setNewPassword("123456");

        assertThatThrownBy(() -> service.resetPassword(4L, request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("字母和数字");
    }

    @Test
    void resetPasswordRejectsStudentCaller() {
        UserContext.set(new UserContext.LoginUser(4L, "2224012103", "陈明", Roles.STUDENT));

        assertThatThrownBy(() -> service.resetPassword(4L, new ResetPasswordRequest()))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }

    @Test
    void counselorResetsOwnDepartmentStudent() {
        UserContext.set(new UserContext.LoginUser(7L, "teacher01", "张老师", Roles.COUNSELOR));
        User counselor = counselor(7L, "teacher01", 1L);
        when(userMapper.selectById(7L)).thenReturn(counselor);
        User user = student(4L, "2224012103", "计算机24-1");
        when(userMapper.selectById(4L)).thenReturn(user);
        when(classInfoMapper.selectOne(any())).thenReturn(clazz(4L, "计算机24-1", 1L));
        when(passwordEncoder.encode("123456")).thenReturn("defaultHash");

        service.resetPassword(4L, new ResetPasswordRequest());

        assertThat(user.getPassword()).isEqualTo("defaultHash");
        assertThat(user.getMustChangePassword()).isEqualTo(1);
        assertThat(user.getPwdVersion()).isEqualTo(1);
        verify(operationLogService).record("重置密码", "USER", 4L, null, null, "重置为默认密码");
    }

    @Test
    void counselorCannotResetOtherDepartmentStudent() {
        UserContext.set(new UserContext.LoginUser(7L, "teacher01", "张老师", Roles.COUNSELOR));
        when(userMapper.selectById(7L)).thenReturn(counselor(7L, "teacher01", 1L));
        when(userMapper.selectById(4L)).thenReturn(student(4L, "2224012103", "计算机24-1"));
        when(classInfoMapper.selectOne(any())).thenReturn(clazz(4L, "计算机24-1", 2L));

        assertThatThrownBy(() -> service.resetPassword(4L, new ResetPasswordRequest()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只能重置本系学生的密码")
                .extracting("code").isEqualTo(403);
    }

    @Test
    void counselorCannotResetCounselorAccount() {
        UserContext.set(new UserContext.LoginUser(7L, "teacher01", "张老师", Roles.COUNSELOR));
        User target = counselor(8L, "teacher02", 2L);
        when(userMapper.selectById(8L)).thenReturn(target);

        assertThatThrownBy(() -> service.resetPassword(8L, new ResetPasswordRequest()))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }

    @Test
    void unlockResetsFailedAttemptsAndLockedUntil() {
        User target = student(4L, "2224012103", "计算机24-1");
        target.setFailedAttempts(5);
        target.setLockedUntil(java.time.LocalDateTime.now().plusMinutes(10));
        when(userMapper.selectById(4L)).thenReturn(target);

        var result = service.unlockAccount(4L);

        assertThat(result.getLocked()).isFalse();
        assertThat(result.getFailedAttempts()).isZero();
        assertThat(target.getFailedAttempts()).isZero();
        assertThat(target.getLockedUntil()).isNull();
        verify(userMapper).updateById(target);
        verify(operationLogService).record(any(), any(), any(), any(), any(), any());
    }

    @Test
    void unlockRequiresAdmin() {
        UserContext.set(new UserContext.LoginUser(7L, "teacher01", "张老师", Roles.COUNSELOR));

        assertThatThrownBy(() -> service.unlockAccount(4L))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }

    @Test
    void batchResetByAdminResetsAllStudentsInClass() {
        ClassInfo clazz = clazz(5L, "计算机24-1", 1L);
        when(classInfoMapper.selectOne(any())).thenReturn(clazz);
        User s1 = student(4L, "2224012103", "计算机24-1");
        User s2 = student(5L, "2224012104", "计算机24-1");
        s2.setPwdVersion(2);
        s1.setFailedAttempts(4);
        s1.setLockedUntil(java.time.LocalDateTime.now().plusMinutes(5));
        s2.setFailedAttempts(2);
        s2.setLockedUntil(java.time.LocalDateTime.now().plusMinutes(5));
        when(userMapper.selectList(any())).thenReturn(List.of(s1, s2));
        when(passwordEncoder.encode("123456")).thenReturn("defaultHash");
        BatchResetPasswordRequest request = new BatchResetPasswordRequest();
        request.setClassName("计算机24-1");

        var result = service.resetPasswordBatch(request);

        assertThat(result.getClassName()).isEqualTo("计算机24-1");
        assertThat(result.getCount()).isEqualTo(2);
        assertThat(s1.getPassword()).isEqualTo("defaultHash");
        assertThat(s1.getMustChangePassword()).isEqualTo(1);
        assertThat(s1.getPwdVersion()).isEqualTo(1);
        assertThat(s2.getPwdVersion()).isEqualTo(3);
        assertThat(s1.getFailedAttempts()).isZero();
        assertThat(s1.getLockedUntil()).isNull();
        assertThat(s2.getFailedAttempts()).isZero();
        assertThat(s2.getLockedUntil()).isNull();
        verify(userMapper).updateById(s1);
        verify(userMapper).updateById(s2);
        verify(operationLogService).record("批量重置密码", "CLASS", 5L, null, null,
                "计算机24-1：重置 2 人密码");
    }

    @Test
    void batchResetCounselorOwnDepartmentAllowed() {
        UserContext.set(new UserContext.LoginUser(7L, "teacher01", "张老师", Roles.COUNSELOR));
        when(userMapper.selectById(7L)).thenReturn(counselor(7L, "teacher01", 1L));
        when(classInfoMapper.selectOne(any())).thenReturn(clazz(5L, "计算机24-1", 1L));
        when(userMapper.selectList(any())).thenReturn(List.of(student(4L, "2224012103", "计算机24-1")));
        when(passwordEncoder.encode("123456")).thenReturn("defaultHash");
        BatchResetPasswordRequest request = new BatchResetPasswordRequest();
        request.setClassName("计算机24-1");

        var result = service.resetPasswordBatch(request);

        assertThat(result.getCount()).isEqualTo(1);
    }

    @Test
    void batchResetCounselorOtherDepartmentRejected() {
        UserContext.set(new UserContext.LoginUser(7L, "teacher01", "张老师", Roles.COUNSELOR));
        when(userMapper.selectById(7L)).thenReturn(counselor(7L, "teacher01", 1L));
        when(classInfoMapper.selectOne(any())).thenReturn(clazz(6L, "软件24-1", 2L));
        BatchResetPasswordRequest request = new BatchResetPasswordRequest();
        request.setClassName("软件24-1");

        assertThatThrownBy(() -> service.resetPasswordBatch(request))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }

    @Test
    void batchResetRejectsUnknownOrEmptyClass() {
        BatchResetPasswordRequest request = new BatchResetPasswordRequest();
        request.setClassName("不存在班");
        when(classInfoMapper.selectOne(any())).thenReturn(null);
        assertThatThrownBy(() -> service.resetPasswordBatch(request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("班级不存在");

        when(classInfoMapper.selectOne(any())).thenReturn(clazz(5L, "计算机24-1", 1L));
        when(userMapper.selectList(any())).thenReturn(List.of());
        request.setClassName("计算机24-1");
        assertThatThrownBy(() -> service.resetPasswordBatch(request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("没有学生");
    }

    @Test
    void batchResetRejectsStudentCaller() {
        UserContext.set(new UserContext.LoginUser(4L, "2224012103", "陈明", Roles.STUDENT));
        BatchResetPasswordRequest request = new BatchResetPasswordRequest();
        request.setClassName("计算机24-1");

        assertThatThrownBy(() -> service.resetPasswordBatch(request))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }

    @Test
    void pageAccountsCounselorScopedToOwnDepartment() {
        UserContext.set(new UserContext.LoginUser(7L, "teacher01", "张老师", Roles.COUNSELOR));
        when(userMapper.selectById(7L)).thenReturn(counselor(7L, "teacher01", 1L));
        when(classInfoMapper.selectList(any())).thenReturn(List.of(
                clazz(4L, "计算机24-1", 1L), clazz(5L, "计算机24-2", 1L)));
        Page<User> page = new Page<>(1, 10);
        page.setRecords(List.of(student(4L, "2224012103", "计算机24-1")));
        page.setTotal(1);
        when(userMapper.selectPage(any(), any())).thenReturn(page);

        var result = service.pageAccounts(null, null, null, 0, 1, 10);

        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getRecords()).hasSize(1);
    }

    @Test
    void pageAccountsCounselorRejectsRole2AndForeignClass() {
        UserContext.set(new UserContext.LoginUser(7L, "teacher01", "张老师", Roles.COUNSELOR));
        when(userMapper.selectById(7L)).thenReturn(counselor(7L, "teacher01", 1L));
        assertThatThrownBy(() -> service.pageAccounts(null, null, null, 2, 1, 10))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);

        when(classInfoMapper.selectList(any())).thenReturn(List.of(clazz(4L, "计算机24-1", 1L)));
        assertThatThrownBy(() -> service.pageAccounts(null, "软件24-1", null, 0, 1, 10))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }

    @Test
    void batchDisableStudentsByAdmin() {
        when(classInfoMapper.selectOne(any())).thenReturn(clazz(5L, "计算机24-2", 1L));
        User s1 = student(4L, "2224022101", "计算机24-2");
        User s2 = student(5L, "2224022102", "计算机24-2");
        when(userMapper.selectList(any())).thenReturn(List.of(s1, s2));
        BatchStatusRequest request = new BatchStatusRequest();
        request.setClassName("计算机24-2");
        request.setStatus(1);

        var result = service.batchUpdateStatus(request);

        assertThat(result.getCount()).isEqualTo(2);
        assertThat(result.getStatus()).isEqualTo(1);
        assertThat(result.getStatusText()).isEqualTo("停用");
        assertThat(s1.getStatus()).isEqualTo(1);
        assertThat(s2.getStatus()).isEqualTo(1);
        verify(userMapper).updateById(s1);
        verify(userMapper).updateById(s2);
        verify(operationLogService).record("批量停用学生", "CLASS", 5L, null, null,
                "计算机24-2：2 人（班级共 2 人）");
    }

    @Test
    void batchEnableSkipsAlreadyActiveStudents() {
        when(classInfoMapper.selectOne(any())).thenReturn(clazz(5L, "计算机24-2", 1L));
        User disabled = student(4L, "2224022101", "计算机24-2");
        disabled.setStatus(1);
        User active = student(5L, "2224022102", "计算机24-2");
        when(userMapper.selectList(any())).thenReturn(List.of(disabled, active));
        BatchStatusRequest request = new BatchStatusRequest();
        request.setClassName("计算机24-2");
        request.setStatus(0);

        var result = service.batchUpdateStatus(request);

        assertThat(result.getCount()).isEqualTo(1);
        assertThat(result.getStatusText()).isEqualTo("正常");
        assertThat(disabled.getStatus()).isEqualTo(0);
        assertThat(active.getStatus()).isEqualTo(0);
        verify(userMapper).updateById(disabled);
        verify(userMapper, org.mockito.Mockito.never()).updateById(active);
        verify(operationLogService).record("批量启用学生", "CLASS", 5L, null, null,
                "计算机24-2：1 人（班级共 2 人）");
    }

    @Test
    void batchStatusRejectsUnknownOrEmptyClassAndNonAdmin() {
        BatchStatusRequest request = new BatchStatusRequest();
        request.setClassName("不存在班");
        request.setStatus(1);
        when(classInfoMapper.selectOne(any())).thenReturn(null);
        assertThatThrownBy(() -> service.batchUpdateStatus(request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("班级不存在");

        when(classInfoMapper.selectOne(any())).thenReturn(clazz(5L, "计算机24-2", 1L));
        when(userMapper.selectList(any())).thenReturn(List.of());
        request.setClassName("计算机24-2");
        assertThatThrownBy(() -> service.batchUpdateStatus(request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("没有学生");

        UserContext.set(new UserContext.LoginUser(7L, "teacher01", "张老师", Roles.COUNSELOR));
        assertThatThrownBy(() -> service.batchUpdateStatus(request))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
    }

    private static ClassInfo clazz(Long id, String className, Long departmentId) {
        ClassInfo clazz = new ClassInfo();
        clazz.setId(id);
        clazz.setClassName(className);
        clazz.setDepartmentId(departmentId);
        return clazz;
    }

    private static User counselor(Long id, String username, Long departmentId) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRealName("老师");
        user.setRole(Roles.COUNSELOR);
        user.setDepartmentId(departmentId);
        user.setStatus(0);
        return user;
    }

    private static User student(Long id, String username, String className) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRealName("学生");
        user.setStudentNo(username);
        user.setClassName(className);
        user.setRole(Roles.STUDENT);
        user.setStatus(0);
        return user;
    }
}
