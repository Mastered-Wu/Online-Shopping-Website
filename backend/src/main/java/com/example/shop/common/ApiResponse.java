package com.example.shop.common;

/**
 * 统一响应体（见 AGENTS.md §3）：{ code, message, data }
 * code = 0 表示成功；非 0 表示业务错误。
 */
public record ApiResponse<T>(int code, String message, T data) {

    public static final int SUCCESS = 0;

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(SUCCESS, "ok", data);
    }

    public static <T> ApiResponse<T> ok() {
        return new ApiResponse<>(SUCCESS, "ok", null);
    }

    public static <T> ApiResponse<T> fail(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}
