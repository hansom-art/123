package com.example.scholarship.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {

    @Test
    void acceptsStrongPassword() {
        assertThat(PasswordPolicy.validate("Abc12345", "2224012101", "2224012101")).isNull();
        assertThat(PasswordPolicy.validate("a1b2c3", "teacher01", null)).isNull();
    }

    @Test
    void rejectsNullAndShortAndLong() {
        assertThat(PasswordPolicy.validate(null, "u", null)).contains("不能为空");
        assertThat(PasswordPolicy.validate("Ab1", "u", null)).contains("6-20");
        assertThat(PasswordPolicy.validate("Abc123456789012345678", "u", null)).contains("6-20");
    }

    @Test
    void rejectsBlankAndNonAsciiSpaces() {
        assertThat(PasswordPolicy.validate("Abc 123", "u", null)).contains("空格");
        assertThat(PasswordPolicy.validate("Abc\t123", "u", null)).contains("空格");
    }

    @Test
    void rejectsDigitsOnlyAndLettersOnly() {
        assertThat(PasswordPolicy.validate("123456", "u", null)).contains("字母和数字");
        assertThat(PasswordPolicy.validate("abcdef", "u", null)).contains("字母和数字");
    }

    @Test
    void rejectsSameAsUsernameOrStudentNo() {
        assertThat(PasswordPolicy.validate("teacher01", "teacher01", null)).contains("账号或学号");
        assertThat(PasswordPolicy.validate("2224a0121", "username", "2224a0121")).contains("账号或学号");
    }
}
