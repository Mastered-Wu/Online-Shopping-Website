package com.example.shop.controller;

import com.example.shop.common.ApiResponse;
import com.example.shop.common.PageView;
import com.example.shop.dto.CreateOrderRequest;
import com.example.shop.dto.OrderView;
import com.example.shop.security.SessionUser;
import com.example.shop.service.OrderService;
import com.example.shop.web.AuthInterceptor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 顾客订单。归属只从会话推导，接口不接受 userId（AGENTS.md R-03）。
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** 下单：body 可为空（结算整个购物车）或 {"itemIds":[...]}（结算选定项）。 */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderView> create(@RequestAttribute(AuthInterceptor.CURRENT_USER) SessionUser current,
                                         @Valid @RequestBody(required = false) CreateOrderRequest request) {
        return ApiResponse.ok(orderService.create(current.id(), request == null ? null : request.itemIds()));
    }

    @GetMapping
    public ApiResponse<PageView<OrderView>> list(@RequestAttribute(AuthInterceptor.CURRENT_USER) SessionUser current,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(orderService.listMine(current.id(), status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderView> detail(@RequestAttribute(AuthInterceptor.CURRENT_USER) SessionUser current,
                                         @PathVariable Long id) {
        return ApiResponse.ok(orderService.detail(current.id(), id));
    }

    /** 模拟付款（D-01：不接真实支付渠道，不采集任何支付凭证）。 */
    @PostMapping("/{id}/pay")
    public ApiResponse<OrderView> pay(@RequestAttribute(AuthInterceptor.CURRENT_USER) SessionUser current,
                                      @PathVariable Long id) {
        return ApiResponse.ok(orderService.pay(current.id(), id));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<OrderView> cancel(@RequestAttribute(AuthInterceptor.CURRENT_USER) SessionUser current,
                                         @PathVariable Long id) {
        return ApiResponse.ok(orderService.cancel(current.id(), id));
    }
}
