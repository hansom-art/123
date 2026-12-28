package com.example.scholarship.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 评审项目：project
 * status: 0 未开始，1 申请中，2 评议中，3 公示中，4 已结束
 */
@TableName("project")
public class Project {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String category;

    private BigDecimal amount;

    /** 金额档位名称（如 一等 / 国家助学金二等）；NULL 表示未分档（CR-2026-016） */
    @TableField("amount_label")
    private String amountLabel;

    @TableField("total_quota")
    private Integer totalQuota;

    @TableField("apply_start")
    private LocalDateTime applyStart;

    @TableField("apply_end")
    private LocalDateTime applyEnd;

    private Integer status;

    /** 项目类型：0 奖学金，1 建档（决定表单必填项与公示结束是否写认定） */
    @TableField("project_type")
    private Integer projectType;

    /** 是否要求已建档：1 国家励志奖学金，0 其他 */
    @TableField("require_poverty")
    private Integer requirePoverty;

    /** 公示工作日数：1-15，默认 5（CR-2026-013） */
    @TableField("publicity_days")
    private Integer publicityDays;

    /** 是否需要公示：1 需要，0 不需要（审核通过直接生效） */
    @TableField("need_publicity")
    private Integer needPublicity;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;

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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
