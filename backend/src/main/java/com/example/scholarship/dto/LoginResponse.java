package com.example.scholarship.dto;

/**
 * 登录成功返回的数据
 */
public class LoginResponse {

    /** JWT */
    private String token;
    /** 真实姓名 */
    private String realName;
    /** 0 学生，2 辅导员，3 院系管理员 */
    private Integer role;
    /** 首次登录是否需要强制改密 */
    private Boolean mustChangePassword;

    public LoginResponse() {
    }

    public LoginResponse(String token, String realName, Integer role, Boolean mustChangePassword) {
        this.token = token;
        this.realName = realName;
        this.role = role;
        this.mustChangePassword = mustChangePassword;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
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

    public Boolean getMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(Boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }
}
