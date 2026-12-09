package com.example.scholarship.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;

/**
 * 学生名单导入行：模板列 学号 / 姓名 / 班级 / 手机号（选填）
 * 读与写共用同一个类，保证模板表头与解析表头一致。
 */
@ColumnWidth(18)
public class StudentImportRow {

    @ExcelProperty(value = "学号", index = 0)
    private String studentNo;

    @ExcelProperty(value = "姓名", index = 1)
    private String realName;

    @ExcelProperty(value = "班级", index = 2)
    private String className;

    @ExcelProperty(value = "手机号", index = 3)
    private String phone;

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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
