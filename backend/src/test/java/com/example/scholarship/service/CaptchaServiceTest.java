package com.example.scholarship.service;

import com.example.scholarship.dto.CaptchaVO;
import com.example.scholarship.service.impl.CaptchaServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CaptchaServiceTest {

    @Test
    void generateReturnsPathBasedSvgWithoutPlainText() {
        CaptchaServiceImpl service = new CaptchaServiceImpl();
        CaptchaVO vo = service.generate();

        assertThat(vo.getCaptchaId()).isNotBlank();
        assertThat(vo.getImage()).startsWith("data:image/svg+xml;base64,");
        String svg = decodeSvg(vo.getImage());
        assertThat(svg).contains("<svg", "</svg>", "<path", "<line", "<circle");
        // 安全加固：验证码字符不再以 <text> 明文输出，抓包无法直接正则提取
        assertThat(svg).doesNotContain("<text");
        assertThat(codeOf(service, vo.getCaptchaId())).hasSize(4);
    }

    @Test
    void validateCorrectCodeCaseInsensitiveAndOneTime() {
        CaptchaServiceImpl service = new CaptchaServiceImpl();
        CaptchaVO vo = service.generate();
        String code = codeOf(service, vo.getCaptchaId());

        assertThat(service.validate(vo.getCaptchaId(), code.toLowerCase())).isTrue();
        // 验证码一次性使用：复用同一 id 失败
        assertThat(service.validate(vo.getCaptchaId(), code)).isFalse();
    }

    @Test
    void wrongCodeIsRejectedAndConsumesCaptcha() {
        CaptchaServiceImpl service = new CaptchaServiceImpl();
        CaptchaVO vo = service.generate();
        String code = codeOf(service, vo.getCaptchaId());
        String wrong = code.equals("AAAA") ? "BBBB" : "AAAA";

        assertThat(service.validate(vo.getCaptchaId(), wrong)).isFalse();
        assertThat(service.validate(vo.getCaptchaId(), code)).isFalse();
    }

    @Test
    void expiredCaptchaIsRejected() throws Exception {
        CaptchaServiceImpl service = new CaptchaServiceImpl(1L);
        CaptchaVO vo = service.generate();
        String code = codeOf(service, vo.getCaptchaId());
        Thread.sleep(5);

        assertThat(service.validate(vo.getCaptchaId(), code)).isFalse();
    }

    @Test
    void blankParametersAreRejected() {
        CaptchaService service = new CaptchaServiceImpl();
        assertThat(service.validate(null, "ABCD")).isFalse();
        assertThat(service.validate("id", "")).isFalse();
        assertThat(service.validate("not-exist", "ABCD")).isFalse();
    }

    private static String decodeSvg(String image) {
        String base64 = image.substring(image.indexOf(',') + 1);
        return new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private static String codeOf(CaptchaServiceImpl service, String captchaId) {
        Map<String, Object> store = (Map<String, Object>) ReflectionTestUtils.getField(service, "store");
        Object entry = store.get(captchaId);
        return (String) ReflectionTestUtils.getField(entry, "code");
    }
}
