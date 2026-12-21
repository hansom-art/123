package com.example.scholarship.service;

import com.example.scholarship.dto.CaptchaVO;
import com.example.scholarship.service.impl.CaptchaServiceImpl;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class CaptchaServiceTest {

    @Test
    void generateReturnsSvgDataUrl() {
        CaptchaService service = new CaptchaServiceImpl();
        CaptchaVO vo = service.generate();

        assertThat(vo.getCaptchaId()).isNotBlank();
        assertThat(vo.getImage()).startsWith("data:image/svg+xml;base64,");
        String svg = decodeSvg(vo.getImage());
        assertThat(svg).contains("<svg", "</svg>");
        assertThat(extractCode(vo.getImage())).hasSize(4);
    }

    @Test
    void validateCorrectCodeCaseInsensitiveAndOneTime() {
        CaptchaService service = new CaptchaServiceImpl();
        CaptchaVO vo = service.generate();
        String code = extractCode(vo.getImage());

        assertThat(service.validate(vo.getCaptchaId(), code.toLowerCase())).isTrue();
        // 验证码一次性使用：复用同一 id 失败
        assertThat(service.validate(vo.getCaptchaId(), code)).isFalse();
    }

    @Test
    void wrongCodeIsRejectedAndConsumesCaptcha() {
        CaptchaService service = new CaptchaServiceImpl();
        CaptchaVO vo = service.generate();
        String code = extractCode(vo.getImage());
        String wrong = code.equals("AAAA") ? "BBBB" : "AAAA";

        assertThat(service.validate(vo.getCaptchaId(), wrong)).isFalse();
        assertThat(service.validate(vo.getCaptchaId(), code)).isFalse();
    }

    @Test
    void expiredCaptchaIsRejected() throws Exception {
        CaptchaService service = new CaptchaServiceImpl(1L);
        CaptchaVO vo = service.generate();
        String code = extractCode(vo.getImage());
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

    private static String extractCode(String image) {
        String svg = decodeSvg(image);
        Matcher matcher = Pattern.compile(">([A-Z0-9])</text>").matcher(svg);
        StringBuilder code = new StringBuilder();
        while (matcher.find()) {
            code.append(matcher.group(1));
        }
        return code.toString();
    }
}
