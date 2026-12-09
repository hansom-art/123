package com.example.scholarship.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ApplicationExportRow;
import com.example.scholarship.entity.Application;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.ApplicationMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.ExportService;
import com.example.scholarship.util.MaskUtil;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 导出实现：easyexcel 3.3.4，仅管理员；导出公示中 + 已通过，按 R8 排序并脱敏。
 */
@Service
public class ExportServiceImpl implements ExportService {

    private final ApplicationMapper applicationMapper;
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;

    public ExportServiceImpl(ApplicationMapper applicationMapper, ProjectMapper projectMapper,
                             UserMapper userMapper) {
        this.applicationMapper = applicationMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
    }

    @Override
    public void export(Long projectId, HttpServletResponse response) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        if (projectId == null) {
            throw new BizException("projectId 不能为空");
        }
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BizException("评审项目不存在");
        }

        List<Application> applications = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getProjectId, projectId)
                .in(Application::getStatus, 3, 4));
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

        List<ApplicationExportRow> rows = new java.util.ArrayList<>(sorted.size());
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

        String fileName = URLEncoder.encode(project.getName() + "-评审结果.xlsx", StandardCharsets.UTF_8)
                .replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName);
        try {
            EasyExcel.write(response.getOutputStream(), ApplicationExportRow.class)
                    .sheet("评审结果")
                    .doWrite(rows);
        } catch (IOException e) {
            throw new BizException("导出失败：" + e.getMessage());
        }
    }
}
