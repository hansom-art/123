package com.example.scholarship.dto;

/**
 * 申请详情里的一项表单值（含显示名），用于学生/管理员详情展示
 */
public class FormValueVO {

    private String code;
    private String label;
    private String value;

    public FormValueVO() {
    }

    public FormValueVO(String code, String label, String value) {
        this.code = code;
        this.label = label;
        this.value = value;
    }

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

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
