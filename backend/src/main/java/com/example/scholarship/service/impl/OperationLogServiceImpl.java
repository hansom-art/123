package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Dicts;
import com.example.scholarship.common.PageResult;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.OperationLogVO;
import com.example.scholarship.entity.OperationLog;
import com.example.scholarship.mapper.OperationLogMapper;
import com.example.scholarship.service.OperationLogService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * 操作日志实现：操作人取自 UserContext，写入与业务同事务。
 * 套餐 B 增加只读的日志查询（仅管理员），不写库。
 */
@Service
public class OperationLogServiceImpl implements OperationLogService {

    private final OperationLogMapper operationLogMapper;

    public OperationLogServiceImpl(OperationLogMapper operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
    }

    @Override
    public void record(String action, String targetType, Long targetId,
                       Integer beforeStatus, Integer afterStatus, String opinion) {
        UserContext.LoginUser user = UserContext.get();
        OperationLog log = new OperationLog();
        log.setOperatorId(user == null ? 0L : user.id());
        log.setOperatorName(user == null ? "system" : user.realName());
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setBeforeStatus(beforeStatus);
        log.setAfterStatus(afterStatus);
        log.setOpinion(opinion);
        operationLogMapper.insert(log);
    }

    @Override
    public PageResult<OperationLogVO> page(String action, String targetType, String operator,
                                           Long targetId, LocalDate startDate, LocalDate endDate,
                                           long page, long size) {
        Roles.check(UserContext.getRole(), Roles.ADMIN);
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BizException("开始日期不能晚于结束日期");
        }

        long safePage = page < 1 ? 1 : page;
        long safeSize = size < 1 ? 10 : Math.min(size, 100);
        String actionFilter = StringUtils.hasText(action) ? action.trim() : null;
        String typeFilter = StringUtils.hasText(targetType) ? targetType.trim().toUpperCase(Locale.ROOT) : null;
        String operatorFilter = StringUtils.hasText(operator) ? operator.trim() : null;
        LocalDateTime start = startDate == null ? null : startDate.atStartOfDay();
        LocalDateTime end = endDate == null ? null : endDate.plusDays(1).atStartOfDay();

        LambdaQueryWrapper<OperationLog> query = Wrappers.<OperationLog>lambdaQuery()
                .like(actionFilter != null, OperationLog::getAction, actionFilter)
                .eq(typeFilter != null, OperationLog::getTargetType, typeFilter)
                .like(operatorFilter != null, OperationLog::getOperatorName, operatorFilter)
                .eq(targetId != null, OperationLog::getTargetId, targetId)
                .ge(start != null, OperationLog::getCreatedAt, start)
                .lt(end != null, OperationLog::getCreatedAt, end)
                .orderByDesc(OperationLog::getCreatedAt)
                .orderByDesc(OperationLog::getId);

        Page<OperationLog> result = operationLogMapper.selectPage(new Page<>(safePage, safeSize), query);
        List<OperationLogVO> records = result.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(result.getTotal(), safePage, safeSize, records);
    }

    private OperationLogVO toVO(OperationLog log) {
        OperationLogVO vo = new OperationLogVO();
        vo.setId(log.getId());
        vo.setOperatorId(log.getOperatorId());
        vo.setOperatorName(log.getOperatorName());
        vo.setAction(log.getAction());
        vo.setTargetType(log.getTargetType());
        vo.setTargetId(log.getTargetId());
        vo.setBeforeStatus(log.getBeforeStatus());
        vo.setAfterStatus(log.getAfterStatus());
        vo.setBeforeStatusText(statusText(log.getTargetType(), log.getBeforeStatus()));
        vo.setAfterStatusText(statusText(log.getTargetType(), log.getAfterStatus()));
        vo.setOpinion(log.getOpinion());
        vo.setCreatedAt(log.getCreatedAt());
        return vo;
    }

    /** 只有申请 / 公示 / 申诉有状态字典；系、班级、用户类日志的状态列留空 */
    private static String statusText(String targetType, Integer status) {
        if (targetType == null || status == null) {
            return null;
        }
        return switch (targetType) {
            case "APPLICATION" -> Dicts.applicationStatus(status);
            case "NOTICE" -> Dicts.noticeStatus(status);
            case "OBJECTION" -> Dicts.objectionStatus(status);
            default -> null;
        };
    }
}
