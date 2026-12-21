package com.example.scholarship.dto;

/**
 * 项目申请表单字段入参。
 * 内置字段用 code 标识（reason/gpa/rank/difficulty/material）；自定义字段不传 code，由服务端生成 c_ 前缀。
 */
public class ProjectFieldRequest {

    private String code;
    private String label;
    /** text / textarea / number / date / select（只对自定义字段生效） */
    private String type;
    /** 0 隐藏 / 1 选填 / 2 必填 */
    private Integer mode;
    /** select 下拉选项（1–20 个，非空且不重复，每个 ≤30 字）；其它类型忽略 */
    private java.util.List<String> options;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Integer getMode() {
        return mode;
    }

    public void setMode(Integer mode) {
        this.mode = mode;
    }

    public java.util.List<String> getOptions() {
        return options;
    }

    public void setOptions(java.util.List<String> options) {
        this.options = options;
    }
}
