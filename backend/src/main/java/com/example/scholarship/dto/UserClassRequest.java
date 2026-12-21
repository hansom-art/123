package com.example.scholarship.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 学生转班入参。
 */
public class UserClassRequest {

    @NotBlank(message = "目标班级不能为空")
    private String className;

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }
}
