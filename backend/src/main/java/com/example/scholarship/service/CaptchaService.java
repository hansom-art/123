package com.example.scholarship.service;

import com.example.scholarship.dto.CaptchaVO;

/**
 * 登录图形验证码服务（CR-2026-014）
 */
public interface CaptchaService {

    /** 生成验证码：返回 captchaId 与 base64 SVG 图片 */
    CaptchaVO generate();

    /** 校验并消费验证码（一次性使用） */
    boolean validate(String captchaId, String captchaCode);
}
