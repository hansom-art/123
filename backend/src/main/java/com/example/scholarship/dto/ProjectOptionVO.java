package com.example.scholarship.dto;

import java.math.BigDecimal;

/**
 * 项目选项出参（CR-2026-016）：用于项目表单的「项目类别」「金额档位」下拉。
 */
public class ProjectOptionVO {

    private Long id;
    private Integer optionType;
    private String label;
    private BigDecimal amount;
    private Integer sortNo;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getOptionType() {
        return optionType;
    }

    public void setOptionType(Integer optionType) {
        this.optionType = optionType;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }
}
