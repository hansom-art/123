package com.example.scholarship.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 用户表实体：user
 * role: 0 学生，2 辅导员，3 院系管理员（评议小组已删除）
 */
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 密文，禁止返回给前端 */
    private String password;

    @TableField("real_name")
    private String realName;

    private Integer role;

    @TableField("student_no")
    private String studentNo;

    @TableField("class_name")
    private String className;

    /** 所属系：辅导员必填；管理员为空；学生的系由 class_info 反查 */
    @TableField("department_id")
    private Long departmentId;

    private String phone;

    @TableField("created_at")
    private LocalDateTime createdAt;

    /** 账号状态：0正常 1停用 */
    private Integer status;

    /** 首次登录需改密：0 否 1 是（新账号默认 1） */
    @TableField("must_change_password")
    private Integer mustChangePassword;

    /** 密码版本：改密或重置后 +1，用于使旧 token 失效 */
    @TableField("pwd_version")
    private Integer pwdVersion;

    /** 连续登录失败次数（CR-2026-014）：成功登录或重置密码后清零 */
    @TableField("failed_attempts")
    private Integer failedAttempts;

    /** 账号锁定到期时间；NULL 表示未锁定；更新时始终写入，保证重置/改密后可清空锁定 */
    @TableField(value = "locked_until", updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime lockedUntil;

    @TableLogic
    private Integer deleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public Integer getRole() {
        return role;
    }

    public void setRole(Integer role) {
        this.role = role;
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

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(Integer mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    public Integer getPwdVersion() {
        return pwdVersion;
    }

    public void setPwdVersion(Integer pwdVersion) {
        this.pwdVersion = pwdVersion;
    }

    public Integer getFailedAttempts() {
        return failedAttempts;
    }

    public void setFailedAttempts(Integer failedAttempts) {
        this.failedAttempts = failedAttempts;
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(LocalDateTime lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
