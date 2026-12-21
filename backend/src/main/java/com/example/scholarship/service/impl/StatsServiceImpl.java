package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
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
import com.example.scholarship.service.StatsService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 统计看板实现：数据量按班级/申请级别（几十到几百条），
 * 统一用现有 Mapper 拉取后在内存聚合，不新增自定义 SQL，避免引入 XML 映射写法。
 */
@Service
public class StatsServiceImpl implements StatsService {

    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;
    private final ApplicationMapper applicationMapper;
    private final QuotaMapper quotaMapper;
    private final PovertyCertMapper povertyCertMapper;
    private final ClassInfoMapper classInfoMapper;
    private final DepartmentMapper departmentMapper;

    public StatsServiceImpl(ProjectMapper projectMapper, UserMapper userMapper,
                            ApplicationMapper applicationMapper, QuotaMapper quotaMapper,
                            PovertyCertMapper povertyCertMapper, ClassInfoMapper classInfoMapper,
                            DepartmentMapper departmentMapper) {
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.applicationMapper = applicationMapper;
        this.quotaMapper = quotaMapper;
        this.povertyCertMapper = povertyCertMapper;
        this.classInfoMapper = classInfoMapper;
        this.departmentMapper = departmentMapper;
    }

    @Override
    public StatsVO dashboard(Long projectId) {
        Integer role = UserContext.getRole();
        Roles.check(role, Roles.COUNSELOR, Roles.ADMIN);

        User me = userMapper.selectById(UserContext.getUserId());
        if (me == null) {
            throw new BizException(401, "用户不存在或已被删除");
        }

        // 辅导员只能看本系；管理员不限
        Long scopeDeptId = null;
        if (role == Roles.COUNSELOR) {
            if (me.getDepartmentId() == null) {
                throw new BizException("当前辅导员未绑定系，请联系管理员维护组织架构");
            }
            scopeDeptId = me.getDepartmentId();
        }

        Project project = null;
        if (projectId != null) {
            project = projectMapper.selectById(projectId);
            if (project == null) {
                throw new BizException("评审项目不存在");
            }
        }

        List<Department> departments = departmentMapper.selectList(
                Wrappers.<Department>lambdaQuery().orderByAsc(Department::getId));
        List<ClassInfo> classes = classInfoMapper.selectList(
                Wrappers.<ClassInfo>lambdaQuery().orderByAsc(ClassInfo::getClassName));

        Map<Long, String> deptNames = new HashMap<>();
        for (Department department : departments) {
            deptNames.put(department.getId(), department.getName());
        }

        // 班级 → 系；未登记班级的学生不进统计
        Map<String, Long> classDept = new HashMap<>();
        for (ClassInfo info : classes) {
            classDept.put(info.getClassName(), info.getDepartmentId());
        }

        // 学生范围：role=0 且班级已挂系；辅导员再按本系裁剪
        // CR-2026-009：学生数只统计未停用学生；停用学生的历史申请与认定仍按 studentClass 计入
        List<User> students = userMapper.selectList(
                Wrappers.<User>lambdaQuery().eq(User::getRole, Roles.STUDENT));
        Map<Long, String> studentClass = new HashMap<>();
        Map<String, Long> studentCountByClass = new HashMap<>();
        Map<Long, Long> studentCountByDept = new HashMap<>();
        long activeStudentTotal = 0;
        for (User student : students) {
            String className = student.getClassName();
            if (!StringUtils.hasText(className)) {
                continue;
            }
            Long deptId = classDept.get(className);
            if (deptId == null) {
                continue;
            }
            if (scopeDeptId != null && !scopeDeptId.equals(deptId)) {
                continue;
            }
            studentClass.put(student.getId(), className);
            boolean disabled = student.getStatus() != null && student.getStatus() == 1;
            if (!disabled) {
                activeStudentTotal++;
                studentCountByClass.merge(className, 1L, Long::sum);
                studentCountByDept.merge(deptId, 1L, Long::sum);
            }
        }

        // 申请范围：按项目过滤后，再按学生范围裁剪
        List<Application> applications = applicationMapper.selectList(
                Wrappers.<Application>lambdaQuery()
                        .eq(projectId != null, Application::getProjectId, projectId));
        Map<String, long[]> classAgg = new HashMap<>();   // [申请数, 已通过]
        Map<Long, long[]> deptAgg = new HashMap<>();      // [申请数, 已通过]
        long[] statusCount = new long[6];
        long applicationTotal = 0;
        for (Application application : applications) {
            String className = studentClass.get(application.getStudentId());
            if (className == null) {
                continue;
            }
            int status = application.getStatus() == null ? -1 : application.getStatus();
            if (status >= 0 && status <= 5) {
                statusCount[status]++;
            }
            applicationTotal++;

            long[] classRow = classAgg.computeIfAbsent(className, k -> new long[2]);
            classRow[0]++;
            if (status == 4) {
                classRow[1]++;
            }

            Long deptId = classDept.get(className);
            long[] deptRow = deptAgg.computeIfAbsent(deptId, k -> new long[2]);
            deptRow[0]++;
            if (status == 4) {
                deptRow[1]++;
            }
        }

        // 名额范围：同上；单项目时记录下达时手填的系人数
        List<Quota> quotas = quotaMapper.selectList(
                Wrappers.<Quota>lambdaQuery().eq(projectId != null, Quota::getProjectId, projectId));
        Map<Long, long[]> quotaAgg = new HashMap<>();     // [名额, 已用]
        Map<Long, Integer> declaredByDept = new HashMap<>();
        for (Quota quota : quotas) {
            Long deptId = quota.getDepartmentId();
            if (deptId == null) {
                continue;
            }
            if (scopeDeptId != null && !scopeDeptId.equals(deptId)) {
                continue;
            }
            long[] quotaRow = quotaAgg.computeIfAbsent(deptId, k -> new long[2]);
            quotaRow[0] += quota.getQuotaNum() == null ? 0 : quota.getQuotaNum();
            quotaRow[1] += quota.getUsedNum() == null ? 0 : quota.getUsedNum();
            if (projectId != null) {
                declaredByDept.put(deptId, quota.getStudentCount());
            }
        }

        // 认定分布：取最新学年（与「认定取最近一条」的现有口径一致）
        List<PovertyCert> certs = povertyCertMapper.selectList(null);
        String latestYear = certs.stream()
                .map(PovertyCert::getAcademicYear)
                .filter(Objects::nonNull)
                .max(String::compareTo)
                .orElse(null);
        Map<Long, Integer> levelByStudent = new HashMap<>();
        if (latestYear != null) {
            for (PovertyCert cert : certs) {
                if (latestYear.equals(cert.getAcademicYear()) && cert.getStudentId() != null) {
                    levelByStudent.put(cert.getStudentId(), cert.getLevel() == null ? 0 : cert.getLevel());
                }
            }
        }
        Map<String, long[]> certByClass = new HashMap<>(); // [A, B, C]
        for (Map.Entry<Long, String> entry : studentClass.entrySet()) {
            Integer level = levelByStudent.get(entry.getKey());
            if (level == null || level < 1 || level > 3) {
                continue;
            }
            certByClass.computeIfAbsent(entry.getValue(), k -> new long[3])[level - 1]++;
        }

        StatsVO vo = new StatsVO();
        vo.setProjectId(project == null ? null : project.getId());
        vo.setProjectName(project == null ? "全部项目" : project.getName());
        vo.setProjectStatusText(project == null ? "跨项目汇总" : Dicts.projectStatus(project.getStatus()));

        long quotaTotal = quotaAgg.values().stream().mapToLong(row -> row[0]).sum();
        long quotaUsed = quotaAgg.values().stream().mapToLong(row -> row[1]).sum();

        StatsVO.Summary summary = new StatsVO.Summary();
        summary.setStudentTotal(activeStudentTotal);
        summary.setApplicationTotal(applicationTotal);
        summary.setSubmittedTotal(statusCount[0]);
        summary.setPendingTotal(statusCount[2]);
        summary.setPublicizingTotal(statusCount[3]);
        summary.setApprovedTotal(statusCount[4]);
        summary.setRejectedTotal(statusCount[5]);
        summary.setQuotaTotal(quotaTotal);
        summary.setQuotaUsed(quotaUsed);
        summary.setUsageRate(rate(quotaUsed, quotaTotal));
        vo.setSummary(summary);

        List<StatsVO.DepartmentRow> departmentRows = new ArrayList<>();
        for (Department department : departments) {
            if (scopeDeptId != null && !scopeDeptId.equals(department.getId())) {
                continue;
            }
            StatsVO.DepartmentRow row = new StatsVO.DepartmentRow();
            row.setDepartmentId(department.getId());
            row.setDepartmentName(department.getName());
            row.setStudentCount(studentCountByDept.getOrDefault(department.getId(), 0L));
            row.setDeclaredStudentCount(declaredByDept.get(department.getId()));
            long[] quotaRow = quotaAgg.getOrDefault(department.getId(), new long[2]);
            row.setQuotaNum(quotaRow[0]);
            row.setUsedNum(quotaRow[1]);
            row.setUsageRate(rate(quotaRow[1], quotaRow[0]));
            long[] appRow = deptAgg.getOrDefault(department.getId(), new long[2]);
            row.setApplicationCount(appRow[0]);
            row.setApprovedCount(appRow[1]);
            departmentRows.add(row);
        }
        vo.setDepartments(departmentRows);

        List<StatsVO.ClassRow> classRows = new ArrayList<>();
        for (ClassInfo info : classes) {
            if (scopeDeptId != null && !scopeDeptId.equals(info.getDepartmentId())) {
                continue;
            }
            StatsVO.ClassRow row = new StatsVO.ClassRow();
            row.setClassName(info.getClassName());
            row.setDepartmentName(deptNames.getOrDefault(info.getDepartmentId(), ""));
            row.setStudentCount(studentCountByClass.getOrDefault(info.getClassName(), 0L));
            long[] appRow = classAgg.getOrDefault(info.getClassName(), new long[2]);
            row.setApplicationCount(appRow[0]);
            row.setApprovedCount(appRow[1]);
            long[] certRow = certByClass.getOrDefault(info.getClassName(), new long[3]);
            row.setCertA(certRow[0]);
            row.setCertB(certRow[1]);
            row.setCertC(certRow[2]);
            classRows.add(row);
        }
        vo.setClasses(classRows);

        List<StatsVO.StatusCount> statusCounts = new ArrayList<>();
        for (int status : new int[]{0, 2, 3, 4, 5}) {
            statusCounts.add(new StatsVO.StatusCount(status, Dicts.applicationStatus(status), statusCount[status]));
        }
        vo.setStatusCounts(statusCounts);
        return vo;
    }

    /** 百分比（四舍五入整数）；分母为 0 返回 null，前端显示「—」 */
    private static Integer rate(long used, long total) {
        if (total <= 0) {
            return null;
        }
        return (int) Math.round(used * 100.0 / total);
    }
}
