package com.example.scholarship.dto;

/**
 * 登录成功返回的数据
 */
public class LoginResponse {

    /** JWT */
    private String token;
    /** 真实姓名 */
    private String realName;
    /** 0 学生，1 辅导员 */
    private Integer role;

    public LoginResponse() {
    }

    public LoginResponse(String token, String realName, Integer role) {
        this.token = token;
        this.realName = realName;
        this.role = role;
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
}
