package com.example.shop.controller;

import com.example.shop.common.ApiResponse;
import com.example.shop.common.PageView;
import com.example.shop.dto.AdminOrderView;
import com.example.shop.service.AdminOrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端订单。整段 /api/admin/** 由 AuthInterceptor 校验 ADMIN（R-02）。
 */
@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final AdminOrderService adminOrderService;

    public AdminOrderController(AdminOrderService adminOrderService) {
        this.adminOrderService = adminOrderService;
    }

    @GetMapping
    public ApiResponse<PageView<AdminOrderView>> list(@RequestParam(required = false) String status,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(adminOrderService.list(status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminOrderView> detail(@PathVariable Long id) {
        return ApiResponse.ok(adminOrderService.detail(id));
    }

    /** 发货：仅「已付款/待处理」可发货；提交后异步发送通知邮件。 */
    @PostMapping("/{id}/ship")
    public ApiResponse<AdminOrderView> ship(@PathVariable Long id) {
        return ApiResponse.ok(adminOrderService.ship(id));
    }
}
