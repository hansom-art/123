package com.example.scholarship.service;

import com.example.scholarship.common.PageResult;
import com.example.scholarship.dto.OperationLogVO;

import java.time.LocalDate;

/**
 * 操作日志业务（R9）：所有状态变更写一条日志，只增不改
 */
public interface OperationLogService {

    /**
     * 记录一次状态变更
     *
     * @param action       动作，如 提交申请 / 审核通过 / 发起公示
     * @param targetType   对象类型 APPLICATION / NOTICE / OBJECTION
     * @param targetId     对象 id
     * @param beforeStatus 变更前状态（新建时为 null）
     * @param afterStatus  变更后状态（删除/撤回时为 null）
     * @param opinion      意见或说明（可空）
     */
    void record(String action, String targetType, Long targetId,
                Integer beforeStatus, Integer afterStatus, String opinion);

    /**
     * 分页查询操作日志（套餐 B，仅管理员）。
     *
     * @param action     动作，模糊匹配
     * @param targetType 对象类型，精确匹配（APPLICATION/NOTICE/OBJECTION/USER/DEPARTMENT/CLASS）
     * @param operator   操作人姓名，模糊匹配
     * @param targetId   对象 id，精确匹配
     * @param startDate  起始日期（含）
     * @param endDate    截止日期（含）
     */
    PageResult<OperationLogVO> page(String action, String targetType, String operator,
                                    Long targetId, LocalDate startDate, LocalDate endDate,
                                    long page, long size);
}
