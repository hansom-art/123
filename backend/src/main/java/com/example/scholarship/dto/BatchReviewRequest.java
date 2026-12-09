package com.example.scholarship.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 辅导员批量审核入参：一次最多 100 条，逐条独立事务，允许部分成功
 */
public class BatchReviewRequest {

    @NotEmpty(message = "请选择要审核的申请")
    @Size(max = 100, message = "一次最多处理 100 条")
    private List<Long> ids;

    /** approve 通过 / reject 驳回 */
    @NotBlank(message = "action 不能为空")
    private String action;

    /** 驳回意见（驳回时必填，通过时忽略） */
    @Size(max = 500, message = "意见不能超过 500 个字符")
    private String reason;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
