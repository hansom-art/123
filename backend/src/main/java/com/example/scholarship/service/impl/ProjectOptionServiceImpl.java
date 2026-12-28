package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.ProjectOptionSaveRequest;
import com.example.scholarship.dto.ProjectOptionVO;
import com.example.scholarship.entity.ProjectOption;
import com.example.scholarship.mapper.ProjectOptionMapper;
import com.example.scholarship.service.ProjectOptionService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

/**
 * 项目选项配置实现（CR-2026-016）。
 * 仅管理员可维护；选项只是项目填写时的候选项，项目保存的是快照（category / amountLabel / amount），
 * 修改或删除选项不会改动已有项目。
 */
@Service
public class ProjectOptionServiceImpl implements ProjectOptionService {

    public static final int TYPE_CATEGORY = 1;
    public static final int TYPE_AMOUNT = 2;

    private final ProjectOptionMapper projectOptionMapper;

    public ProjectOptionServiceImpl(ProjectOptionMapper projectOptionMapper) {
        this.projectOptionMapper = projectOptionMapper;
    }

    @Override
    public List<ProjectOptionVO> list(Integer optionType) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        if (optionType != null && optionType != TYPE_CATEGORY && optionType != TYPE_AMOUNT) {
            throw new BizException("选项类型只能是 1 项目类别 或 2 金额档位");
        }
        return projectOptionMapper.selectList(Wrappers.<ProjectOption>lambdaQuery()
                        .eq(optionType != null, ProjectOption::getOptionType, optionType)
                        .orderByAsc(ProjectOption::getSortNo)
                        .orderByAsc(ProjectOption::getId))
                .stream().map(this::toVO).toList();
    }

    @Override
    public ProjectOptionVO create(ProjectOptionSaveRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        Integer type = request.getOptionType();
        if (type == null || (type != TYPE_CATEGORY && type != TYPE_AMOUNT)) {
            throw new BizException("选项类型只能是 1 项目类别 或 2 金额档位");
        }
        String label = normalizeLabel(request.getLabel());
        checkDuplicate(type, label, null);

        List<ProjectOption> existing = projectOptionMapper.selectList(Wrappers.<ProjectOption>lambdaQuery()
                .eq(ProjectOption::getOptionType, type));
        int maxSort = existing.stream()
                .map(ProjectOption::getSortNo)
                .filter(java.util.Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);

        ProjectOption option = new ProjectOption();
        option.setOptionType(type);
        option.setLabel(label);
        option.setAmount(resolveAmount(type, request.getAmount()));
        option.setSortNo(maxSort + 10);
        projectOptionMapper.insert(option);
        return toVO(projectOptionMapper.selectById(option.getId()));
    }

    @Override
    public ProjectOptionVO update(Long id, ProjectOptionSaveRequest request) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        ProjectOption option = requireOption(id);
        String label = normalizeLabel(request.getLabel());
        checkDuplicate(option.getOptionType(), label, id);

        option.setLabel(label);
        option.setAmount(resolveAmount(option.getOptionType(), request.getAmount()));
        projectOptionMapper.updateById(option);
        return toVO(projectOptionMapper.selectById(id));
    }

    @Override
    public void delete(Long id) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        requireOption(id);
        // 逻辑删除；已使用该选项的项目保存的是快照值，不受影响
        projectOptionMapper.deleteById(id);
    }

    private ProjectOption requireOption(Long id) {
        ProjectOption option = id == null ? null : projectOptionMapper.selectById(id);
        if (option == null) {
            throw new BizException("项目选项不存在");
        }
        return option;
    }

    private String normalizeLabel(String raw) {
        String label = raw == null ? "" : raw.trim();
        if (!StringUtils.hasText(label)) {
            throw new BizException("选项名称不能为空");
        }
        if (label.length() > 50) {
            throw new BizException("选项名称不能超过 50 个字符");
        }
        return label;
    }

    private BigDecimal resolveAmount(int type, BigDecimal amount) {
        if (type == TYPE_CATEGORY) {
            return null;
        }
        if (amount == null) {
            throw new BizException("金额档位必须填写金额");
        }
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("金额不能为负数");
        }
        return amount;
    }

    private void checkDuplicate(int type, String label, Long excludeId) {
        Long count = projectOptionMapper.selectCount(Wrappers.<ProjectOption>lambdaQuery()
                .eq(ProjectOption::getOptionType, type)
                .eq(ProjectOption::getLabel, label)
                .ne(excludeId != null, ProjectOption::getId, excludeId));
        if (count != null && count > 0) {
            throw new BizException("同类选项名称已存在：" + label);
        }
    }

    private ProjectOptionVO toVO(ProjectOption option) {
        ProjectOptionVO vo = new ProjectOptionVO();
        vo.setId(option.getId());
        vo.setOptionType(option.getOptionType());
        vo.setLabel(option.getLabel());
        vo.setAmount(option.getAmount());
        vo.setSortNo(option.getSortNo());
        return vo;
    }
}
