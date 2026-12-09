package com.example.scholarship.dto;

import java.util.List;

/**
 * 批量审核结果：成功条数 + 失败明细（逐条独立事务，允许部分成功）
 */
public class BatchReviewVO {

    private int successCount;
    private List<Fail> failed;

    public BatchReviewVO(int successCount, List<Fail> failed) {
        this.successCount = successCount;
        this.failed = failed;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public List<Fail> getFailed() {
        return failed;
    }

    public void setFailed(List<Fail> failed) {
        this.failed = failed;
    }

    /** 单条失败原因 */
    public static class Fail {

        private Long id;
        private String reason;

        public Fail(Long id, String reason) {
            this.id = id;
            this.reason = reason;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
