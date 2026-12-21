package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.StatsVO;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.ClassInfo;
import com.example.scholarship.entity.Department;
import com.example.scholarship.entity.PovertyCert;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.ClassInfoMapper;
import com.example.scholarship.mapper.DepartmentMapper;
import com.example.scholarship.mapper.PovertyCertMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StatsServiceImplTest {

    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private ApplicationMapper applicationMapper;
    @Mock
    private QuotaMapper quotaMapper;
    @Mock
    private PovertyCertMapper povertyCertMapper;
    @Mock
    private ClassInfoMapper classInfoMapper;
    @Mock
    private DepartmentMapper departmentMapper;

    private StatsServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Department.class);
        TableInfoHelper.initTableInfo(assistant, ClassInfo.class);
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, Application.class);
        TableInfoHelper.initTableInfo(assistant, Quota.class);

        service = new StatsServiceImpl(projectMapper, userMapper, applicationMapper, quotaMapper,
                povertyCertMapper, classInfoMapper, departmentMapper);
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void dashboardAggregatesProjectData() {
        User admin = user(1L, "管理员", Roles.ADMIN, null);
        when(userMapper.selectById(1L)).thenReturn(admin);
        when(projectMapper.selectById(1L)).thenReturn(project());
        when(departmentMapper.selectList(any())).thenReturn(List.of(
                department(1L, "计算机系"), department(2L, "软件系")));
        when(classInfoMapper.selectList(any())).thenReturn(List.of(
                classInfo("计算机24-1", 1L), classInfo("软件24-1", 2L)));
        when(userMapper.selectList(any())).thenReturn(List.of(
                user(10L, "学生A", Roles.STUDENT, "计算机24-1"),
                user(11L, "学生B", Roles.STUDENT, "软件24-1"),
                user(12L, "学生C", Roles.STUDENT, null)));
        when(applicationMapper.selectList(any())).thenReturn(List.of(
                application(10L, 4), application(11L, 2), application(12L, 0)));
        when(quotaMapper.selectList(any())).thenReturn(List.of(
                quota(1L, 5, 2, 50), quota(2L, 2, 1, 20)));
        when(povertyCertMapper.selectList(isNull())).thenReturn(List.of(
                cert(10L, "2025-2026", 1), cert(11L, "2025-2026", 2), cert(10L, "2024-2025", 3)));

        StatsVO vo = service.dashboard(1L);

        assertThat(vo.getProjectName()).isEqualTo("测试项目");
        assertThat(vo.getSummary().getStudentTotal()).isEqualTo(2);
        assertThat(vo.getSummary().getApplicationTotal()).isEqualTo(2);
        assertThat(vo.getSummary().getApprovedTotal()).isEqualTo(1);
        assertThat(vo.getSummary().getQuotaTotal()).isEqualTo(7);
        assertThat(vo.getSummary().getQuotaUsed()).isEqualTo(3);
        assertThat(vo.getSummary().getUsageRate()).isEqualTo(43);
        assertThat(vo.getDepartments()).hasSize(2);
        assertThat(vo.getClasses()).hasSize(2);
        assertThat(vo.getStatusCounts()).hasSize(5);
        assertThat(vo.getClasses().get(0).getCertA()).isEqualTo(1);
        assertThat(vo.getClasses().get(1).getCertB()).isEqualTo(1);
    }

    @Test
    void dashboardForCounselorScopesToDepartment() {
        User counselor = user(2L, "辅导员", Roles.COUNSELOR, null);
        counselor.setDepartmentId(1L);
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "辅导员", Roles.COUNSELOR));
        when(userMapper.selectById(2L)).thenReturn(counselor);
        when(departmentMapper.selectList(any())).thenReturn(List.of(
                department(1L, "计算机系"), department(2L, "软件系")));
        when(classInfoMapper.selectList(any())).thenReturn(List.of(
                classInfo("计算机24-1", 1L), classInfo("软件24-1", 2L)));
        when(userMapper.selectList(any())).thenReturn(List.of(
                user(10L, "学生A", Roles.STUDENT, "计算机24-1"),
                user(11L, "学生B", Roles.STUDENT, "软件24-1")));
        when(applicationMapper.selectList(any())).thenReturn(List.of(
                application(10L, 4), application(11L, 2)));
        when(quotaMapper.selectList(any())).thenReturn(List.of(
                quota(1L, 5, 2, 50), quota(2L, 2, 1, 20)));
        when(povertyCertMapper.selectList(isNull())).thenReturn(List.of());

        StatsVO vo = service.dashboard(null);

        assertThat(vo.getProjectName()).isEqualTo("全部项目");
        assertThat(vo.getDepartments()).hasSize(1);
        assertThat(vo.getDepartments().get(0).getDepartmentId()).isEqualTo(1L);
        assertThat(vo.getClasses()).hasSize(1);
        assertThat(vo.getSummary().getApplicationTotal()).isEqualTo(1);
    }

    @Test
    void dashboardExcludesDisabledFromStudentCountButKeepsHistory() {
        User admin = user(1L, "管理员", Roles.ADMIN, null);
        when(userMapper.selectById(1L)).thenReturn(admin);
        when(projectMapper.selectById(1L)).thenReturn(project());
        when(departmentMapper.selectList(any())).thenReturn(List.of(
                department(1L, "计算机系"), department(2L, "软件系")));
        when(classInfoMapper.selectList(any())).thenReturn(List.of(
                classInfo("计算机24-1", 1L), classInfo("软件24-1", 2L)));
        User active = user(10L, "学生A", Roles.STUDENT, "计算机24-1");
        User disabled = user(11L, "学生B", Roles.STUDENT, "软件24-1");
        disabled.setStatus(1);
        when(userMapper.selectList(any())).thenReturn(List.of(active, disabled));
        when(applicationMapper.selectList(any())).thenReturn(List.of(
                application(10L, 4), application(11L, 2)));
        when(quotaMapper.selectList(any())).thenReturn(List.of(
                quota(1L, 5, 2, 50), quota(2L, 2, 1, 20)));
        when(povertyCertMapper.selectList(isNull())).thenReturn(List.of(
                cert(11L, "2025-2026", 2)));

        StatsVO vo = service.dashboard(1L);

        assertThat(vo.getSummary().getStudentTotal()).isEqualTo(1);
        assertThat(vo.getDepartments().get(1).getStudentCount()).isEqualTo(0);
        assertThat(vo.getClasses().get(1).getStudentCount()).isEqualTo(0);
        // 停用学生历史申请与认定仍计入
        assertThat(vo.getSummary().getApplicationTotal()).isEqualTo(2);
        assertThat(vo.getClasses().get(1).getApplicationCount()).isEqualTo(1);
        assertThat(vo.getClasses().get(1).getCertB()).isEqualTo(1);
    }

    private static Project project() {
        Project project = new Project();
        project.setId(1L);
        project.setName("测试项目");
        project.setStatus(1);
        return project;
    }

    private static Department department(Long id, String name) {
        Department department = new Department();
        department.setId(id);
        department.setName(name);
        return department;
    }

    private static ClassInfo classInfo(String name, Long departmentId) {
        ClassInfo info = new ClassInfo();
        info.setClassName(name);
        info.setDepartmentId(departmentId);
        return info;
    }

    private static User user(Long id, String name, int role, String className) {
        User user = new User();
        user.setId(id);
        user.setRealName(name);
        user.setRole(role);
        user.setClassName(className);
        return user;
    }

    private static Application application(Long studentId, int status) {
        Application app = new Application();
        app.setStudentId(studentId);
        app.setProjectId(1L);
        app.setStatus(status);
        return app;
    }

    private static Quota quota(Long departmentId, int quotaNum, int usedNum, int studentCount) {
        Quota quota = new Quota();
        quota.setDepartmentId(departmentId);
        quota.setQuotaNum(quotaNum);
        quota.setUsedNum(usedNum);
        quota.setStudentCount(studentCount);
        return quota;
    }

    private static PovertyCert cert(Long studentId, String year, int level) {
        PovertyCert cert = new PovertyCert();
        cert.setStudentId(studentId);
        cert.setAcademicYear(year);
        cert.setLevel(level);
        return cert;
    }
}
