package com.example.scholarship.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 按班级批量重置学生密码入参。
 */
public class BatchResetPasswordRequest {

    @NotBlank(message = "请选择班级")
    private String className;

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }
}
