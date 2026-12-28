package com.example.scholarship.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 新建 / 修改评审项目的入参。
 * status 只在修改时生效：
 *   未开始(0) 可设为 0 或 1；申请中(1) 可设为 1 或 4（结束申请）。
 */
public class ProjectSaveRequest {

    @NotBlank(message = "项目名称不能为空")
    @Size(max = 100, message = "项目名称不能超过 100 个字符")
    private String name;

    @NotBlank(message = "项目类别不能为空")
    @Size(max = 50, message = "项目类别不能超过 50 个字符")
    private String category;

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0", message = "金额不能为负数")
    private BigDecimal amount;

    /** 金额档位名称（可选，最多 50 字）；空表示未分档（CR-2026-016） */
    @Size(max = 50, message = "金额档位名称不能超过 50 个字符")
    private String amountLabel;

    @NotNull(message = "总名额不能为空")
    @Min(value = 1, message = "总名额至少为 1")
    private Integer totalQuota;

    @NotNull(message = "申请开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime applyStart;

    @NotNull(message = "申请截止时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime applyEnd;

    /** 仅修改时使用，新建时忽略（固定为 0 未开始） */
    private Integer status;

    /** 项目类型：1 建档项目 0 奖学金项目，空视为 0 */
    /** 项目类型：0 奖学金 / 1 建档 */
    private Integer projectType;

    /** 是否要求已建档：1 国家励志奖学金 0 其他，空视为 0 */
    private Integer requirePoverty;

    /** 申请表单字段配置；为空时使用默认（理由必填、其余隐藏） */
    private java.util.List<ProjectFieldRequest> fields;

    /** 公示工作日数：1-15，空默认 5（CR-2026-013） */
    private Integer publicityDays;

    /** 是否需要公示：1 需要（默认）/ 0 不需要 */
    private Integer needPublicity;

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

    public java.util.List<ProjectFieldRequest> getFields() {
        return fields;
    }

    public void setFields(java.util.List<ProjectFieldRequest> fields) {
        this.fields = fields;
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
}
