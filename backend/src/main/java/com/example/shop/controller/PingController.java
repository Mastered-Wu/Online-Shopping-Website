package com.example.shop.controller;

import com.example.shop.common.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 连通性探针。用于验证前后端连通与统一响应体结构（T0.3 完成判据）。
 */
@RestController
@RequestMapping("/api")
public class PingController {

    private final String appName;

    public PingController(@Value("${spring.application.name:shop-backend}") String appName) {
        this.appName = appName;
    }

    @GetMapping("/ping")
    public ApiResponse<Map<String, Object>> ping() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("app", appName);
        data.put("time", OffsetDateTime.now().toString());
        return ApiResponse.ok(data);
    }
}
