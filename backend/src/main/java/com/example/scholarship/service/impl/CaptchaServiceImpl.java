package com.example.scholarship.service.impl;

import com.example.scholarship.dto.CaptchaVO;
import com.example.scholarship.service.CaptchaService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录图形验证码实现：4 位、5 分钟有效、一次性使用（内存存储，不引入 Redis，符合课程约束）。
 * 图片为纯 SVG 的 base64 data URL，不依赖 AWT/字体环境。
 */
@Service
public class CaptchaServiceImpl implements CaptchaService {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 4;
    private static final long DEFAULT_TTL_MILLIS = 5 * 60 * 1000L;
    private static final int MAX_STORE_SIZE = 5000;

    private final SecureRandom random = new SecureRandom();
    private final Map<String, CaptchaEntry> store = new ConcurrentHashMap<>();
    private final long ttlMillis;

    public CaptchaServiceImpl() {
        this(DEFAULT_TTL_MILLIS);
    }

    /** 供单元测试设置极短有效期 */
    public CaptchaServiceImpl(long ttlMillis) {
        this.ttlMillis = ttlMillis;
    }

    @Override
    public CaptchaVO generate() {
        cleanup();
        if (store.size() >= MAX_STORE_SIZE) {
            // 防止异常刷接口导致内存无限增长：超过上限时清空重建
            store.clear();
        }
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        String id = UUID.randomUUID().toString().replace("-", "");
        store.put(id, new CaptchaEntry(code.toString(), System.currentTimeMillis() + ttlMillis));
        String svg = buildSvg(code.toString());
        String base64 = Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        return new CaptchaVO(id, "data:image/svg+xml;base64," + base64);
    }

    @Override
    public boolean validate(String captchaId, String captchaCode) {
        if (!StringUtils.hasText(captchaId) || !StringUtils.hasText(captchaCode)) {
            return false;
        }
        CaptchaEntry entry = store.remove(captchaId);
        if (entry == null) {
            return false;
        }
        if (entry.expireAt < System.currentTimeMillis()) {
            return false;
        }
        return entry.code.equalsIgnoreCase(captchaCode.trim());
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, CaptchaEntry>> iterator = store.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue().expireAt < now) {
                iterator.remove();
            }
        }
    }

    private String buildSvg(String code) {
        StringBuilder svg = new StringBuilder(512);
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"120\" height=\"40\" viewBox=\"0 0 120 40\">");
        svg.append("<rect width=\"120\" height=\"40\" rx=\"8\" fill=\"#EAF1FC\"/>");
        for (int i = 0; i < 5; i++) {
            int x1 = random.nextInt(120);
            int y1 = random.nextInt(40);
            int x2 = random.nextInt(120);
            int y2 = random.nextInt(40);
            String color = i % 2 == 0 ? "#B9C6DA" : "#C8963E";
            svg.append("<line x1=\"").append(x1).append("\" y1=\"").append(y1)
                    .append("\" x2=\"").append(x2).append("\" y2=\"").append(y2)
                    .append("\" stroke=\"").append(color).append("\" stroke-width=\"1\" opacity=\"0.7\"/>");
        }
        for (int i = 0; i < code.length(); i++) {
            int x = 16 + i * 24 + random.nextInt(5);
            int y = 27 + random.nextInt(5);
            int angle = random.nextInt(31) - 15;
            String color = i % 2 == 0 ? "#1E5BB8" : "#163F80";
            svg.append("<text x=\"").append(x).append("\" y=\"").append(y)
                    .append("\" font-family=\"Arial,Helvetica,sans-serif\" font-size=\"22\" font-weight=\"700\" fill=\"")
                    .append(color).append("\" transform=\"rotate(").append(angle).append(' ')
                    .append(x).append(' ').append(y).append(")\">").append(code.charAt(i)).append("</text>");
        }
        svg.append("</svg>");
        return svg.toString();
    }

    private static final class CaptchaEntry {
        private final String code;
        private final long expireAt;

        private CaptchaEntry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }
}
