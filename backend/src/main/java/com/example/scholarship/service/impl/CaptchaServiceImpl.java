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
 * 图片为纯 SVG 的 base64 data URL，不依赖 AWT/字体环境；
 * 字符使用 5x7 点阵转为 SVG path（不输出明文 <text>），叠加随机旋转、干扰线与噪点，避免抓包直接正则解析。
 */
@Service
public class CaptchaServiceImpl implements CaptchaService {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 4;
    private static final long DEFAULT_TTL_MILLIS = 5 * 60 * 1000L;
    private static final int MAX_STORE_SIZE = 5000;
    private static final int BLOCK = 3;
    private static final String[] TEXT_COLORS = {"#1E5BB8", "#163F80", "#1D4ED8", "#0F3D8A"};
    private static final Map<Character, String[]> GLYPHS = buildGlyphs();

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
        StringBuilder svg = new StringBuilder(4096);
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"120\" height=\"40\" viewBox=\"0 0 120 40\">");
        svg.append("<rect width=\"120\" height=\"40\" rx=\"8\" fill=\"#EAF1FC\"/>");

        // 背景干扰线
        for (int i = 0; i < 6; i++) {
            int x1 = random.nextInt(120);
            int y1 = random.nextInt(40);
            int x2 = random.nextInt(120);
            int y2 = random.nextInt(40);
            String color = i % 2 == 0 ? "#B9C6DA" : "#C8963E";
            svg.append("<line x1=\"").append(x1).append("\" y1=\"").append(y1)
                    .append("\" x2=\"").append(x2).append("\" y2=\"").append(y2)
                    .append("\" stroke=\"").append(color).append("\" stroke-width=\"1.2\" opacity=\"0.65\"/>");
        }
        // 噪点
        for (int i = 0; i < 36; i++) {
            int cx = random.nextInt(120);
            int cy = random.nextInt(40);
            int r = 1 + random.nextInt(2);
            String color = random.nextBoolean() ? "#9FB3D1" : "#C8963E";
            svg.append("<circle cx=\"").append(cx).append("\" cy=\"").append(cy)
                    .append("\" r=\"").append(r).append("\" fill=\"").append(color).append("\" opacity=\"0.55\"/>");
        }

        // 字符：点阵转 path，不包含任何可提取的明文文本节点
        for (int i = 0; i < code.length(); i++) {
            char ch = code.charAt(i);
            String[] glyph = GLYPHS.getOrDefault(ch, GLYPHS.get('A'));
            int x = 10 + i * 26 + random.nextInt(4);
            int y = 8 + random.nextInt(5);
            double angle = random.nextInt(29) - 14;
            double centerX = x + (5 * BLOCK) / 2.0;
            double centerY = y + (7 * BLOCK) / 2.0;
            StringBuilder path = new StringBuilder(512);
            for (int row = 0; row < glyph.length; row++) {
                String line = glyph[row];
                for (int col = 0; col < line.length(); col++) {
                    if (line.charAt(col) == '#') {
                        int px = x + col * BLOCK;
                        int py = y + row * BLOCK;
                        path.append('M').append(px).append(' ').append(py)
                                .append('h').append(BLOCK).append('v').append(BLOCK)
                                .append('h').append(-BLOCK).append('z');
                    }
                }
            }
            String color = TEXT_COLORS[random.nextInt(TEXT_COLORS.length)];
            svg.append("<g transform=\"rotate(").append(String.format(java.util.Locale.ROOT, "%.1f", angle))
                    .append(' ').append(String.format(java.util.Locale.ROOT, "%.1f", centerX))
                    .append(' ').append(String.format(java.util.Locale.ROOT, "%.1f", centerY)).append(")\">");
            svg.append("<path d=\"").append(path).append("\" fill=\"").append(color).append("\"/>");
            svg.append("</g>");
        }
        svg.append("</svg>");
        return svg.toString();
    }

    private static Map<Character, String[]> buildGlyphs() {
        Map<Character, String[]> map = new ConcurrentHashMap<>();
        map.put('A', new String[]{".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"});
        map.put('B', new String[]{"####.", "#...#", "####.", "#...#", "#...#", "#...#", "####."});
        map.put('C', new String[]{".####", "#....", "#....", "#....", "#....", "#....", ".####"});
        map.put('D', new String[]{"####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."});
        map.put('E', new String[]{"#####", "#....", "#....", "####.", "#....", "#....", "#####"});
        map.put('F', new String[]{"#####", "#....", "#....", "####.", "#....", "#....", "#...."});
        map.put('G', new String[]{".####", "#....", "#....", "#.###", "#...#", "#...#", ".###."});
        map.put('H', new String[]{"#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"});
        map.put('J', new String[]{"..###", "....#", "....#", "....#", "....#", "#...#", ".###."});
        map.put('K', new String[]{"#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"});
        map.put('L', new String[]{"#....", "#....", "#....", "#....", "#....", "#....", "#####"});
        map.put('M', new String[]{"#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"});
        map.put('N', new String[]{"#...#", "##..#", "#.#.#", "#.#.#", "#..##", "#...#", "#...#"});
        map.put('P', new String[]{"####.", "#...#", "#...#", "####.", "#....", "#....", "#...."});
        map.put('Q', new String[]{".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"});
        map.put('R', new String[]{"####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"});
        map.put('S', new String[]{".####", "#....", "#....", ".###.", "....#", "....#", "####."});
        map.put('T', new String[]{"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."});
        map.put('U', new String[]{"#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."});
        map.put('V', new String[]{"#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."});
        map.put('W', new String[]{"#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#"});
        map.put('X', new String[]{"#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"});
        map.put('Y', new String[]{"#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."});
        map.put('Z', new String[]{"#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"});
        map.put('2', new String[]{".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"});
        map.put('3', new String[]{"####.", "....#", "....#", ".###.", "....#", "....#", "####."});
        map.put('4', new String[]{"#...#", "#...#", "#...#", "#####", "....#", "....#", "....#"});
        map.put('5', new String[]{"#####", "#....", "#....", "####.", "....#", "....#", "####."});
        map.put('6', new String[]{".###.", "#....", "#....", "####.", "#...#", "#...#", ".###."});
        map.put('7', new String[]{"#####", "....#", "...#.", "..#..", "..#..", "..#..", "..#.."});
        map.put('8', new String[]{".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."});
        map.put('9', new String[]{".###.", "#...#", "#...#", ".###.", "....#", "....#", ".###."});
        return map;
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
