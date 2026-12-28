package com.example.scholarship.service;

import com.example.scholarship.dto.NoticeCreateRequest;
import com.example.scholarship.dto.NoticeVO;

import java.util.List;

/**
 * 公示批次业务（阶段 4）
 */
public interface NoticeService {

    /** 管理员发起公示：项目内全部已通过(4)申请 → 公示中(3)，结束日期按 5 个工作日生成 */
    NoticeVO create(NoticeCreateRequest request);

    /** 公示列表与明细（脱敏）；学生只能看到脱敏结果 */
    List<NoticeVO> list(Long projectId);

    /** 管理员结束公示：公示中(3) → 已通过(4)，有待处理申诉时拒绝；返回推进条数 */
    int close(Long id);

    /**
     * 自动结束已到期的公示（end_date 早于今天）：有待处理申诉的批次跳过，留给人工处理。
     * 可由定时任务触发，也可在查询公示前做一次惰性补偿。返回结束的批次数。
     */
    int autoCloseExpired();
}
