package com.example.scholarship.dto;

/**
 * 管理员重置密码入参：newPassword 留空表示重置为默认密码 123456。
 */
public class ResetPasswordRequest {

    private String newPassword;

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
