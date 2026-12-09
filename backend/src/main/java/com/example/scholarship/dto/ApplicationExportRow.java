package com.example.scholarship.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;

/**
 * 导出 Excel 行：姓名全显，学号仅后 4 位；
 * 不含申请理由、诉求等级、材料路径与联系方式。
 */
public class ApplicationExportRow {

    @ExcelProperty("排名")
    @ColumnWidth(8)
    private Integer rank;

    @ExcelProperty("姓名")
    @ColumnWidth(12)
    private String name;

    @ExcelProperty("学号")
    @ColumnWidth(14)
    private String studentNo;

    @ExcelProperty("班级")
    @ColumnWidth(14)
    private String className;

    @ExcelProperty("评审项目")
    @ColumnWidth(28)
    private String projectName;

    @ExcelProperty("认定等级")
    @ColumnWidth(12)
    private String finalLevelText;

    @ExcelProperty("状态")
    @ColumnWidth(12)
    private String statusText;

    public Integer getRank() {
        return rank;
    }

    public void setRank(Integer rank) {
        this.rank = rank;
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

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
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
