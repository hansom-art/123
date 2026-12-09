package com.example.scholarship.service.impl;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.entity.ClassInfo;
import com.example.scholarship.entity.Department;
import com.example.scholarship.mapper.ClassInfoMapper;
import com.example.scholarship.mapper.DepartmentMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.OperationLogService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrgServiceImplTest {

    @Mock
    private DepartmentMapper departmentMapper;
    @Mock
    private ClassInfoMapper classInfoMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private QuotaMapper quotaMapper;
    @Mock
    private OperationLogService operationLogService;

    private OrgServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrgServiceImpl(departmentMapper, classInfoMapper, userMapper,
                quotaMapper, operationLogService);
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void deleteClassRejectsWhenStudentsExist() {
        ClassInfo info = new ClassInfo();
        info.setId(1L);
        info.setClassName("计算机24-1");
        when(classInfoMapper.selectById(1L)).thenReturn(info);
        when(userMapper.selectCount(any())).thenReturn(2L);

        assertThatThrownBy(() -> service.deleteClass(1L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("还有 2 名学生");
        verify(classInfoMapper, never()).deletePhysical(1L);
    }

    @Test
    void deleteClassDeletesWhenEmpty() {
        ClassInfo info = new ClassInfo();
        info.setId(1L);
        info.setClassName("计算机24-1");
        when(classInfoMapper.selectById(1L)).thenReturn(info);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(classInfoMapper.deletePhysical(1L)).thenReturn(1);

        service.deleteClass(1L);

        verify(classInfoMapper).deletePhysical(1L);
        verify(operationLogService).record("删除班级", "CLASS", 1L, null, null, "计算机24-1");
    }

    @Test
    void deleteDepartmentRejectsWhenClassExists() {
        when(departmentMapper.selectById(1L)).thenReturn(department());
        when(classInfoMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteDepartment(1L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("1 个班级");
    }

    @Test
    void deleteDepartmentRejectsWhenQuotaExists() {
        when(departmentMapper.selectById(1L)).thenReturn(department());
        when(classInfoMapper.selectCount(any())).thenReturn(0L);
        when(quotaMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteDepartment(1L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("1 条名额");
    }

    @Test
    void deleteDepartmentRejectsWhenCounselorExists() {
        when(departmentMapper.selectById(1L)).thenReturn(department());
        when(classInfoMapper.selectCount(any())).thenReturn(0L);
        when(quotaMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteDepartment(1L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("1 名辅导员");
    }

    @Test
    void deleteDepartmentDeletesWhenEmpty() {
        when(departmentMapper.selectById(1L)).thenReturn(department());
        when(classInfoMapper.selectCount(any())).thenReturn(0L);
        when(quotaMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(departmentMapper.deletePhysical(1L)).thenReturn(1);

        service.deleteDepartment(1L);

        verify(departmentMapper).deletePhysical(1L);
        verify(operationLogService).record("删除系", "DEPARTMENT", 1L, null, null, "测试系");
    }

    private static Department department() {
        Department department = new Department();
        department.setId(1L);
        department.setName("测试系");
        return department;
    }
}
