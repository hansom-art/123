package com.example.scholarship.dto;

/**
 * 按班级批量停用/启用学生结果。
 */
public class BatchStatusResultVO {

    private String className;
    private int status;
    private String statusText;
    private int count;

    public BatchStatusResultVO() {
    }

    public BatchStatusResultVO(String className, int status, int count) {
        this.className = className;
        this.status = status;
        this.statusText = status == 1 ? "停用" : "正常";
        this.count = count;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getStatusText() {
        return statusText;
    }

    public void setStatusText(String statusText) {
        this.statusText = statusText;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }
}
