package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.QuotaBatchRequest;
import com.example.scholarship.dto.QuotaVO;
import com.example.scholarship.entity.Department;
import com.example.scholarship.entity.Project;
import com.example.scholarship.entity.Quota;
import com.example.scholarship.entity.User;
import com.example.scholarship.mapper.DepartmentMapper;
import com.example.scholarship.mapper.ProjectMapper;
import com.example.scholarship.mapper.QuotaMapper;
import com.example.scholarship.mapper.UserMapper;
import com.example.scholarship.service.QuotaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 名额业务实现（CR-2026-004 起改为管理员手工下达）。
 * 各系名额由管理员直接填写，系统不再按人数占比计算；
 * 合计必须等于项目总名额，系内如何分到班由线下决定。
 */
@Service
public class QuotaServiceImpl implements QuotaService {

    private final QuotaMapper quotaMapper;
    private final ProjectMapper projectMapper;
    private final UserMapper userMapper;
    private final DepartmentMapper departmentMapper;

    public QuotaServiceImpl(QuotaMapper quotaMapper, ProjectMapper projectMapper,
                            UserMapper userMapper, DepartmentMapper departmentMapper) {
        this.quotaMapper = quotaMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.departmentMapper = departmentMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<QuotaVO> batch(QuotaBatchRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        Project project = loadQuotaProject(request.getProjectId());
        Map<Long, Integer> values = buildManualValues(request.getItems());

        int total = project.getTotalQuota() == null ? 0 : project.getTotalQuota();
        int assigned = values.values().stream().mapToInt(Integer::intValue).sum();
        if (assigned != total) {
            throw new BizException("各系名额合计必须等于项目总名额 " + total + "，当前为 " + assigned);
        }

        // 覆盖式写入：同系已有名额则更新，没有则新增；已用名额不能被调低
        for (Map.Entry<Long, Integer> entry : values.entrySet()) {
            Long departmentId = entry.getKey();
            int quotaNum = entry.getValue();
            Quota exists = quotaMapper.selectOne(Wrappers.<Quota>lambdaQuery()
                    .eq(Quota::getProjectId, project.getId())
                    .eq(Quota::getDepartmentId, departmentId));
            if (exists == null) {
                Quota quota = new Quota();
                quota.setProjectId(project.getId());
                quota.setDepartmentId(departmentId);
                quota.setStudentCount(0);
                quota.setQuotaNum(quotaNum);
                quota.setUsedNum(0);
                quotaMapper.insert(quota);
            } else {
                int used = exists.getUsedNum() == null ? 0 : exists.getUsedNum();
                if (used > quotaNum) {
                    throw new BizException("系「" + departmentName(departmentId) + "」已使用 " + used
                            + " 个名额，不能调整为 " + quotaNum);
                }
                exists.setQuotaNum(quotaNum);
                quotaMapper.updateById(exists);
            }
        }

        return list(project.getId());
    }

    @Override
    public List<QuotaVO> list(Long projectId) {
        Roles.check(UserContext.getRole(), Roles.COUNSELOR, Roles.ADMIN);
        if (projectId == null) {
            throw new BizException("projectId 不能为空");
        }

        LambdaQueryWrapper<Quota> qw = Wrappers.<Quota>lambdaQuery()
                .eq(Quota::getProjectId, projectId)
                .orderByAsc(Quota::getDepartmentId);

        if (UserContext.getRole() != null && UserContext.getRole() == Roles.COUNSELOR) {
            User me = userMapper.selectById(UserContext.getUserId());
            if (me == null || me.getDepartmentId() == null) {
                throw new BizException("当前辅导员未绑定系，请联系管理员维护组织架构");
            }
            qw.eq(Quota::getDepartmentId, me.getDepartmentId());
        }

        return quotaMapper.selectList(qw).stream().map(this::toVO).toList();
    }

    // ------------------------------------------------------------------ 内部方法

    /** 下达/查询共用的项目校验 */
    private Project loadQuotaProject(Long projectId) {
        if (projectId == null) {
            throw new BizException("projectId 不能为空");
        }
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BizException("评审项目不存在");
        }
        if (project.getStatus() != null && project.getStatus() >= 2) {
            throw new BizException("项目当前状态为「" + Dicts.projectStatus(project.getStatus())
                    + "」，不能再下达名额");
        }
        int totalQuota = project.getTotalQuota() == null ? 0 : project.getTotalQuota();
        if (totalQuota <= 0) {
            throw new BizException("项目总名额必须大于 0，请先修改项目");
        }
        return project;
    }

    /** 入参校验 + 系去重（LinkedHashMap 保持提交顺序） */
    private Map<Long, Integer> buildManualValues(List<QuotaBatchRequest.Item> items) {
        Map<Long, Integer> values = new LinkedHashMap<>();
        if (items == null || items.isEmpty()) {
            throw new BizException("至少填写一个系");
        }
        for (QuotaBatchRequest.Item item : items) {
            if (item.getDepartmentId() == null) {
                throw new BizException("系 id 不能为空");
            }
            Department department = departmentMapper.selectById(item.getDepartmentId());
            if (department == null) {
                throw new BizException("系不存在：id=" + item.getDepartmentId());
            }
            if (item.getQuotaNum() == null || item.getQuotaNum() < 0) {
                throw new BizException("系「" + department.getName() + "」的名额不能为负数");
            }
            if (values.containsKey(item.getDepartmentId())) {
                throw new BizException("系「" + department.getName() + "」重复填写");
            }
            values.put(item.getDepartmentId(), item.getQuotaNum());
        }
        return values;
    }

    private String departmentName(Long departmentId) {
        Department department = departmentId == null ? null : departmentMapper.selectById(departmentId);
        return department == null ? "" : department.getName();
    }

    private QuotaVO toVO(Quota quota) {
        QuotaVO vo = new QuotaVO();
        vo.setId(quota.getId());
        vo.setProjectId(quota.getProjectId());
        vo.setDepartmentId(quota.getDepartmentId());
        vo.setDepartmentName(departmentName(quota.getDepartmentId()));
        vo.setStudentCount(quota.getStudentCount());
        vo.setQuotaNum(quota.getQuotaNum());
        vo.setUsedNum(quota.getUsedNum());
        vo.setCreatedAt(quota.getCreatedAt());
        return vo;
    }
}
