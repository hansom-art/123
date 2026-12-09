package com.example.scholarship.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 处理异议入参：result 1 维持原判 / 2 改判
 */
public class ObjectionHandleRequest {

    @NotNull(message = "处理结果不能为空")
    @Min(value = 1, message = "处理结果只能是 1 维持原判 或 2 改判")
    @Max(value = 2, message = "处理结果只能是 1 维持原判 或 2 改判")
    private Integer result;

    @NotBlank(message = "处理意见不能为空")
    @Size(max = 500, message = "处理意见不能超过 500 个字符")
    private String opinion;

    public Integer getResult() {
        return result;
    }

    public void setResult(Integer result) {
        this.result = result;
    }

    public String getOpinion() {
        return opinion;
    }

    public void setOpinion(String opinion) {
        this.opinion = opinion;
    }
}
