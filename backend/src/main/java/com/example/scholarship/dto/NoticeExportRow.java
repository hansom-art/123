package com.example.scholarship.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;

/**
 * 公示名单导出行：姓名全显、学号前 6 位打码保留后 4 位，不含理由/材料/联系方式。
 */
public class NoticeExportRow {

    @ExcelProperty("评审项目")
    @ColumnWidth(28)
    private String projectName;

    @ExcelProperty("公示期")
    @ColumnWidth(24)
    private String period;

    @ExcelProperty("姓名")
    @ColumnWidth(12)
    private String name;

    @ExcelProperty("学号")
    @ColumnWidth(14)
    private String studentNo;

    @ExcelProperty("班级")
    @ColumnWidth(14)
    private String className;

    @ExcelProperty("认定等级")
    @ColumnWidth(12)
    private String finalLevelText;

    @ExcelProperty("申请状态")
    @ColumnWidth(12)
    private String statusText;

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public String getFinalLevelText() {
        return finalLevelText;
    }

    public void setFinalLevelText(String finalLevelText) {
        this.finalLevelText = finalLevelText;
    }

    public String getStatusText() {
        return statusText;
    }

    public void setStatusText(String statusText) {
        this.statusText = statusText;
    }
}
