package com.example.scholarship.dto;

/**
 * 当前登录用户信息（不含密码）
 */
public class UserInfo {

    private Long id;
    private String username;
    private String realName;
    /** 0 学生，2 辅导员，3 院系管理员 */
    private Integer role;
    private String studentNo;
    private String className;
    /** 辅导员所属系 id（学生/管理员为空） */
    private Long departmentId;
    /** 辅导员所属系名称（学生/管理员为空） */
    private String departmentName;
    /** 首次登录是否需要强制改密 */
    private Boolean mustChangePassword;

    public UserInfo() {
    }

    public UserInfo(Long id, String username, String realName, Integer role,
                    String studentNo, String className) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.role = role;
        this.studentNo = studentNo;
        this.className = className;
    }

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

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public Boolean getMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(Boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }
}
