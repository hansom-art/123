package com.example.scholarship.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 评审项目出参
 */
public class ProjectVO {

    private Long id;
    private String name;
    private String category;
    private BigDecimal amount;
    /** 金额档位名称，NULL 表示未分档（CR-2026-016） */
    private String amountLabel;
    private Integer totalQuota;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime applyStart;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime applyEnd;

    private Integer status;
    private String statusText;

    /** 项目类型：0 奖学金项目 1 建档项目 */
    /** 项目类型：0 奖学金 / 1 建档 */
    private Integer projectType;

    /** 是否要求已建档：1 国家励志奖学金 0 其他 */
    private Integer requirePoverty;

    /** 公示工作日数：1-15（CR-2026-013） */
    private Integer publicityDays;
    /** 是否需要公示：1 需要 / 0 不需要 */
    private Integer needPublicity;

    /** 申请表单字段配置（学生端据此渲染表单） */
    private java.util.List<ProjectFieldVO> fields;

    /** 当前是否处于可申请区间（状态=1 且在起止时间内），前端据此决定按钮可用 */
    private Boolean applyOpen;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getAmountLabel() {
        return amountLabel;
    }

    public void setAmountLabel(String amountLabel) {
        this.amountLabel = amountLabel;
    }

    public Integer getTotalQuota() {
        return totalQuota;
    }

    public void setTotalQuota(Integer totalQuota) {
        this.totalQuota = totalQuota;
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getStatusText() {
        return statusText;
    }

    public void setStatusText(String statusText) {
        this.statusText = statusText;
    }

    public Integer getProjectType() {
        return projectType;
    }

    public void setProjectType(Integer projectType) {
        this.projectType = projectType;
    }

    public Integer getRequirePoverty() {
        return requirePoverty;
    }

    public void setRequirePoverty(Integer requirePoverty) {
        this.requirePoverty = requirePoverty;
    }

    public Integer getPublicityDays() {
        return publicityDays;
    }

    public void setPublicityDays(Integer publicityDays) {
        this.publicityDays = publicityDays;
    }

    public Integer getNeedPublicity() {
        return needPublicity;
    }

    public void setNeedPublicity(Integer needPublicity) {
        this.needPublicity = needPublicity;
    }

    public java.util.List<ProjectFieldVO> getFields() {
        return fields;
    }

    public void setFields(java.util.List<ProjectFieldVO> fields) {
        this.fields = fields;
    }

    public Boolean getApplyOpen() {
        return applyOpen;
    }

    public void setApplyOpen(Boolean applyOpen) {
        this.applyOpen = applyOpen;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
