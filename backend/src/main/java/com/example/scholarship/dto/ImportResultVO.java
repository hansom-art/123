package com.example.scholarship.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 学生名单导入结果：逐行导入，允许部分成功。
 */
public class ImportResultVO {

    private int total;
    private int successCount;
    private int skippedCount;
    private int failedCount;
    /** 账号已存在，未导入 */
    private List<RowIssue> skipped = new ArrayList<>();
    /** 校验或保存失败 */
    private List<RowIssue> failed = new ArrayList<>();

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getSkippedCount() {
        return skippedCount;
    }

    public void setSkippedCount(int skippedCount) {
        this.skippedCount = skippedCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(int failedCount) {
        this.failedCount = failedCount;
    }

    public List<RowIssue> getSkipped() {
        return skipped;
    }

    public void setSkipped(List<RowIssue> skipped) {
        this.skipped = skipped;
    }

    public List<RowIssue> getFailed() {
        return failed;
    }

    public void setFailed(List<RowIssue> failed) {
        this.failed = failed;
    }

    /** 单行问题：行号按 Excel 实际行号（表头是第 1 行） */
    public static class RowIssue {

        private int rowNum;
        private String studentNo;
        private String realName;
        private String reason;

        public RowIssue(int rowNum, String studentNo, String realName, String reason) {
            this.rowNum = rowNum;
            this.studentNo = studentNo;
            this.realName = realName;
            this.reason = reason;
        }

        public int getRowNum() {
            return rowNum;
        }

        public void setRowNum(int rowNum) {
            this.rowNum = rowNum;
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

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
