package com.example.scholarship.common;

/**
 * 业务异常（AGENTS §4 命名）：由 Service 层抛出，GlobalExceptionHandler 统一转换为 Result。
 * code 与 HTTP 状态码保持一致：400 参数/业务错误，401 未登录，403 无权限。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        this(400, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
