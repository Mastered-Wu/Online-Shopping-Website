package com.example.shop.common;

import org.springframework.http.HttpStatus;

/**
 * 业务异常。code 与 HTTP 状态码保持一致，便于前端与测试断言。
 */
public class BusinessException extends RuntimeException {

    private final int code;
    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
        this.code = status.value();
    }

    public BusinessException(int code, HttpStatus status, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
