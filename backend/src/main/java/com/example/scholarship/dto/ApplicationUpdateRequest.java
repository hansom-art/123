package com.example.scholarship.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 修改申请的入参：项目不允许变更，只改申请内容
 */
public class ApplicationUpdateRequest {

    /** 是否必填由项目字段配置决定（reason 字段 mode=2 时必填） */
    @Size(max = 500, message = "申请理由不能超过 500 个字符")
    private String reason;

    @DecimalMin(value = "0", message = "绩点不能为负数")
    @DecimalMax(value = "5", message = "绩点不能超过 5")
    private BigDecimal gpa;

    @Min(value = 1, message = "排名必须大于 0")
    private Integer rankNo;

    @Min(value = 0, message = "贫困等级取值 0-3（0未认定 1A 2B 3C）")
    @Max(value = 3, message = "贫困等级取值 0-3（0未认定 1A 2B 3C）")
    private Integer difficultyLevel;

    /** 材料相对路径；是否必填由项目字段配置决定 */
    private java.util.List<String> materialPaths;

    /** 自定义字段值：{ "c_family_size": "4" } */
    private java.util.Map<String, String> extraFields;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public BigDecimal getGpa() {
        return gpa;
    }

    public void setGpa(BigDecimal gpa) {
        this.gpa = gpa;
    }

    public Integer getRankNo() {
        return rankNo;
    }

    public void setRankNo(Integer rankNo) {
        this.rankNo = rankNo;
    }

    public Integer getDifficultyLevel() {
        return difficultyLevel;
    }

    public void setDifficultyLevel(Integer difficultyLevel) {
        this.difficultyLevel = difficultyLevel;
    }

    public java.util.List<String> getMaterialPaths() {
        return materialPaths;
    }

    public void setMaterialPaths(java.util.List<String> materialPaths) {
        this.materialPaths = materialPaths;
    }

    public java.util.Map<String, String> getExtraFields() {
        return extraFields;
    }

    public void setExtraFields(java.util.Map<String, String> extraFields) {
        this.extraFields = extraFields;
    }
}
