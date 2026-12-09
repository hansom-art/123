package com.example.scholarship.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 申请：application
 * status: 0 已提交，2 待审核，3 公示中，4 已通过，5 已驳回（1 评议中已删除）
 * active_flag: R1 唯一索引兜底列，有效申请为 1，驳回/撤回为 NULL
 */
@TableName("application")
public class Application {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("project_id")
    private Long projectId;

    @TableField("student_id")
    private Long studentId;

    private String reason;

    private BigDecimal gpa;

    @TableField("rank_no")
    private Integer rankNo;

    @TableField("difficulty_level")
    private Integer difficultyLevel;

    @TableField("material_path")
    private String materialPath;

    /** 自定义字段值 JSON，如 {"c_family_size":"4"} */
    @TableField("extra_json")
    private String extraJson;

    /** 老师审核时录入的最终认定等级：1=A 2=B 3=C；仅建档项目、审核通过后有值 */
    @TableField("final_level")
    private Integer finalLevel;

    /** 机器预审：0未审 1通过 2预警 3不通过；仅奖学金项目 */
    @TableField("auto_review_status")
    private Integer autoReviewStatus;

    /** 机器预审原因，分号分隔 */
    @TableField("auto_review_reason")
    private String autoReviewReason;

    @TableField("auto_reviewed_at")
    private LocalDateTime autoReviewedAt;

    private Integer status;

    /** 辅导员驳回意见，仅状态 5 时有值；学生修改重提后清空 */
    @TableField("reject_reason")
    private String rejectReason;

    /** 所属公示批次（4→3 写入，学生重提时清空） */
    @TableField("notice_id")
    private Long noticeId;

    @TableField("active_flag")
    private Integer activeFlag;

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

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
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

    public String getMaterialPath() {
        return materialPath;
    }

    public void setMaterialPath(String materialPath) {
        this.materialPath = materialPath;
    }

    public String getExtraJson() {
        return extraJson;
    }

    public void setExtraJson(String extraJson) {
        this.extraJson = extraJson;
    }

    public Integer getFinalLevel() {
        return finalLevel;
    }

    public void setFinalLevel(Integer finalLevel) {
        this.finalLevel = finalLevel;
    }

    public Integer getAutoReviewStatus() {
        return autoReviewStatus;
    }

    public void setAutoReviewStatus(Integer autoReviewStatus) {
        this.autoReviewStatus = autoReviewStatus;
    }

    public String getAutoReviewReason() {
        return autoReviewReason;
    }

    public void setAutoReviewReason(String autoReviewReason) {
        this.autoReviewReason = autoReviewReason;
    }

    public LocalDateTime getAutoReviewedAt() {
        return autoReviewedAt;
    }

    public void setAutoReviewedAt(LocalDateTime autoReviewedAt) {
        this.autoReviewedAt = autoReviewedAt;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRejectReason() {
        return rejectReason;
    }

    public void setRejectReason(String rejectReason) {
        this.rejectReason = rejectReason;
    }

    public Long getNoticeId() {
        return noticeId;
    }

    public void setNoticeId(Long noticeId) {
        this.noticeId = noticeId;
    }

    public Integer getActiveFlag() {
        return activeFlag;
    }

    public void setActiveFlag(Integer activeFlag) {
        this.activeFlag = activeFlag;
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
