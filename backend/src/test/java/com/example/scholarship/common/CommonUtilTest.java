package com.example.scholarship.common;

import com.example.scholarship.util.MaskUtil;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommonUtilTest {

    @Test
    void maskStudentNoKeepsLastFour() {
        assertThat(MaskUtil.studentNo("2224052102")).isEqualTo("******2102");
        assertThat(MaskUtil.studentNo("1234")).isEqualTo("****");
        assertThat(MaskUtil.studentNo("123")).isEqualTo("***");
        assertThat(MaskUtil.studentNo(null)).isEmpty();
        assertThat(MaskUtil.studentNo("")).isEmpty();
    }

    @Test
    void maskStudentNoForFileUsesX() {
        assertThat(MaskUtil.studentNoForFile("2224052102")).isEqualTo("xxxxxx2102");
        assertThat(MaskUtil.studentNoForFile(null)).isEmpty();
    }

    @Test
    void rolesTextAndCheck() {
        assertThat(Roles.text(Roles.STUDENT)).isEqualTo("学生");
        assertThat(Roles.text(Roles.COUNSELOR)).isEqualTo("辅导员");
        assertThat(Roles.text(Roles.ADMIN)).isEqualTo("院系管理员");
        assertThat(Roles.text(null)).isEmpty();
        assertThat(Roles.text(9)).isEqualTo("未知角色");

        Roles.check(Roles.ADMIN, Roles.ADMIN);
        assertThatThrownBy(() -> Roles.check(Roles.STUDENT, Roles.ADMIN))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(403);
        assertThatThrownBy(() -> Roles.check(null, Roles.ADMIN))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(401);
    }

    @Test
    void dictsKnownAndUnknownValues() {
        assertThat(Dicts.applicationStatus(0)).isEqualTo("已提交");
        assertThat(Dicts.applicationStatus(2)).isEqualTo("待审核");
        assertThat(Dicts.applicationStatus(3)).isEqualTo("公示中");
        assertThat(Dicts.applicationStatus(4)).isEqualTo("已通过");
        assertThat(Dicts.applicationStatus(5)).isEqualTo("已驳回");
        assertThat(Dicts.applicationStatus(null)).isEmpty();
        assertThat(Dicts.applicationStatus(99)).isEqualTo("未知");

        assertThat(Dicts.difficulty(1)).isEqualTo("A");
        assertThat(Dicts.difficulty(2)).isEqualTo("B");
        assertThat(Dicts.difficulty(3)).isEqualTo("C");
        assertThat(Dicts.difficulty(null)).isEmpty();
        assertThat(Dicts.difficulty(9)).isEqualTo("未知");

        assertThat(Dicts.autoReviewStatus(0)).isEqualTo("未预审");
        assertThat(Dicts.autoReviewStatus(1)).isEqualTo("通过");
        assertThat(Dicts.autoReviewStatus(2)).isEqualTo("预警");
        assertThat(Dicts.autoReviewStatus(3)).isEqualTo("不通过");
        assertThat(Dicts.autoReviewStatus(9)).isEqualTo("未知");
    }

    @Test
    void bizExceptionCarriesCode() {
        BizException exception = new BizException("测试");
        assertThat(exception.getCode()).isEqualTo(400);
        BizException forbidden = new BizException(403, "无权");
        assertThat(forbidden.getCode()).isEqualTo(403);
        assertThat(forbidden.getMessage()).isEqualTo("无权");
    }
}
