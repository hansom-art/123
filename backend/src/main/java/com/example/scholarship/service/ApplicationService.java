package com.example.scholarship.service;

import com.example.scholarship.common.PageResult;
import com.example.scholarship.dto.ApplicationSubmitRequest;
import com.example.scholarship.dto.ApplicationUpdateRequest;
import com.example.scholarship.dto.ApplicationVO;
import com.example.scholarship.dto.BatchReviewRequest;
import com.example.scholarship.dto.BatchReviewVO;

import java.util.List;

/**
 * 申请业务（阶段 2 的 6 个接口）
 */
public interface ApplicationService {

    /** 学生提交申请：申请期内 + 同项目不重复 */
    ApplicationVO submit(ApplicationSubmitRequest request);

    /** 学生修改申请：仅本人、仅状态 0/5、仍需在申请期内；驳回后重提回到状态 0 */
    ApplicationVO update(Long id, ApplicationUpdateRequest request);

    /** 学生撤回申请：仅本人、仅状态 0，撤回后该记录逻辑删除并释放唯一性 */
    void withdraw(Long id);

    /** 我的申请列表 */
    List<ApplicationVO> mine(Long projectId);

    /** 管理端分页查询：管理员看全部，辅导员只能看本系 */
    PageResult<ApplicationVO> page(Long projectId, Integer status, String className, long page, long size);

    /** 申请详情（本人 / 本系辅导员 / 管理员） */
    ApplicationVO detail(Long id);

    /** 辅导员开始审核：0 → 2，本系 */
    ApplicationVO startReview(Long id);

    /** 辅导员重跑机器预审：仅奖学金项目，本系；结果仅提示，不阻断审核 */
    ApplicationVO autoReview(Long id);

    /** 辅导员审核通过：2 → 4；建档项目必须录入最终认定等级（1/2/3），奖学金项目忽略 */
    ApplicationVO approve(Long id, Integer finalLevel);

    /** 辅导员驳回：2 → 5，意见必填，释放同项目唯一性（R1/R6） */
    ApplicationVO reject(Long id, String reason);

    /** 辅导员批量审核：逐条独立事务，允许部分成功，失败明细回传 */
    BatchReviewVO batchReview(BatchReviewRequest request);
}
