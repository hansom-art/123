package com.example.scholarship.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 新建 / 修改项目选项（项目类别、金额档位）入参（CR-2026-016）。
 * optionType 仅在新建时必填：1 项目类别 / 2 金额档位；修改时沿用原类型。
 */
public class ProjectOptionSaveRequest {

    /** 1 项目类别 / 2 金额档位；修改时忽略 */
    private Integer optionType;

    @NotBlank(message = "选项名称不能为空")
    @Size(max = 50, message = "选项名称不能超过 50 个字符")
    private String label;

    /** 金额档位对应金额（元/人）；项目类别选项必须为空 */
    @DecimalMin(value = "0", message = "金额不能为负数")
    private BigDecimal amount;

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
}
