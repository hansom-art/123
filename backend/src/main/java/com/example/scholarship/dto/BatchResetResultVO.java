package com.example.scholarship.dto;

/**
 * 按班级批量重置学生密码结果。
 */
public class BatchResetResultVO {

    private String className;
    private int count;

    public BatchResetResultVO() {
    }

    public BatchResetResultVO(String className, int count) {
        this.className = className;
        this.count = count;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }
}
