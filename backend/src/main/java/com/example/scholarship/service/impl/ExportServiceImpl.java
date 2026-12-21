package com.example.scholarship.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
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
import com.example.scholarship.service.ExportService;
import com.example.scholarship.util.MaskUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 导出实现：easyexcel 3.3.4，仅管理员；姓名全显、学号脱敏，按 R8 排序。
 */
@Service
public class ExportServiceImpl implements ExportService {

    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ApplicationMapper applicationMapper;
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;
    private final NoticeMapper noticeMapper;

    public ExportServiceImpl(ApplicationMapper applicationMapper, ProjectMapper projectMapper,
                             UserMapper userMapper, NoticeMapper noticeMapper) {
        this.applicationMapper = applicationMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.noticeMapper = noticeMapper;
    }

    @Override
    public void export(Long projectId, Integer status, String className, HttpServletResponse response) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        if (projectId == null) {
            throw new BizException("projectId 不能为空");
        }
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BizException("评审项目不存在");
        }

        String classFilter = StringUtils.hasText(className) ? className.trim() : null;
        List<Application> applications;
        if (classFilter != null) {
            List<Long> studentIds = userMapper.selectList(Wrappers.<User>lambdaQuery()
                            .eq(User::getClassName, classFilter)
                            .eq(User::getRole, Roles.STUDENT)
                            .select(User::getId))
                    .stream().map(User::getId).toList();
            if (studentIds.isEmpty()) {
                applications = List.of();
            } else {
                LambdaQueryWrapper<Application> qw = Wrappers.<Application>lambdaQuery()
                        .eq(Application::getProjectId, projectId)
                        .eq(status != null, Application::getStatus, status)
                        .in(Application::getStudentId, studentIds);
                applications = applicationMapper.selectList(qw);
            }
        } else {
            applications = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                    .eq(Application::getProjectId, projectId)
                    .eq(status != null, Application::getStatus, status));
        }
        if (applications == null) {
            applications = List.of();
        }

        Set<Long> studentIds = applications.stream().map(Application::getStudentId).collect(Collectors.toSet());
        Map<Long, User> students = studentIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        // R8：最终认定等级 A→B→C（未认定最后） → 学号升序
        List<Application> sorted = applications.stream().sorted(Comparator
                .comparingInt((Application a) -> Dicts.difficultyRank(a.getFinalLevel()))
                .thenComparing(a -> {
                    User u = students.get(a.getStudentId());
                    return u == null || u.getStudentNo() == null ? "" : u.getStudentNo();
                })).toList();

        List<ApplicationExportRow> rows = new ArrayList<>(sorted.size());
        int rank = 1;
        for (Application application : sorted) {
            User student = students.get(application.getStudentId());
            ApplicationExportRow row = new ApplicationExportRow();
            row.setRank(rank++);
            row.setName(student == null ? "" : student.getRealName());
            row.setStudentNo(MaskUtil.studentNo(student == null ? null : student.getStudentNo()));
            row.setClassName(student == null ? "" : student.getClassName());
            row.setProjectName(project.getName());
            row.setFinalLevelText(Dicts.difficulty(application.getFinalLevel()));
            row.setStatusText(Dicts.applicationStatus(application.getStatus()));
            rows.add(row);
        }

        String fileName = buildFileName(project.getName() + "-申请导出-"
                + LocalDate.now().format(FILE_DATE) + ".xlsx");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName);
        try {
            EasyExcel.write(response.getOutputStream(), ApplicationExportRow.class)
                    .sheet("申请导出")
                    .doWrite(rows);
        } catch (IOException e) {
            throw new BizException("导出失败：" + e.getMessage());
        }
    }

    @Override
    public void exportNotice(Long noticeId, HttpServletResponse response) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        if (noticeId == null) {
            throw new BizException("noticeId 不能为空");
        }
        Notice notice = noticeMapper.selectById(noticeId);
        if (notice == null) {
            throw new BizException("公示批次不存在");
        }
        Project project = projectMapper.selectById(notice.getProjectId());
        String projectName = project == null ? "公示名单" : project.getName();
        String period = (notice.getStartDate() == null ? "" : notice.getStartDate().format(DATE_FMT))
                + " 至 " + (notice.getEndDate() == null ? "" : notice.getEndDate().format(DATE_FMT));

        List<Application> applications = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getNoticeId, noticeId));
        if (applications == null) {
            applications = List.of();
        }
        Set<Long> studentIds = applications.stream().map(Application::getStudentId).collect(Collectors.toSet());
        Map<Long, User> students = studentIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<Application> sorted = applications.stream().sorted(Comparator
                .comparingInt((Application a) -> Dicts.difficultyRank(a.getFinalLevel()))
                .thenComparing(a -> {
                    User u = students.get(a.getStudentId());
                    return u == null || u.getStudentNo() == null ? "" : u.getStudentNo();
                })).toList();

        List<NoticeExportRow> rows = new ArrayList<>(sorted.size());
        for (Application application : sorted) {
            User student = students.get(application.getStudentId());
            NoticeExportRow row = new NoticeExportRow();
            row.setProjectName(projectName);
            row.setPeriod(period);
            row.setName(student == null ? "" : student.getRealName());
            row.setStudentNo(MaskUtil.studentNo(student == null ? null : student.getStudentNo()));
            row.setClassName(student == null ? "" : student.getClassName());
            row.setFinalLevelText(Dicts.difficulty(application.getFinalLevel()));
            row.setStatusText(Dicts.applicationStatus(application.getStatus()));
            rows.add(row);
        }

        String fileName = buildFileName(projectName + "-公示名单-"
                + LocalDate.now().format(FILE_DATE) + ".xlsx");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName);
        try {
            EasyExcel.write(response.getOutputStream(), NoticeExportRow.class)
                    .sheet("公示名单")
                    .doWrite(rows);
        } catch (IOException e) {
            throw new BizException("导出失败：" + e.getMessage());
        }
    }

    private String buildFileName(String raw) {
        return URLEncoder.encode(raw, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
