package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ObjectionCreateRequest;
import com.example.scholarship.dto.ObjectionHandleRequest;
import com.example.scholarship.dto.ObjectionVO;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.Notice;
import com.example.scholarship.entity.Objection;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.NoticeMapper;
import com.example.scholarship.mapper.ObjectionMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.NotificationService;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.OrgService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ObjectionServiceImplTest {

    @Mock
    private ObjectionMapper objectionMapper;
    @Mock
    private ApplicationMapper applicationMapper;
    @Mock
    private NoticeMapper noticeMapper;
    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private QuotaMapper quotaMapper;
    @Mock
    private OperationLogService operationLogService;
    @Mock
    private OrgService orgService;
    @Mock
    private NotificationService notificationService;

    private ObjectionServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Objection.class);
        TableInfoHelper.initTableInfo(assistant, Application.class);
        TableInfoHelper.initTableInfo(assistant, Quota.class);
        service = new ObjectionServiceImpl(objectionMapper, applicationMapper, noticeMapper, projectMapper,
                userMapper, quotaMapper, operationLogService, orgService, notificationService);
        UserContext.set(new UserContext.LoginUser(10L, "student", "学生", Roles.STUDENT));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void createAcceptsOwnPublicizingApplication() {
        Application app = application(100L, 3, 10L);
        Notice notice = notice(1L, 0);
        when(applicationMapper.selectById(100L)).thenReturn(app);
        when(noticeMapper.selectById(1L)).thenReturn(notice);
        when(objectionMapper.selectCount(any())).thenReturn(0L);
        when(objectionMapper.insert(any())).thenAnswer(inv -> {
            Objection objection = inv.getArgument(0);
            objection.setId(9L);
            return 1;
        });
        Objection saved = new Objection();
        saved.setId(9L);
        saved.setApplicationId(100L);
        saved.setStudentId(10L);
        saved.setStatus(0);
        when(objectionMapper.selectById(9L)).thenReturn(saved);
        when(userMapper.selectById(10L)).thenReturn(user());
        when(projectMapper.selectById(1L)).thenReturn(project());
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        User sameDept = counselor(2L, 1L, 0);
        User otherDept = counselor(3L, 2L, 0);
        User disabled = counselor(4L, 1L, 1);
        when(userMapper.selectList(any())).thenReturn(java.util.List.of(sameDept, otherDept, disabled));

        ObjectionCreateRequest request = new ObjectionCreateRequest();
        request.setApplicationId(100L);
        request.setContent("成绩计算有误");
        ObjectionVO result = service.create(request);

        assertThat(result.getId()).isEqualTo(9L);
        verify(objectionMapper).insert(any());
        verify(operationLogService).record("提交申诉", "OBJECTION", 9L, null, 0, "成绩计算有误");
        verify(notificationService).sendToUsers(eq(List.of(2L)), eq("OBJECTION_SUBMITTED"), eq("新的申诉待处理"),
                org.mockito.ArgumentMatchers.contains("测试项目"), eq("OBJECTION"), eq(9L));
    }

    @Test
    void createRejectsOtherStudentsApplication() {
        when(applicationMapper.selectById(100L)).thenReturn(application(100L, 3, 11L));

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只能对本人的申请");
    }

    @Test
    void createRejectsWhenNotPublicizing() {
        when(applicationMapper.selectById(100L)).thenReturn(application(100L, 2, 10L));

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只有「公示中」");
    }

    @Test
    void handleMaintainsOriginalResult() {
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "张老师", Roles.COUNSELOR));
        Objection objection = objection(9L, 0);
        when(userMapper.selectById(2L)).thenReturn(counselor(2L, 1L, 0));
        when(objectionMapper.selectById(9L)).thenReturn(objection);
        when(applicationMapper.selectById(100L)).thenReturn(application(100L, 3, 10L));
        when(userMapper.selectById(10L)).thenReturn(user());
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        when(projectMapper.selectById(1L)).thenReturn(project());

        ObjectionHandleRequest request = new ObjectionHandleRequest();
        request.setResult(1);
        request.setOpinion("维持原结果");
        ObjectionVO result = service.handle(9L, request);

        assertThat(result.getStatus()).isEqualTo(1);
        verify(operationLogService).record("处理申诉-维持原判", "OBJECTION", 9L, 0, 1, "维持原结果");
        verify(notificationService).send(eq(10L), eq("OBJECTION_HANDLED"), eq("申诉处理结果"),
                org.mockito.ArgumentMatchers.contains("维持原判"), eq("OBJECTION"), eq(9L));
    }

    @Test
    void handleReversesAndReleasesQuota() {
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "张老师", Roles.COUNSELOR));
        Objection objection = objection(9L, 0);
        when(userMapper.selectById(2L)).thenReturn(counselor(2L, 1L, 0));
        when(objectionMapper.selectById(9L)).thenReturn(objection);
        when(applicationMapper.selectById(100L)).thenReturn(application(100L, 3, 10L));
        when(userMapper.selectById(10L)).thenReturn(user());
        when(projectMapper.selectById(1L)).thenReturn(project());
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        Quota quota = new Quota();
        quota.setId(1L);
        when(quotaMapper.selectOne(any())).thenReturn(quota);

        ObjectionHandleRequest request = new ObjectionHandleRequest();
        request.setResult(2);
        request.setOpinion("改判驳回");
        ObjectionVO result = service.handle(9L, request);

        assertThat(result.getStatus()).isEqualTo(2);
        verify(quotaMapper).update(any(), any());
        verify(operationLogService).record("处理申诉-改判", "OBJECTION", 9L, 0, 2, "改判驳回");
        verify(notificationService).send(eq(10L), eq("OBJECTION_HANDLED"), eq("申诉处理结果"),
                org.mockito.ArgumentMatchers.contains("改判"), eq("OBJECTION"), eq(9L));
    }

    @Test
    void handleRejectsOtherDepartment() {
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "张老师", Roles.COUNSELOR));
        when(userMapper.selectById(2L)).thenReturn(counselor(2L, 1L, 0));
        when(objectionMapper.selectById(9L)).thenReturn(objection(9L, 0));
        when(applicationMapper.selectById(100L)).thenReturn(application(100L, 3, 10L));
        when(orgService.departmentOfStudent(10L)).thenReturn(2L);

        ObjectionHandleRequest request = new ObjectionHandleRequest();
        request.setResult(1);
        request.setOpinion("维持原判");

        assertThatThrownBy(() -> service.handle(9L, request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只能处理本系学生的申诉");
    }

    @Test
    void handleRejectsAdmin() {
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
        ObjectionHandleRequest request = new ObjectionHandleRequest();
        request.setResult(1);
        request.setOpinion("维持原判");

        assertThatThrownBy(() -> service.handle(9L, request))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("无权执行该操作");
    }

    @Test
    void listReturnsOnlyOwnDepartment() {
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "张老师", Roles.COUNSELOR));
        when(userMapper.selectById(2L)).thenReturn(counselor(2L, 1L, 0));
        when(objectionMapper.selectList(any())).thenReturn(List.of(objection(9L, 0), objection(11L, 0, 11L)));
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        when(orgService.departmentOfStudent(11L)).thenReturn(2L);
        when(applicationMapper.selectById(100L)).thenReturn(null);
        when(userMapper.selectById(10L)).thenReturn(user());

        List<ObjectionVO> result = service.list(null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(9L);
    }

    @Test
    void listRejectsAdmin() {
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));

        assertThatThrownBy(() -> service.list(null))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("无权执行该操作");
    }

    private static ObjectionCreateRequest request() {
        ObjectionCreateRequest request = new ObjectionCreateRequest();
        request.setApplicationId(100L);
        request.setContent("申诉");
        return request;
    }

    private static Application application(Long id, int status, Long studentId) {
        Application app = new Application();
        app.setId(id);
        app.setProjectId(1L);
        app.setStudentId(studentId);
        app.setNoticeId(1L);
        app.setStatus(status);
        return app;
    }

    private static Notice notice(Long id, int status) {
        Notice notice = new Notice();
        notice.setId(id);
        notice.setStatus(status);
        notice.setStartDate(LocalDate.now().minusDays(1));
        notice.setEndDate(LocalDate.now().plusDays(1));
        return notice;
    }

    private static Objection objection(Long id, int status) {
        return objection(id, status, 10L);
    }

    private static Objection objection(Long id, int status, Long studentId) {
        Objection objection = new Objection();
        objection.setId(id);
        objection.setApplicationId(100L);
        objection.setStudentId(studentId);
        objection.setStatus(status);
        return objection;
    }

    private static User counselor(Long id, Long departmentId, int status) {
        User user = new User();
        user.setId(id);
        user.setRole(Roles.COUNSELOR);
        user.setDepartmentId(departmentId);
        user.setStatus(status);
        return user;
    }

    private static User user() {
        User user = new User();
        user.setId(10L);
        user.setRealName("学生");
        user.setStudentNo("2224052102");
        user.setClassName("计算机24-1");
        return user;
    }

    private static Project project() {
        Project project = new Project();
        project.setId(1L);
        project.setName("测试项目");
        return project;
    }
}
