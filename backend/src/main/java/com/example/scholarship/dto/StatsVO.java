package com.example.scholarship.dto;

import java.util.List;

/**
 * 统计看板出参（套餐 B）。
 * 一次返回汇总卡片 + 按系 + 按班 + 申请状态分布，前端只请求一次。
 * 统计口径：
 * 1. 只统计班级已在 class_info 登记的学生，未挂系的数据不计入；
 * 2. 辅导员按本系裁剪，管理员看全院；
 * 3. 「实际学生数」来自 user 表，「下达时填写人数」来自 quota.student_count，两者分列。
 */
public class StatsVO {

    private Long projectId;
    private String projectName;
    private String projectStatusText;
    private Summary summary;
    private List<DepartmentRow> departments;
    private List<ClassRow> classes;
    private List<StatusCount> statusCounts;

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

    public String getProjectStatusText() {
        return projectStatusText;
    }

    public void setProjectStatusText(String projectStatusText) {
        this.projectStatusText = projectStatusText;
    }

    public Summary getSummary() {
        return summary;
    }

    public void setSummary(Summary summary) {
        this.summary = summary;
    }

    public List<DepartmentRow> getDepartments() {
        return departments;
    }

    public void setDepartments(List<DepartmentRow> departments) {
        this.departments = departments;
    }

    public List<ClassRow> getClasses() {
        return classes;
    }

    public void setClasses(List<ClassRow> classes) {
        this.classes = classes;
    }

    public List<StatusCount> getStatusCounts() {
        return statusCounts;
    }

    public void setStatusCounts(List<StatusCount> statusCounts) {
        this.statusCounts = statusCounts;
    }

    /** 汇总卡片 */
    public static class Summary {

        private long studentTotal;
        private long applicationTotal;
        private long submittedTotal;
        private long pendingTotal;
        private long publicizingTotal;
        private long approvedTotal;
        private long rejectedTotal;
        private long quotaTotal;
        private long quotaUsed;
        /** 使用率百分比（四舍五入）；名额为 0 时为 null */
        private Integer usageRate;

        public long getStudentTotal() {
            return studentTotal;
        }

        public void setStudentTotal(long studentTotal) {
            this.studentTotal = studentTotal;
        }

        public long getApplicationTotal() {
            return applicationTotal;
        }

        public void setApplicationTotal(long applicationTotal) {
            this.applicationTotal = applicationTotal;
        }

        public long getSubmittedTotal() {
            return submittedTotal;
        }

        public void setSubmittedTotal(long submittedTotal) {
            this.submittedTotal = submittedTotal;
        }

        public long getPendingTotal() {
            return pendingTotal;
        }

        public void setPendingTotal(long pendingTotal) {
            this.pendingTotal = pendingTotal;
        }

        public long getPublicizingTotal() {
            return publicizingTotal;
        }

        public void setPublicizingTotal(long publicizingTotal) {
            this.publicizingTotal = publicizingTotal;
        }

        public long getApprovedTotal() {
            return approvedTotal;
        }

        public void setApprovedTotal(long approvedTotal) {
            this.approvedTotal = approvedTotal;
        }

        public long getRejectedTotal() {
            return rejectedTotal;
        }

        public void setRejectedTotal(long rejectedTotal) {
            this.rejectedTotal = rejectedTotal;
        }

        public long getQuotaTotal() {
            return quotaTotal;
        }

        public void setQuotaTotal(long quotaTotal) {
            this.quotaTotal = quotaTotal;
        }

        public long getQuotaUsed() {
            return quotaUsed;
        }

        public void setQuotaUsed(long quotaUsed) {
            this.quotaUsed = quotaUsed;
        }

        public Integer getUsageRate() {
            return usageRate;
        }

        public void setUsageRate(Integer usageRate) {
            this.usageRate = usageRate;
        }
    }

    /** 按系一行 */
    public static class DepartmentRow {

        private Long departmentId;
        private String departmentName;
        /** user 表实际学生数 */
        private long studentCount;
        /** 下达名额时手填的系人数（仅单项目时有值，跨项目汇总为 null） */
        private Integer declaredStudentCount;
        private long quotaNum;
        private long usedNum;
        private Integer usageRate;
        private long applicationCount;
        private long approvedCount;

        public Long getDepartmentId() {
            return departmentId;
        }

        public void setDepartmentId(Long departmentId) {
            this.departmentId = departmentId;
        }

        public String getDepartmentName() {
            return departmentName;
        }

        public void setDepartmentName(String departmentName) {
            this.departmentName = departmentName;
        }

        public long getStudentCount() {
            return studentCount;
        }

        public void setStudentCount(long studentCount) {
            this.studentCount = studentCount;
        }

        public Integer getDeclaredStudentCount() {
            return declaredStudentCount;
        }

        public void setDeclaredStudentCount(Integer declaredStudentCount) {
            this.declaredStudentCount = declaredStudentCount;
        }

        public long getQuotaNum() {
            return quotaNum;
        }

        public void setQuotaNum(long quotaNum) {
            this.quotaNum = quotaNum;
        }

        public long getUsedNum() {
            return usedNum;
        }

        public void setUsedNum(long usedNum) {
            this.usedNum = usedNum;
        }

        public Integer getUsageRate() {
            return usageRate;
        }

        public void setUsageRate(Integer usageRate) {
            this.usageRate = usageRate;
        }

        public long getApplicationCount() {
            return applicationCount;
        }

        public void setApplicationCount(long applicationCount) {
            this.applicationCount = applicationCount;
        }

        public long getApprovedCount() {
            return approvedCount;
        }

        public void setApprovedCount(long approvedCount) {
            this.approvedCount = approvedCount;
        }
    }

    /** 按班一行 */
    public static class ClassRow {

        private String className;
        private String departmentName;
        private long studentCount;
        private long applicationCount;
        private long approvedCount;
        /** 最新学年认定人数：A / B / C */
        private long certA;
        private long certB;
        private long certC;

        public String getClassName() {
            return className;
        }

        public void setClassName(String className) {
            this.className = className;
        }

        public String getDepartmentName() {
            return departmentName;
        }

        public void setDepartmentName(String departmentName) {
            this.departmentName = departmentName;
        }

        public long getStudentCount() {
            return studentCount;
        }

        public void setStudentCount(long studentCount) {
            this.studentCount = studentCount;
        }

        public long getApplicationCount() {
            return applicationCount;
        }

        public void setApplicationCount(long applicationCount) {
            this.applicationCount = applicationCount;
        }

        public long getApprovedCount() {
            return approvedCount;
        }

        public void setApprovedCount(long approvedCount) {
            this.approvedCount = approvedCount;
        }

        public long getCertA() {
            return certA;
        }

        public void setCertA(long certA) {
            this.certA = certA;
        }

        public long getCertB() {
            return certB;
        }

        public void setCertB(long certB) {
            this.certB = certB;
        }

        public long getCertC() {
            return certC;
        }

        public void setCertC(long certC) {
            this.certC = certC;
        }
    }

    /** 申请状态分布（0-5 固定 6 行，含 0 条） */
    public static class StatusCount {

        private Integer status;
        private String statusText;
        private long count;

        public StatusCount() {
        }

        public StatusCount(Integer status, String statusText, long count) {
            this.status = status;
            this.statusText = statusText;
            this.count = count;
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

        public long getCount() {
            return count;
        }

        public void setCount(long count) {
            this.count = count;
        }
    }
}
