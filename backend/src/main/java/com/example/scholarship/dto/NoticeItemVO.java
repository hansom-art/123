package com.example.scholarship.dto;

/**
 * 公示条目：姓名全显，学号仅后 4 位；不含理由、诉求等级、材料与联系方式。
 * 注：姓名全显是 2026-11-23 用户决策，与需求文档 R9 的「李**」不同。
 */
public class NoticeItemVO {

    private Long applicationId;
    private String realName;
    private String studentNo;
    private String className;
    private Integer finalLevel;
    private String finalLevelText;
    private Integer status;
    private String statusText;
    /** 当前登录学生本人是否是该条目的申请人（前端据此显示「提异议」） */
    private Boolean mine;

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public Integer getFinalLevel() {
        return finalLevel;
    }

    public void setFinalLevel(Integer finalLevel) {
        this.finalLevel = finalLevel;
    }

    public String getFinalLevelText() {
        return finalLevelText;
    }

    public void setFinalLevelText(String finalLevelText) {
        this.finalLevelText = finalLevelText;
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

    public Boolean getMine() {
        return mine;
    }

    public void setMine(Boolean mine) {
        this.mine = mine;
    }
}
