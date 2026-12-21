package com.example.scholarship.service.impl;

import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ApplicationExportRow;
import com.example.scholarship.dto.NoticeExportRow;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.Notice;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.NoticeMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.UserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExportServiceImplTest {

    @Mock
    private ApplicationMapper applicationMapper;
    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private NoticeMapper noticeMapper;

    private ExportServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ExportServiceImpl(applicationMapper, projectMapper, userMapper, noticeMapper);
        UserContext.set(new UserContext.LoginUser(1L, "admin01", "管理员", Roles.ADMIN));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void exportFiltersAndMasksRowsWithDatedFileName() throws Exception {
        Project project = new Project();
        project.setId(1L);
        project.setName("国家奖学金");
        when(projectMapper.selectById(1L)).thenReturn(project);
        when(userMapper.selectList(any())).thenReturn(List.of(student(10L, "2224012101", "张三", "计算机24-1")));
        when(applicationMapper.selectList(any())).thenReturn(List.of(application(100L, 10L, 4, 1)));
        when(userMapper.selectBatchIds(any())).thenReturn(List.of(student(10L, "2224012101", "张三", "计算机24-1")));

        MockHttpServletResponse response = new MockHttpServletResponse();
        service.export(1L, 4, "计算机24-1", response);

        String expectedDate = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String disposition = URLDecoder.decode(response.getHeader("Content-Disposition"), StandardCharsets.UTF_8);
        assertThat(disposition).contains("国家奖学金-申请导出-" + expectedDate + ".xlsx");
        assertThat(response.getContentType()).contains("spreadsheetml");
        assertThat(response.getContentAsByteArray().length).isGreaterThan(0);
    }

    @Test
    void exportRejectsNonAdmin() {
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "辅导员", Roles.COUNSELOR));
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertThatThrownBy(() -> service.export(1L, null, null, response))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("无权");
    }

    @Test
    void exportNoticeIncludesPeriodAndMaskedStudentNo() throws Exception {
        Notice notice = new Notice();
        notice.setId(9L);
        notice.setProjectId(1L);
        notice.setStartDate(LocalDate.of(2026, 12, 21));
        notice.setEndDate(LocalDate.of(2026, 12, 28));
        when(noticeMapper.selectById(9L)).thenReturn(notice);
        Project project = new Project();
        project.setId(1L);
        project.setName("国家奖学金");
        when(projectMapper.selectById(1L)).thenReturn(project);
        Application app = new Application();
        app.setId(100L);
        app.setNoticeId(9L);
        app.setStudentId(10L);
        app.setProjectId(1L);
        app.setStatus(3);
        app.setFinalLevel(1);
        when(applicationMapper.selectList(any())).thenReturn(List.of(app));
        when(userMapper.selectBatchIds(any())).thenReturn(List.of(student(10L, "2224012101", "张三", "计算机24-1")));

        MockHttpServletResponse response = new MockHttpServletResponse();
        service.exportNotice(9L, response);

        String expectedDate = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String disposition = URLDecoder.decode(response.getHeader("Content-Disposition"), StandardCharsets.UTF_8);
        assertThat(disposition).contains("国家奖学金-公示名单-" + expectedDate + ".xlsx");
        assertThat(response.getContentType()).contains("spreadsheetml");
        assertThat(response.getContentAsByteArray().length).isGreaterThan(0);
        assertThat(NoticeExportRow.class.getDeclaredFields().length).isEqualTo(7);
        assertThat(ApplicationExportRow.class.getDeclaredFields().length).isEqualTo(7);
    }

    @Test
    void exportNoticeRejectsTeacher() {
        UserContext.set(new UserContext.LoginUser(2L, "teacher01", "辅导员", Roles.COUNSELOR));
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertThatThrownBy(() -> service.exportNotice(9L, response))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("无权");
    }

    @Test
    void exportNoticeRejectsMissingNotice() {
        when(noticeMapper.selectById(99L)).thenReturn(null);
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertThatThrownBy(() -> service.exportNotice(99L, response))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("公示批次不存在");
    }

    private static User student(Long id, String no, String name, String className) {
        User u = new User();
        u.setId(id);
        u.setStudentNo(no);
        u.setRealName(name);
        u.setClassName(className);
        u.setRole(Roles.STUDENT);
        return u;
    }

    private static Application application(Long id, Long studentId, int status, int finalLevel) {
        Application a = new Application();
        a.setId(id);
        a.setStudentId(studentId);
        a.setProjectId(1L);
        a.setStatus(status);
        a.setFinalLevel(finalLevel);
        return a;
    }
}
