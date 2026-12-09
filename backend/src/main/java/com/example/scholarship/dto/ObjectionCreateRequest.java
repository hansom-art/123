package com.example.scholarship.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 学生提交异议的入参
 */
public class ObjectionCreateRequest {

    @NotNull(message = "applicationId 不能为空")
    private Long applicationId;

    @NotBlank(message = "异议内容不能为空")
    @Size(max = 500, message = "异议内容不能超过 500 个字符")
    private String content;

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
