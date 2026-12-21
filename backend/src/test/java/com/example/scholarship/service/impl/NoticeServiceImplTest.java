package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.NoticeCreateRequest;
import com.example.scholarship.dto.NoticeVO;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.Notice;
import com.example.scholarship.entity.Project;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.HolidayMapper;
import com.example.scholarship.mapper.NoticeMapper;
import com.example.scholarship.mapper.ObjectionMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.NotificationService;
import com.example.scholarship.service.OperationLogService;
import com.example.scholarship.service.PovertyService;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NoticeServiceImplTest {

    @Mock
    private NoticeMapper noticeMapper;
    @Mock
    private ObjectionMapper objectionMapper;
    @Mock
    private ApplicationMapper applicationMapper;
    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private HolidayMapper holidayMapper;
    @Mock
    private OperationLogService operationLogService;
    @Mock
    private PovertyService povertyService;
    @Mock
    private NotificationService notificationService;

    private NoticeServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Notice.class);
        TableInfoHelper.initTableInfo(assistant, Application.class);
        service = new NoticeServiceImpl(noticeMapper, objectionMapper, applicationMapper, projectMapper,
                userMapper, holidayMapper, operationLogService, povertyService, notificationService);
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void createMovesApprovedApplicationsToPublicizing() {
        Project project = new Project();
        project.setId(1L);
        project.setName("测试项目");
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(noticeMapper.selectCount(any())).thenReturn(0L);
        Application approved = new Application();
        approved.setId(100L);
        approved.setProjectId(1L);
        approved.setStudentId(10L);
        approved.setStatus(4);
        when(applicationMapper.selectList(any())).thenReturn(List.of(approved), List.of());
        when(holidayMapper.selectList(any())).thenReturn(List.of());
        when(noticeMapper.insert(any())).thenAnswer(inv -> {
            Notice notice = inv.getArgument(0);
            notice.setId(9L);
            return 1;
        });
        Notice saved = new Notice();
        saved.setId(9L);
        saved.setProjectId(1L);
        saved.setStatus(0);
        when(noticeMapper.selectById(9L)).thenReturn(saved);

        NoticeCreateRequest request = new NoticeCreateRequest();
        request.setProjectId(1L);
        request.setStartDate(LocalDate.of(2026, 12, 7));
        NoticeVO result = service.create(request);

        assertThat(result.getId()).isEqualTo(9L);
        assertThat(result.getStatus()).isZero();
        verify(applicationMapper).update(any(), any());
        verify(operationLogService, times(2)).record(any(), any(), any(), any(), any(), any());
        verify(notificationService).sendToUsers(eq(List.of(10L)), eq("NOTICE_START"), eq("公示开始"),
                org.mockito.ArgumentMatchers.contains("2026-12-07"), eq("NOTICE"), eq(9L));
    }

    @Test
    void createUsesConfiguredPublicityDays() {
        Project project = project();
        project.setPublicityDays(3);
        project.setNeedPublicity(1);
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(noticeMapper.selectCount(any())).thenReturn(0L);
        Application approved = new Application();
        approved.setId(100L);
        approved.setProjectId(1L);
        approved.setStudentId(10L);
        approved.setStatus(4);
        when(applicationMapper.selectList(any())).thenReturn(List.of(approved), List.of());
        when(holidayMapper.selectList(any())).thenReturn(List.of());
        when(noticeMapper.insert(any())).thenAnswer(inv -> {
            Notice notice = inv.getArgument(0);
            notice.setId(9L);
            return 1;
        });
        Notice saved = new Notice();
        saved.setId(9L);
        saved.setProjectId(1L);
        saved.setStatus(0);
        when(noticeMapper.selectById(9L)).thenReturn(saved);
        NoticeCreateRequest request = new NoticeCreateRequest();
        request.setProjectId(1L);
        request.setStartDate(LocalDate.of(2026, 12, 7));

        service.create(request);

        org.mockito.ArgumentCaptor<Notice> captor = org.mockito.ArgumentCaptor.forClass(Notice.class);
        verify(noticeMapper).insert(captor.capture());
        assertThat(captor.getValue().getEndDate()).isEqualTo(LocalDate.of(2026, 12, 10));
    }

    @Test
    void createRejectsProjectWithoutPublicity() {
        Project project = project();
        project.setNeedPublicity(0);
        when(projectMapper.selectById(1L)).thenReturn(project);

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("不需要公示");
    }

    @Test
    void createRejectsWhenActiveNoticeExists() {
        when(projectMapper.selectById(1L)).thenReturn(project());
        when(noticeMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("已有进行中的公示");
    }

    @Test
    void closeRejectsWhenPendingObjections() {
        Notice notice = notice(9L, 0);
        when(noticeMapper.selectById(9L)).thenReturn(notice);
        Application app = new Application();
        app.setId(100L);
        app.setStatus(3);
        when(applicationMapper.selectList(any())).thenReturn(List.of(app));
        when(objectionMapper.selectCount(any())).thenReturn(2L);

        assertThatThrownBy(() -> service.close(9L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("待处理异议");
    }

    @Test
    void closeMovesApplicationsAndEndsNotice() {
        Notice notice = notice(9L, 0);
        when(noticeMapper.selectById(9L)).thenReturn(notice);
        when(applicationMapper.selectList(any())).thenReturn(List.of());
        when(applicationMapper.update(any(), any())).thenReturn(2);

        int updated = service.close(9L);

        assertThat(updated).isEqualTo(2);
        assertThat(notice.getStatus()).isEqualTo(1);
        verify(noticeMapper).updateById(notice);
        verify(operationLogService).record("结束公示", "NOTICE", 9L, 0, 1, null);
    }

    @Test
    void autoCloseExpiredSkipsPendingAndClosesOthers() {
        Notice expired = notice(9L, 0);
        expired.setEndDate(LocalDate.now().minusDays(1));
        when(noticeMapper.selectList(any())).thenReturn(List.of(expired));
        when(applicationMapper.selectList(any())).thenReturn(List.of());
        when(applicationMapper.update(any(), any())).thenReturn(1);

        int count = service.autoCloseExpired();

        assertThat(count).isEqualTo(1);
        assertThat(expired.getStatus()).isEqualTo(1);
    }

    @Test
    void closeWritesPovertyCertificationForPovertyProject() {
        Project project = project();
        project.setProjectType(1);
        Notice notice = notice(9L, 0);
        when(noticeMapper.selectById(9L)).thenReturn(notice);
        when(projectMapper.selectById(1L)).thenReturn(project);
        Application toClose = new Application();
        toClose.setId(100L);
        toClose.setProjectId(1L);
        toClose.setStudentId(10L);
        toClose.setStatus(3);
        toClose.setFinalLevel(1);
        when(applicationMapper.selectList(any())).thenReturn(List.of(toClose));
        when(applicationMapper.update(any(), any())).thenReturn(2);
        when(objectionMapper.selectCount(any())).thenReturn(0L);

        int updated = service.close(9L);

        assertThat(updated).isEqualTo(2);
        verify(povertyService).certify(toClose, project);
    }

    @Test
    void closeNotifiesStudentsWhoseApplicationsClosed() {
        Notice notice = notice(9L, 0);
        when(noticeMapper.selectById(9L)).thenReturn(notice);
        when(applicationMapper.selectList(any())).thenReturn(List.of());
        when(applicationMapper.update(any(), any())).thenReturn(2);
        Application toClose = new Application();
        toClose.setId(100L);
        toClose.setProjectId(1L);
        toClose.setStudentId(10L);
        toClose.setStatus(3);
        when(applicationMapper.selectList(any())).thenReturn(List.of(toClose));
        when(projectMapper.selectById(1L)).thenReturn(project());
        when(objectionMapper.selectCount(any())).thenReturn(0L);

        service.close(9L);

        verify(notificationService).send(eq(10L), eq("NOTICE_END"), eq("公示结束"),
                org.mockito.ArgumentMatchers.contains("测试项目"), eq("NOTICE"), eq(9L));
    }

    private static Project project() {
        Project project = new Project();
        project.setId(1L);
        project.setName("测试项目");
        return project;
    }

    private static Notice notice(Long id, int status) {
        Notice notice = new Notice();
        notice.setId(id);
        notice.setProjectId(1L);
        notice.setStatus(status);
        notice.setEndDate(LocalDate.now().minusDays(1));
        return notice;
    }

    private static NoticeCreateRequest request() {
        NoticeCreateRequest request = new NoticeCreateRequest();
        request.setProjectId(1L);
        return request;
    }
}
