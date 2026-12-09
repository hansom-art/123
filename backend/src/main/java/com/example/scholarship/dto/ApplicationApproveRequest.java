package com.example.scholarship.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 辅导员审核通过：建档项目必须带最终认定等级（1=A / 2=B / 3=C）；奖学金项目忽略。
 */
public class ApplicationApproveRequest {

    @Min(value = 1, message = "认定等级只能是 A/B/C")
    @Max(value = 3, message = "认定等级只能是 A/B/C")
    private Integer finalLevel;

    public Integer getFinalLevel() {
        return finalLevel;
    }

    public void setFinalLevel(Integer finalLevel) {
        this.finalLevel = finalLevel;
    }
}
