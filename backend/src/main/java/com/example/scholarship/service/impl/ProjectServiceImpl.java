package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ProjectCopyRequest;
import com.example.scholarship.dto.ProjectSaveRequest;
import com.example.scholarship.dto.ProjectVO;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.service.ProjectFieldService;
import com.example.scholarship.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评审项目业务实现。
 * 项目状态流转（决策 #6）：状态由管理员手动推进
 *   0 未开始 -> 0 / 1 申请中
 *   1 申请中 -> 1 / 4 已结束
 *   2 评议中 / 3 公示中 / 4 已结束 阶段 2 不允许修改
 */
@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectMapper projectMapper;
    private final QuotaMapper quotaMapper;
    private final ProjectFieldService projectFieldService;

    public ProjectServiceImpl(ProjectMapper projectMapper, QuotaMapper quotaMapper,
                              ProjectFieldService projectFieldService) {
        this.projectMapper = projectMapper;
        this.quotaMapper = quotaMapper;
        this.projectFieldService = projectFieldService;
    }

    @Override
    public List<ProjectVO> list(String category, Integer status) {
        if (UserContext.getUserId() == null) {
            throw new BizException(401, "未登录，请先登录");
        }

        String categoryFilter = StringUtils.hasText(category) ? category.trim() : null;
        LambdaQueryWrapper<Project> qw = Wrappers.<Project>lambdaQuery()
                .eq(categoryFilter != null, Project::getCategory, categoryFilter)
                .eq(status != null, Project::getStatus, status)
                .orderByDesc(Project::getCreatedAt);

        return projectMapper.selectList(qw).stream().map(this::toVO).toList();
    }

    @Override
    public ProjectVO create(ProjectSaveRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        checkTimeRange(request);

        Project project = new Project();
        project.setName(request.getName().trim());
        project.setCategory(request.getCategory().trim());
        project.setAmount(request.getAmount());
        project.setAmountLabel(normalizeAmountLabel(request.getAmountLabel()));
        project.setTotalQuota(request.getTotalQuota());
        project.setApplyStart(request.getApplyStart());
        project.setApplyEnd(request.getApplyEnd());
        project.setProjectType(checkFlags(request));
        project.setRequirePoverty(request.getRequirePoverty() == null ? 0 : request.getRequirePoverty());
        int[] publicity = resolvePublicity(request, 5, 1);
        project.setPublicityDays(publicity[0]);
        project.setNeedPublicity(publicity[1]);
        // 新建一律从未开始起步，避免绕过状态机直接开申请
        project.setStatus(0);
        projectMapper.insert(project);
        projectFieldService.save(project.getId(), request.getFields(),
                project.getProjectType() == 1, project.getRequirePoverty() == 1);

        return toVO(projectMapper.selectById(project.getId()));
    }

    @Override
    public ProjectVO update(Long id, ProjectSaveRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);

        Project project = projectMapper.selectById(id);
        if (project == null) {
            throw new BizException("评审项目不存在");
        }

        int current = project.getStatus() == null ? 0 : project.getStatus();
        if (current >= 2) {
            throw new BizException("项目当前状态为「" + Dicts.projectStatus(current) + "」，不允许修改");
        }

        if (current == 0) {
            checkTimeRange(request);
            project.setName(request.getName().trim());
            project.setCategory(request.getCategory().trim());
            project.setAmount(request.getAmount());
            project.setAmountLabel(normalizeAmountLabel(request.getAmountLabel()));
            project.setTotalQuota(request.getTotalQuota());
            project.setApplyStart(request.getApplyStart());
            project.setApplyEnd(request.getApplyEnd());
            project.setProjectType(checkFlags(request));
            project.setRequirePoverty(request.getRequirePoverty() == null ? 0 : request.getRequirePoverty());
            int existingDays = project.getPublicityDays() == null ? 5 : project.getPublicityDays();
            int existingNeed = project.getNeedPublicity() == null ? 1 : project.getNeedPublicity();
            int[] publicity = resolvePublicity(request, existingDays, existingNeed);
            project.setPublicityDays(publicity[0]);
            project.setNeedPublicity(publicity[1]);

            Integer target = request.getStatus() == null ? 0 : request.getStatus();
            if (target != 0 && target != 1) {
                throw new BizException("未开始的项目状态只能设为 0 未开始 或 1 申请中");
            }
            project.setStatus(target);
        } else {
            // 申请中：字段冻结，只允许结束申请
            Integer target = request.getStatus();
            if (target == null || target == 1) {
                return toVO(project);
            }
            if (target != 4) {
                throw new BizException("申请中的项目只能结束申请（状态改为 4 已结束）");
            }
            project.setStatus(4);
        }

        projectMapper.updateById(project);
        if (current == 0) {
            // 只有「未开始」允许改字段配置；结束申请不会覆盖配置
            projectFieldService.save(project.getId(), request.getFields(),
                    project.getProjectType() == 1, project.getRequirePoverty() == 1);
        }
        return toVO(projectMapper.selectById(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProjectVO copy(Long sourceId, ProjectCopyRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        Project source = projectMapper.selectById(sourceId);
        if (source == null) {
            throw new BizException("源项目不存在");
        }
        checkTimeRange(request.getApplyStart(), request.getApplyEnd());

        Project project = new Project();
        project.setName(request.getName().trim());
        project.setCategory(source.getCategory());
        project.setAmount(source.getAmount());
        project.setAmountLabel(source.getAmountLabel());
        project.setTotalQuota(source.getTotalQuota());
        project.setApplyStart(request.getApplyStart());
        project.setApplyEnd(request.getApplyEnd());
        project.setProjectType(source.getProjectType() == null ? 0 : source.getProjectType());
        project.setRequirePoverty(source.getRequirePoverty() == null ? 0 : source.getRequirePoverty());
        project.setPublicityDays(source.getPublicityDays() == null ? 5 : source.getPublicityDays());
        project.setNeedPublicity(source.getNeedPublicity() == null ? 1 : source.getNeedPublicity());
        // 复制出来的项目统一从未开始起步，避免直接带出“申请中”状态
        project.setStatus(0);
        projectMapper.insert(project);

        // 各班人数与名额一并沿用，已用名额清零
        List<Quota> quotas = quotaMapper.selectList(Wrappers.<Quota>lambdaQuery()
                .eq(Quota::getProjectId, sourceId));
        for (Quota quota : quotas) {
            Quota copy = new Quota();
            copy.setProjectId(project.getId());
            copy.setDepartmentId(quota.getDepartmentId());
            copy.setStudentCount(quota.getStudentCount());
            copy.setQuotaNum(quota.getQuotaNum());
            copy.setUsedNum(0);
            quotaMapper.insert(copy);
        }

        projectFieldService.copy(sourceId, project.getId());
        return toVO(projectMapper.selectById(project.getId()));
    }

    private void checkTimeRange(ProjectSaveRequest request) {
        checkTimeRange(request.getApplyStart(), request.getApplyEnd());
    }

    private void checkTimeRange(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            throw new BizException("申请起止时间不能为空");
        }
        if (!start.isBefore(end)) {
            throw new BizException("申请开始时间必须早于截止时间");
        }
    }

    /**
     * 校验项目类型与「是否要求已建档」并返回 project_type。
     * 规则：建档项目（project_type=1）自己不需要先建档，所以 require_poverty 必须为 0。
     */
    private int checkFlags(ProjectSaveRequest request) {
        int projectType = request.getProjectType() == null ? 0 : request.getProjectType();
        int requirePoverty = request.getRequirePoverty() == null ? 0 : request.getRequirePoverty();
        if (projectType != 0 && projectType != 1) {
            throw new BizException("项目类型只能是 0 奖学金 或 1 建档");
        }
        if (requirePoverty != 0 && requirePoverty != 1) {
            throw new BizException("是否要求已建档只能是 0 或 1");
        }
        if (projectType == 1 && requirePoverty == 1) {
            throw new BizException("建档项目不应要求「已建档」，请把两个开关设为互斥");
        }
        return projectType;
    }

    /** 金额档位名称：去空白，空串按未分档处理为 null（CR-2026-016） */
    private String normalizeAmountLabel(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        return raw.trim();
    }

    /** 校验公示参数：未传时沿用默认/原值，传了则校验范围 */
    private int[] resolvePublicity(ProjectSaveRequest request, int defaultDays, int defaultNeed) {
        int days = defaultDays;
        if (request.getPublicityDays() != null) {
            days = request.getPublicityDays();
            if (days < 1 || days > 15) {
                throw new BizException("公示天数必须是 1-15 的整数");
            }
        }
        int need = defaultNeed;
        if (request.getNeedPublicity() != null) {
            need = request.getNeedPublicity();
            if (need != 0 && need != 1) {
                throw new BizException("是否需要公示只能是 0 或 1");
            }
        }
        return new int[]{days, need};
    }

    private ProjectVO toVO(Project project) {
        ProjectVO vo = new ProjectVO();
        vo.setId(project.getId());
        vo.setName(project.getName());
        vo.setCategory(project.getCategory());
        vo.setAmount(project.getAmount());
        vo.setAmountLabel(project.getAmountLabel());
        vo.setTotalQuota(project.getTotalQuota());
        vo.setApplyStart(project.getApplyStart());
        vo.setApplyEnd(project.getApplyEnd());
        vo.setStatus(project.getStatus());
        vo.setStatusText(Dicts.projectStatus(project.getStatus()));
        vo.setProjectType(project.getProjectType() == null ? 0 : project.getProjectType());
        vo.setRequirePoverty(project.getRequirePoverty() == null ? 0 : project.getRequirePoverty());
        vo.setPublicityDays(project.getPublicityDays() == null ? 5 : project.getPublicityDays());
        vo.setNeedPublicity(project.getNeedPublicity() == null ? 1 : project.getNeedPublicity());
        vo.setFields(projectFieldService.toVO(project.getId()));
        vo.setCreatedAt(project.getCreatedAt());

        LocalDateTime now = LocalDateTime.now();
        boolean open = project.getStatus() != null && project.getStatus() == 1
                && project.getApplyStart() != null && project.getApplyEnd() != null
                && !now.isBefore(project.getApplyStart()) && !now.isAfter(project.getApplyEnd());
        vo.setApplyOpen(open);
        return vo;
    }
}
