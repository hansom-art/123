package com.example.scholarship.service.impl;

import com.example.scholarship.common.BizException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginRateLimitServiceImplTest {

    @Test
    void ipLimitBlocksAfterTwelveLoginRequests() {
        LoginRateLimitServiceImpl service = new LoginRateLimitServiceImpl();
        for (int i = 0; i < 12; i++) {
            service.checkLoginIp("10.0.0.1");
        }

        assertThatThrownBy(() -> service.checkLoginIp("10.0.0.1"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("过于频繁")
                .extracting("code").isEqualTo(429);
        // 其他 IP 不受影响
        assertThatCode(() -> service.checkLoginIp("10.0.0.2")).doesNotThrowAnyException();
    }

    @Test
    void accountLimitPreventsFiveRequestsLockingAccount() {
        LoginRateLimitServiceImpl service = new LoginRateLimitServiceImpl();
        for (int i = 0; i < 4; i++) {
            service.checkLoginAccount("admin01");
        }

        assertThatThrownBy(() -> service.checkLoginAccount(" ADMIN01 "))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("登录尝试过于频繁")
                .extracting("code").isEqualTo(429);
        assertThatCode(() -> service.checkLoginAccount("teacher01")).doesNotThrowAnyException();
    }

    @Test
    void captchaLimitBlocksCaptchaFlood() {
        LoginRateLimitServiceImpl service = new LoginRateLimitServiceImpl();
        for (int i = 0; i < 20; i++) {
            service.checkCaptchaIp("10.0.0.1");
        }

        assertThatThrownBy(() -> service.checkCaptchaIp("10.0.0.1"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("验证码获取过于频繁")
                .extracting("code").isEqualTo(429);
    }

    @Test
    void windowExpiresAndAllowsAgain() throws Exception {
        LoginRateLimitServiceImpl service = new LoginRateLimitServiceImpl(40L);
        for (int i = 0; i < 4; i++) {
            service.checkLoginAccount("admin01");
        }
        assertThatThrownBy(() -> service.checkLoginAccount("admin01"))
                .isInstanceOf(BizException.class);

        Thread.sleep(80);
        assertThatCode(() -> service.checkLoginAccount("admin01")).doesNotThrowAnyException();
    }

    @Test
    void ipv6LoopbackNormalized() {
        LoginRateLimitServiceImpl service = new LoginRateLimitServiceImpl();
        for (int i = 0; i < 12; i++) {
            service.checkLoginIp(i % 2 == 0 ? "::1" : "127.0.0.1");
        }
        assertThatThrownBy(() -> service.checkLoginIp("0:0:0:0:0:0:0:1"))
                .isInstanceOf(BizException.class)
                .extracting("code").isEqualTo(429);
    }
}
