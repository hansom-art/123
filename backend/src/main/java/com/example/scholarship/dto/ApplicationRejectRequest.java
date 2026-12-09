package com.example.scholarship.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 辅导员驳回申请的入参：意见必填（BRIEF R6）
 */
public class ApplicationRejectRequest {

    @NotBlank(message = "驳回必须填写意见")
    @Size(max = 500, message = "驳回意见不能超过 500 个字符")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
