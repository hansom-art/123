package com.example.scholarship.dto;

/**
 * 项目申请表单字段出参
 */
public class ProjectFieldVO {

    private String code;
    private String label;
    /** text / number / file */
    private String type;
    /** 0 隐藏 / 1 选填 / 2 必填 */
    private Integer mode;
    private Integer builtin;
    private Integer sortNo;
    /** select 下拉选项；其它类型为空数组 */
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

    public Integer getBuiltin() {
        return builtin;
    }

    public void setBuiltin(Integer builtin) {
        this.builtin = builtin;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public java.util.List<String> getOptions() {
        return options;
    }

    public void setOptions(java.util.List<String> options) {
        this.options = options;
    }
}
