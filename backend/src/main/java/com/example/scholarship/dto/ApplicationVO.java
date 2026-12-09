package com.example.scholarship.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 申请出参：我的申请、管理端列表、详情共用。
 * 学生姓名 / 学号 / 班级来自 user 表关联，本阶段不落快照字段。
 */
public class ApplicationVO {

    private Long id;
    private Long projectId;
    private String projectName;
    /** 项目类型：0 奖学金 / 1 建档 */
    private Integer projectType;
    private Long studentId;
    private String studentNo;
    private String realName;
    private String className;

    private String reason;
    private BigDecimal gpa;
    private Integer rankNo;
    private Integer difficultyLevel;
    private String difficultyText;
    /** 详情专用：按项目字段配置展示的表单项（列表接口不填充，避免 N+1） */
    private java.util.List<FormValueVO> formValues;

    private String materialPath;
    /** 材料相对路径列表（由 materialPath 逗号拆分，前端按 index 调下载接口） */
    private java.util.List<String> materialPaths;
    /** 老师审核时录入的最终认定等级：1=A 2=B 3=C；仅建档项目有值 */
    private Integer finalLevel;
    private String finalLevelText;
    /** 机器预审：0未审 1通过 2预警 3不通过 */
    private Integer autoReviewStatus;
    private String autoReviewStatusText;
    private String autoReviewReason;
    private java.time.LocalDateTime autoReviewedAt;

    private Integer status;
    private String statusText;
    /** 辅导员驳回意见（仅状态 5 有值） */
    private String rejectReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Integer getProjectType() {
        return projectType;
    }

    public void setProjectType(Integer projectType) {
        this.projectType = projectType;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public BigDecimal getGpa() {
        return gpa;
    }

    public void setGpa(BigDecimal gpa) {
        this.gpa = gpa;
    }

    public Integer getRankNo() {
        return rankNo;
    }

    public void setRankNo(Integer rankNo) {
        this.rankNo = rankNo;
    }

    public Integer getDifficultyLevel() {
        return difficultyLevel;
    }

    public void setDifficultyLevel(Integer difficultyLevel) {
        this.difficultyLevel = difficultyLevel;
    }

    public String getDifficultyText() {
        return difficultyText;
    }

    public void setDifficultyText(String difficultyText) {
        this.difficultyText = difficultyText;
    }

    public String getMaterialPath() {
        return materialPath;
    }

    public void setMaterialPath(String materialPath) {
        this.materialPath = materialPath;
    }

    public java.util.List<FormValueVO> getFormValues() {
        return formValues;
    }

    public void setFormValues(java.util.List<FormValueVO> formValues) {
        this.formValues = formValues;
    }

    public java.util.List<String> getMaterialPaths() {
        return materialPaths;
    }

    public void setMaterialPaths(java.util.List<String> materialPaths) {
        this.materialPaths = materialPaths;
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

    public Integer getAutoReviewStatus() {
        return autoReviewStatus;
    }

    public void setAutoReviewStatus(Integer autoReviewStatus) {
        this.autoReviewStatus = autoReviewStatus;
    }

    public String getAutoReviewStatusText() {
        return autoReviewStatusText;
    }

    public void setAutoReviewStatusText(String autoReviewStatusText) {
        this.autoReviewStatusText = autoReviewStatusText;
    }

    public String getAutoReviewReason() {
        return autoReviewReason;
    }

    public void setAutoReviewReason(String autoReviewReason) {
        this.autoReviewReason = autoReviewReason;
    }

    public java.time.LocalDateTime getAutoReviewedAt() {
        return autoReviewedAt;
    }

    public void setAutoReviewedAt(java.time.LocalDateTime autoReviewedAt) {
        this.autoReviewedAt = autoReviewedAt;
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

    public String getRejectReason() {
        return rejectReason;
    }

    public void setRejectReason(String rejectReason) {
        this.rejectReason = rejectReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
