package com.example.scholarship.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 复制项目的入参：只让填新名称与新申请期，其余配置（类别、金额、名额、流程开关）沿用源项目
 */
public class ProjectCopyRequest {

    @NotBlank(message = "项目名称不能为空")
    @Size(max = 100, message = "项目名称不能超过 100 个字符")
    private String name;

    @NotNull(message = "申请开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime applyStart;

    @NotNull(message = "申请截止时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime applyEnd;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDateTime getApplyStart() {
        return applyStart;
    }

    public void setApplyStart(LocalDateTime applyStart) {
        this.applyStart = applyStart;
    }

    public LocalDateTime getApplyEnd() {
        return applyEnd;
    }

    public void setApplyEnd(LocalDateTime applyEnd) {
        this.applyEnd = applyEnd;
    }
}
