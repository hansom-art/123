package com.example.scholarship.service.impl;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ApplicationSubmitRequest;
import com.example.scholarship.dto.ApplicationUpdateRequest;
import com.example.scholarship.dto.ApplicationVO;
import com.example.scholarship.dto.BatchReviewRequest;
import com.example.scholarship.dto.BatchReviewVO;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.ProjectField;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.AutoReviewService;
import com.example.scholarship.service.NotificationService;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.OrgService;
import com.example.scholarship.service.PovertyService;
import com.example.scholarship.service.ProjectFieldService;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApplicationServiceImplTest {

    @Mock
    private ApplicationMapper applicationMapper;
    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private QuotaMapper quotaMapper;
    @Mock
    private OperationLogService operationLogService;
    @Mock
    private PovertyService povertyService;
    @Mock
    private OrgService orgService;
    @Mock
    private ProjectFieldService projectFieldService;
    @Mock
    private AutoReviewService autoReviewService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private PlatformTransactionManager transactionManager;

    private ApplicationServiceImpl service;
    private User counselor;
    private User student;
    private Project project;

    @BeforeEach
    void setUp() {
        // 单元测试没有 Spring/MyBatis 上下文，手动初始化 Lambda 元数据缓存
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Application.class);
        TableInfoHelper.initTableInfo(assistant, Quota.class);

        service = new ApplicationServiceImpl(applicationMapper, projectMapper, userMapper, quotaMapper,
                operationLogService, povertyService, orgService, projectFieldService,
                autoReviewService, notificationService, new ObjectMapper(), transactionManager);
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "辅导员", Roles.COUNSELOR));

        counselor = new User();
        counselor.setId(2L);
        counselor.setRealName("辅导员");
        counselor.setDepartmentId(1L);

        student = new User();
        student.setId(10L);
        student.setRealName("测试学生");
        student.setStudentNo("2224052102");
        student.setClassName("计算机24-1");

        project = new Project();
        project.setId(1L);
        project.setName("测试项目");
        project.setProjectType(0);
        project.setStatus(1);
        project.setApplyStart(LocalDateTime.now().minusDays(1));
        project.setApplyEnd(LocalDateTime.now().plusDays(1));

        when(userMapper.selectById(2L)).thenReturn(counselor);
        when(userMapper.selectById(10L)).thenReturn(student);
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void startReviewMovesZeroToTwo() {
        Application app = application(100L, 0);
        Application updated = application(100L, 2);
        when(applicationMapper.selectById(100L)).thenReturn(app, updated);
        when(projectMapper.selectById(1L)).thenReturn(project);

        ApplicationVO result = service.startReview(100L);

        assertThat(result.getStatus()).isEqualTo(2);
        verify(applicationMapper).update(any(), any());
        verify(operationLogService).record("开始审核", "APPLICATION", 100L, 0, 2, null);
    }

    @Test
    void startReviewRejectsWrongStatus() {
        Application app = application(100L, 2);
        when(applicationMapper.selectById(100L)).thenReturn(app);
        when(projectMapper.selectById(1L)).thenReturn(project);

        assertThatThrownBy(() -> service.startReview(100L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只有「已提交」可以开始审核");
    }

    @Test
    void startReviewRejectsCrossDepartment() {
        Application app = application(100L, 0);
        when(applicationMapper.selectById(100L)).thenReturn(app);
        when(orgService.departmentOfStudent(10L)).thenReturn(2L);

        assertThatThrownBy(() -> service.startReview(100L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只能审核本系");
    }

    @Test
    void approveScholarshipConsumesQuota() {
        Application app = application(100L, 2);
        Application updated = application(100L, 4);
        when(applicationMapper.selectById(100L)).thenReturn(app, updated);
        when(projectMapper.selectById(1L)).thenReturn(project);
        Quota quota = new Quota();
        quota.setId(1L);
        quota.setQuotaNum(2);
        quota.setUsedNum(1);
        when(quotaMapper.selectOne(any())).thenReturn(quota);
        when(quotaMapper.update(any(), any())).thenReturn(1);

        ApplicationVO result = service.approve(100L, null);

        assertThat(result.getStatus()).isEqualTo(4);
        verify(quotaMapper).update(any(), any());
        verify(operationLogService).record("审核通过", "APPLICATION", 100L, 2, 4, null);
        verify(notificationService).send(eq(10L), eq("APPLICATION_APPROVED"), eq("审核通过"),
                org.mockito.ArgumentMatchers.contains("测试项目"), eq("APPLICATION"), eq(100L));
    }

    @Test
    void approveScholarshipRejectsWhenQuotaEmpty() {
        Application app = application(100L, 2);
        when(applicationMapper.selectById(100L)).thenReturn(app);
        when(projectMapper.selectById(1L)).thenReturn(project);
        Quota quota = new Quota();
        quota.setId(1L);
        quota.setQuotaNum(2);
        quota.setUsedNum(1);
        when(quotaMapper.selectOne(any())).thenReturn(quota);
        when(quotaMapper.update(any(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.approve(100L, null))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("名额已用完");
        verify(applicationMapper, never()).update(any(), any());
    }

    @Test
    void approvePovertyRequiresFinalLevel() {
        project.setProjectType(1);
        Application app = application(100L, 2);
        when(applicationMapper.selectById(100L)).thenReturn(app);
        when(projectMapper.selectById(1L)).thenReturn(project);

        assertThatThrownBy(() -> service.approve(100L, null))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("必须录入认定等级");
    }

    @Test
    void approvePovertyWithoutPublicityWritesCertificationDirectly() {
        project.setProjectType(1);
        project.setNeedPublicity(0);
        Application app = application(100L, 2);
        Application updated = application(100L, 4);
        updated.setFinalLevel(2);
        when(applicationMapper.selectById(100L)).thenReturn(app, updated);
        when(projectMapper.selectById(1L)).thenReturn(project);

        ApplicationVO result = service.approve(100L, 2);

        assertThat(result.getStatus()).isEqualTo(4);
        verify(povertyService).certify(any(), any());
    }

    @Test
    void approvePovertyWritesLevelAndSkipsQuota() {
        project.setProjectType(1);
        Application app = application(100L, 2);
        Application updated = application(100L, 4);
        updated.setFinalLevel(2);
        when(applicationMapper.selectById(100L)).thenReturn(app, updated);
        when(projectMapper.selectById(1L)).thenReturn(project);

        ApplicationVO result = service.approve(100L, 2);

        assertThat(result.getFinalLevel()).isEqualTo(2);
        assertThat(result.getFinalLevelText()).isEqualTo("B");
        verify(quotaMapper, never()).update(any(), any());
        verify(operationLogService).record("审核通过", "APPLICATION", 100L, 2, 4, "B");
    }

    @Test
    void rejectRequiresOpinion() {
        Application app = application(100L, 2);
        when(applicationMapper.selectById(100L)).thenReturn(app);

        assertThatThrownBy(() -> service.reject(100L, "  "))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("驳回必须填写意见");
    }

    @Test
    void rejectWritesStatusAndOpinion() {
        Application app = application(100L, 2);
        Application updated = application(100L, 5);
        when(applicationMapper.selectById(100L)).thenReturn(app, updated);
        when(projectMapper.selectById(1L)).thenReturn(project);

        ApplicationVO result = service.reject(100L, "材料不完整");

        assertThat(result.getStatus()).isEqualTo(5);
        verify(operationLogService).record("审核驳回", "APPLICATION", 100L, 2, 5, "材料不完整");
        verify(notificationService).send(eq(10L), eq("APPLICATION_REJECTED"), eq("审核驳回"),
                org.mockito.ArgumentMatchers.contains("材料不完整"), eq("APPLICATION"), eq(100L));
    }

    @Test
    void withdrawOnlyAllowsSubmitted() {
        UserContext.set(new UserContext.LoginUser(10L, "student", "学生", Roles.STUDENT));
        Application app = application(100L, 0);
        when(applicationMapper.selectById(100L)).thenReturn(app);

        service.withdraw(100L);

        verify(applicationMapper).deleteById(100L);
        verify(operationLogService).record("撤回申请", "APPLICATION", 100L, 0, null, null);
    }

    @Test
    void withdrawRejectsReviewedStatus() {
        UserContext.set(new UserContext.LoginUser(10L, "student", "学生", Roles.STUDENT));
        Application app = application(100L, 2);
        when(applicationMapper.selectById(100L)).thenReturn(app);

        assertThatThrownBy(() -> service.withdraw(100L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("只有「已提交」");
    }

    @Test
    void autoReviewWritesResultAndLog() {
        Application app = application(100L, 0);
        Application updated = application(100L, 0);
        updated.setAutoReviewStatus(2);
        updated.setAutoReviewReason("本系名额已用完");
        when(applicationMapper.selectById(100L)).thenReturn(app, updated);
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(autoReviewService.review(any(), any(), any()))
                .thenReturn(new AutoReviewService.AutoReviewResult(2, "本系名额已用完"));

        ApplicationVO result = service.autoReview(100L);

        assertThat(result.getAutoReviewStatus()).isEqualTo(2);
        assertThat(result.getAutoReviewReason()).contains("名额");
        org.mockito.ArgumentCaptor<com.baomidou.mybatisplus.core.conditions.Wrapper<Application>> wrapperCaptor =
                org.mockito.ArgumentCaptor.forClass(com.baomidou.mybatisplus.core.conditions.Wrapper.class);
        verify(applicationMapper).update(any(), wrapperCaptor.capture());
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<?> wrapper =
                (com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<?>) wrapperCaptor.getValue();
        assertThat(wrapper.getParamNameValuePairs().values())
                .anyMatch(value -> value instanceof LocalDateTime);
        verify(operationLogService).record(eq("机器预审"), eq("APPLICATION"), eq(100L),
                eq(null), eq(null), eq("预警"));
    }

    @Test
    void submitCreatesApplicationForCurrentStudent() {
        UserContext.set(new UserContext.LoginUser(10L, "student", "学生", Roles.STUDENT));
        when(applicationMapper.selectCount(any())).thenReturn(0L);
        when(projectFieldService.map(1L)).thenReturn(Map.of());
        when(applicationMapper.insert(any())).thenAnswer(inv -> {
            Application app = inv.getArgument(0);
            app.setId(100L);
            return 1;
        });
        when(applicationMapper.selectById(100L)).thenReturn(application(100L, 0));
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(userMapper.selectList(any())).thenReturn(List.of(counselor));

        ApplicationVO result = service.submit(submitRequest("理由"));

        assertThat(result.getId()).isEqualTo(100L);
        verify(applicationMapper).insert(any());
        verify(operationLogService).record("提交申请", "APPLICATION", 100L, null, 0, null);
        verify(notificationService).sendToUsers(eq(List.of(2L)), eq("APPLICATION_SUBMITTED"),
                eq("新的申请待审核"), org.mockito.ArgumentMatchers.contains("测试学生"),
                eq("APPLICATION"), any());
    }

    @Test
    void submitRejectsDuplicateAndMissingReason() {
        UserContext.set(new UserContext.LoginUser(10L, "student", "学生", Roles.STUDENT));
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(applicationMapper.selectCount(any())).thenReturn(1L);
        assertThatThrownBy(() -> service.submit(submitRequest("理由")))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("请勿重复提交");

        when(applicationMapper.selectCount(any())).thenReturn(0L);
        when(projectFieldService.map(1L)).thenReturn(Map.of());
        assertThatThrownBy(() -> service.submit(submitRequest(null)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("请填写申请理由");
    }

    @Test
    void batchReviewReturnsPartialSuccessAndFailDetails() {
        User counselor = new User();
        counselor.setId(2L);
        counselor.setRole(Roles.COUNSELOR);
        counselor.setDepartmentId(1L);
        counselor.setStatus(0);
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "张老师", Roles.COUNSELOR));
        when(userMapper.selectById(2L)).thenReturn(counselor);
        when(userMapper.selectById(10L)).thenReturn(user(10L, "测试学生", Roles.STUDENT));
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        when(projectFieldService.map(1L)).thenReturn(Map.of());
        Application okApp = application(100L, 2);
        okApp.setProjectId(1L);
        okApp.setStudentId(10L);
        Application badApp = application(101L, 5);
        badApp.setProjectId(1L);
        badApp.setStudentId(10L);
        when(applicationMapper.selectById(100L)).thenReturn(okApp);
        when(applicationMapper.selectById(101L)).thenReturn(badApp);
        when(quotaMapper.selectOne(any())).thenReturn(quota(5, 2));
        when(quotaMapper.update(any(), any())).thenReturn(1);
        when(applicationMapper.update(any(), any())).thenReturn(1);
        when(transactionManager.getTransaction(any()))
                .thenReturn(mock(org.springframework.transaction.TransactionStatus.class));

        BatchReviewRequest request = new BatchReviewRequest();
        request.setIds(List.of(100L, 101L));
        request.setAction("approve");
        BatchReviewVO result = service.batchReview(request);

        assertThat(result.getSuccessCount()).isEqualTo(1);
        assertThat(result.getFailed()).hasSize(1);
        assertThat(result.getFailed().get(0).getId()).isEqualTo(101L);
        assertThat(result.getFailed().get(0).getReason()).contains("审核");
        verify(transactionManager, times(2)).getTransaction(any());
        verify(transactionManager, times(1)).commit(any());
        verify(transactionManager, times(1)).rollback(any());
    }

    @Test
    void concurrentApproveOnlyQuotaWinnerSucceeds() throws Exception {
        User counselor = new User();
        counselor.setId(2L);
        counselor.setRole(Roles.COUNSELOR);
        counselor.setDepartmentId(1L);
        counselor.setStatus(0);
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "张老师", Roles.COUNSELOR));
        when(userMapper.selectById(2L)).thenReturn(counselor);
        when(userMapper.selectById(10L)).thenReturn(user(10L, "测试学生", Roles.STUDENT));
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(orgService.departmentOfStudent(10L)).thenReturn(1L);
        when(projectFieldService.map(1L)).thenReturn(Map.of());
        when(applicationMapper.selectById(100L)).thenAnswer(inv -> {
            Application app = application(100L, 2);
            app.setProjectId(1L);
            app.setStudentId(10L);
            return app;
        });
        when(quotaMapper.selectOne(any())).thenReturn(quota(5, 2));
        java.util.concurrent.atomic.AtomicBoolean first = new java.util.concurrent.atomic.AtomicBoolean(true);
        when(quotaMapper.update(any(), any())).thenAnswer(inv -> first.compareAndSet(true, false) ? 1 : 0);
        when(applicationMapper.update(any(), any())).thenReturn(1);

        int threads = 6;
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(threads);
        java.util.concurrent.CountDownLatch ready = new java.util.concurrent.CountDownLatch(threads);
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        java.util.List<java.util.concurrent.Future<String>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                UserContext.set(new UserContext.LoginUser(2L, "teacher01", "张老师", Roles.COUNSELOR));
                ready.countDown();
                try {
                    start.await();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                try {
                    service.approve(100L, null);
                    return "OK";
                } catch (BizException e) {
                    return e.getMessage();
                } finally {
                    UserContext.clear();
                }
            }));
        }
        ready.await();
        start.countDown();
        int success = 0;
        int quotaExhausted = 0;
        java.util.List<String> messages = new java.util.ArrayList<>();
        for (java.util.concurrent.Future<String> future : futures) {
            String result = future.get();
            if ("OK".equals(result)) {
                success++;
            } else {
                messages.add(result);
                if (result.contains("名额已用完")) {
                    quotaExhausted++;
                }
            }
        }
        pool.shutdownNow();

        assertThat(success).as(messages.toString()).isEqualTo(1);
        assertThat(quotaExhausted).as(messages.toString()).isEqualTo(threads - 1);
    }

    @Test
    void submitRejectsInvalidCustomFieldValues() {
        UserContext.set(new UserContext.LoginUser(10L, "student", "学生", Roles.STUDENT));
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(applicationMapper.selectCount(any())).thenReturn(0L);
        when(applicationMapper.insert(any())).thenAnswer(inv -> {
            Application app = inv.getArgument(0);
            app.setId(100L);
            return 1;
        });
        when(applicationMapper.selectById(100L)).thenReturn(application(100L, 0));

        Map<String, ProjectField> config = new java.util.LinkedHashMap<>();
        config.put("c_sel", customField("c_sel", "政治面貌", "select", "[\"群众\",\"共青团员\"]"));
        when(projectFieldService.map(1L)).thenReturn(config);
        assertThatThrownBy(() -> service.submit(submitRequestWithExtra("理由", Map.of("c_sel", "未知"))))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("必须从选项中选择");

        config.clear();
        config.put("c_date", customField("c_date", "申请日期", "date", null));
        when(projectFieldService.map(1L)).thenReturn(config);
        assertThatThrownBy(() -> service.submit(submitRequestWithExtra("理由", Map.of("c_date", "2026-13-40"))))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("必须是合法日期");

        ApplicationVO ok = service.submit(submitRequestWithExtra("理由", Map.of("c_date", "2026-12-21")));
        assertThat(ok.getId()).isEqualTo(100L);
    }

    private static ProjectField customField(String code, String label, String type, String optionsJson) {
        ProjectField field = new ProjectField();
        field.setProjectId(1L);
        field.setFieldCode(code);
        field.setFieldLabel(label);
        field.setFieldType(type);
        field.setOptionsJson(optionsJson);
        field.setMode(2);
        field.setBuiltin(0);
        field.setSortNo(10);
        return field;
    }

    private static ApplicationSubmitRequest submitRequestWithExtra(String reason, Map<String, String> extra) {
        ApplicationSubmitRequest request = submitRequest(reason);
        request.setExtraFields(extra);
        return request;
    }

    @Test
    void submitRejectsOutsideWindow() {
        UserContext.set(new UserContext.LoginUser(10L, "student", "学生", Roles.STUDENT));
        Project notStarted = project;
        notStarted.setStatus(0);
        when(projectMapper.selectById(1L)).thenReturn(notStarted);

        assertThatThrownBy(() -> service.submit(submitRequest("理由")))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("尚未开始");
    }

    @Test
    void updateEditsOwnDraftAndRerunsAutoReview() {
        UserContext.set(new UserContext.LoginUser(10L, "student", "学生", Roles.STUDENT));
        Application app = application(100L, 0);
        when(applicationMapper.selectById(100L)).thenReturn(app, app);
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(projectFieldService.map(1L)).thenReturn(Map.of());

        ApplicationUpdateRequest request = new ApplicationUpdateRequest();
        request.setReason("修改后的理由");
        ApplicationVO result = service.update(100L, request);

        assertThat(result.getId()).isEqualTo(100L);
        verify(applicationMapper).update(any(), any());
        verify(autoReviewService).review(any(), any(), any());
    }

    @Test
    void detailAllowsAdminAndBuildsFormValues() {
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
        when(userMapper.selectById(1L)).thenReturn(user(1L, "管理员", Roles.ADMIN));
        when(applicationMapper.selectById(100L)).thenReturn(application(100L, 0));
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(projectFieldService.map(1L)).thenReturn(Map.of());

        ApplicationVO result = service.detail(100L);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getFormValues()).isNotNull();
    }

    private static Quota quota(int quotaNum, int usedNum) {
        Quota q = new Quota();
        q.setId(1L);
        q.setProjectId(1L);
        q.setDepartmentId(1L);
        q.setQuotaNum(quotaNum);
        q.setUsedNum(usedNum);
        return q;
    }

    private static ApplicationSubmitRequest submitRequest(String reason) {
        ApplicationSubmitRequest request = new ApplicationSubmitRequest();
        request.setProjectId(1L);
        request.setReason(reason);
        return request;
    }

    private static User user(Long id, String name, int role) {
        User user = new User();
        user.setId(id);
        user.setRealName(name);
        user.setRole(role);
        user.setStudentNo("2224052102");
        user.setClassName("计算机24-1");
        return user;
    }

    private static Application application(Long id, int status) {
        Application app = new Application();
        app.setId(id);
        app.setProjectId(1L);
        app.setStudentId(10L);
        app.setStatus(status);
        app.setActiveFlag(1);
        app.setReason("测试理由");
        return app;
    }
}
