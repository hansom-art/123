package com.example.scholarship.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 按系手工下达名额的入参（CR-2026-004）。
 * 各系名额由管理员直接填写，系统不再按人数计算；合计必须等于项目总名额。
 */
public class QuotaBatchRequest {

    @NotNull(message = "projectId 不能为空")
    private Long projectId;

    @Valid
    @NotEmpty(message = "至少填写一个系")
    private List<Item> items;

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }

    /** 单个系的入参 */
    public static class Item {

        @NotNull(message = "系 id 不能为空")
        private Long departmentId;

        @NotNull(message = "名额不能为空")
        @Min(value = 0, message = "名额不能为负数")
        private Integer quotaNum;

        public Long getDepartmentId() {
            return departmentId;
        }

        public void setDepartmentId(Long departmentId) {
            this.departmentId = departmentId;
        }

        public Integer getQuotaNum() {
            return quotaNum;
        }

        public void setQuotaNum(Integer quotaNum) {
            this.quotaNum = quotaNum;
        }
    }
}
