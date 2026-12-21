package com.example.scholarship.util;

import java.util.regex.Pattern;

/**
 * 密码规则（CR-2026-006）：6-20 位、不含空白、不等于账号或学号、必须同时包含字母和数字。
 */
public final class PasswordPolicy {

    public static final String DEFAULT_PASSWORD = "123456";

    private static final Pattern LETTER = Pattern.compile("[A-Za-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern BLANK = Pattern.compile("\\s");

    private PasswordPolicy() {
    }

    /**
     * 校验新密码。
     *
     * @return 合法返回 null，否则返回中文原因
     */
    public static String validate(String password, String username, String studentNo) {
        if (password == null || password.isEmpty()) {
            return "新密码不能为空";
        }
        if (password.length() < 6 || password.length() > 20) {
            return "新密码长度需为 6-20 位";
        }
        if (BLANK.matcher(password).find()) {
            return "新密码不能包含空格";
        }
        if (password.equals(username)
                || (studentNo != null && !studentNo.isEmpty() && password.equals(studentNo))) {
            return "新密码不能与账号或学号相同";
        }
        if (!LETTER.matcher(password).find() || !DIGIT.matcher(password).find()) {
            return "新密码必须同时包含字母和数字";
        }
        return null;
    }
}
